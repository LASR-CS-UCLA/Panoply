package panoply.location;

import java.io.File;

import java.lang.Exception;
import java.lang.Double;
import java.lang.Math;
import java.lang.String;

import java.net.URL;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.AbstractMap;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.TreeMap;
import java.util.Vector;

import org.placelab.core.BeaconMeasurement;
import org.placelab.core.BeaconReading;
import org.placelab.core.WiFiReading;

import panoply.apps.analyzer.*;
import panoply.event.*;
import panoply.sphere.*;
import panoply.utils.BeaconReadingBuffer;
import panoply.utils.Measurements;
import panoply.utils.debug.*;
import panoply.utils.SortedVector;

public class SemanticLocationMapper extends EventReceiver implements Runnable {
	final static String ModuleName = "SemanticLocationMapper";
	public final static String DefaultDBStringTag = "LocationMapperDefaultDBName";
	public final static String DefaultDBDirStringTag = "LocationMapperTestAppDBdir";
	final static String ERROR_MSG_NO_DEFINED_DB = "Pleade define a default DB name in the property file "+DefaultDBStringTag;
	final static String ERROR_MSG_NO_DEFINED_DBDIR = "Pleade define a default DB Dir name in the property file";

	boolean assertionsEnabled;

	// Database db;
	Vector dbList;
	static Object dbLock = new Object();

	final static String TheVoid = "TheVoid";

	double voidThreshold;

	double voidEntryThreshold;

	double voidExitThreshold;

	final static String Anti = "Anti-";

	

	// static Vector<File> locationFiles = new Vector<File>();

	static String defaultDatabaseDirName = "LocationDB";

	String databaseDirName;
	String defaultDBName;
	Hashtable<String,String> incumbents = new Hashtable<String,String>();
	static int defaultDatabaseIndex = -1;

	// File databaseDir;
	//static String[] winnerSet = new String[SpherePrefs.getIntProperty("SemanticLocationMapperWinnerSetSize", 5)];
	Hashtable<String,String[]> recentWinners = new Hashtable<String,String[]>();
	static int defaultVersion = 1;

	int version;

	SphereManager sm;

	Thread slmThread;

	LinkedBlockingQueue eventQueue;

	long windowSize;

	boolean mergeDuplicates;

	BeaconReadingBuffer brb;

	long timeout;

	public void init() {
		assertionsEnabled = false;
		assert assertionsEnabled = true;
		if (Debug.on && !assertionsEnabled)
			Debug.println(ModuleName, Debug.WARNING,
						  "Warning: SemanticLocationMapper contains "
						  + "assertions, but assertions are not\nenabled. "
						  + "you can enable them with java -ea");

		//incumbent = TheVoid;
		voidThreshold = voidExitThreshold;

		eventQueue = new LinkedBlockingQueue();

		windowSize = SpherePrefs.getIntProperty("SemanticLocationMapperWindow",
												8000);
		mergeDuplicates = SpherePrefs.getBooleanProperty("BeaconReadingBufferMergeDuplicates", false);
		brb = new BeaconReadingBuffer(windowSize, mergeDuplicates);

		timeout = SpherePrefs.getIntProperty("SemanticLocationMapperTimeout",
											 (int) windowSize);

		databaseDirName = SpherePrefs.getProperty(DefaultDBDirStringTag,
												  defaultDatabaseDirName);
		defaultDBName = SpherePrefs.getProperty(DefaultDBStringTag, null);

		version = SpherePrefs.getIntProperty("SemanticLocationMapperVersion",
											 0);

		voidEntryThreshold = SpherePrefs.getDoubleProperty("VoidEntryThreshold", 0.05);
		voidExitThreshold = SpherePrefs.getDoubleProperty("VoidExitThreshold",
														  0.36);
	}

	public SemanticLocationMapper(SphereManager sm) {
		if (Debug.on)
			Debug.println(ModuleName, Debug.DETAIL, "in Constructor");
		init();
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
		
		this.sm = sm;
		setOutgoingEventHandler(sm);				// where all outgoing event will be sent to
		sendMyEvent(new RegistryEvent(this));

		if (Debug.on)
			Debug.println(ModuleName, Debug.DETAIL, "declaring database");

		// following code must be executed only after calling the init()
		synchronized(dbLock) {
			dbList = new Vector();
			defaultDatabaseIndex = -1;
			addDB(databaseDirName, defaultDBName, true);	// load default DB
		}
		start();
	}
	
	/*
	 * Thread safe
	 */
	public boolean isDefaultDB (String dbname) {
		synchronized (dbLock) {
			if (dbname==null) return false;
			int dbidx = getDatabaseIndex (dbname);
			return ((dbidx>=0) && (dbidx == defaultDatabaseIndex));
		}
	}
	
	/*
	 * Thread safe
	 */
	public void setDefaultDB (String dbname) {
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_SET_DEFAULT, 	// eventtype
				this															// processor
				);
		synchronized (dbLock) {
			if (dbname==null) return;
			int dbidx = getDatabaseIndex (dbname);
			if (dbidx < 0) return;
			defaultDatabaseIndex = dbidx;
		}
	}
	
	/*
	 * Thread-safe
	 * Get a list of loaded database's names
	 * 
	 */
	public String[] getLoadedDatabases () {
		String[] res;
		synchronized (dbLock) {
			if (dbList.size()==0) return null;
			res = new String[dbList.size()];
			for (int i=0; i<dbList.size(); i++){ 
				Database db = (Database) dbList.get(i);
				if (db==null) res[i] = null;
				else res[i] = db.databaseName; 
			}	// for
		}	// sync
		return res;
	}
	
	/*
	 * Thread-safe
	 * Get a list of loaded database's names
	 * 
	 */
	public String[] getAllDatabases () {
		String[] res;
		
		File dbDir = new File (databaseDirName);
		if ((dbDir==null) || (!dbDir.isDirectory()) || (!dbDir.canRead())) {
			if (Debug.on)
				Debug.println(ModuleName, Debug.DETAIL, "Invalid DB Dir");
			return null;
		}

		File[] files = dbDir.listFiles(); 
		if ((files==null) || (files.length<=0)) return null;
		res = new String[files.length];
		for(int i=0; i<files.length; i++) {
			res[i] = files[i].getName();
		}
		return res;
	}
	
	/*
	 * Not thread-safe for dbList
	 */
	protected int getDatabaseIndex (String dbname) {
		if (dbname==null) return -1;
		for (int i=0; i<dbList.size(); i++) {
			Database adb = (Database) dbList.get(i);
			if (adb==null) continue;
			synchronized (adb) {
				if (adb.isSameDB(dbname)) return i;
			}
		}
		return -1;
	}

	/*
	 * Need sync?
	 */
	public String getDatabaseDirName () {
		return databaseDirName;
	}
	
	public int[] getEventInterest() {
		return new int[] { EventType.EXTERNAL, EventType.TIMEWARP,
				EventType.LOCATION};
	}

	public String[] getUserInterest() {
		return null;
	}

	public void queueEvent(Event event) {
		super.queueEvent(event);			// logging
		if (event.getSubTypeVal() == EventSubType.DISCOVERY || event.getTypeVal() == EventType.TIMEWARP
				|| event.getTypeVal() == EventType.LOCATION) {
			synchronized (eventQueue) {
				eventQueue.offer(event);
				eventQueue.notifyAll();
			}
		}
	}

	public void start() {
		if (Debug.on)
			Debug.println(ModuleName, Debug.INFO, "Starting...");
		slmThread = new Thread(this, "SemanticLocationMapper Thread");
		slmThread.start();
	}

	public void stop() {
		if (Debug.on)
			Debug.println(ModuleName, Debug.INFO, "Stopping...");
		slmThread = null;
	}

	/*
	 * Thread safe
	 */
	public boolean reloadDB() {
		return reloadDB(databaseDirName, defaultDBName);
	}

	/*
	 * Thread safe
	 */
	public boolean reloadDB(String databaseDirName, String databaseName) {
		if (databaseName == null) {
			if (Debug.on)
				Debug.println(ModuleName, Debug.DETAIL, ERROR_MSG_NO_DEFINED_DB);
			return false;
		}
		if (databaseDirName == null) {
			if (Debug.on)
				Debug.println(ModuleName, Debug.DETAIL, ERROR_MSG_NO_DEFINED_DBDIR);
			return false;
		}
		
		PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_RELOAD, 		// eventtype
				this														// processor
				);
		
		synchronized(dbLock) {
			boolean isdefaultdb = false;
			int dbidx = getDatabaseIndex (databaseName);
			if (dbidx>=0) {
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
						PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_REMOVE,		// eventtype
						null,														// unknown sender
						this,														// processor
						anaEvent													// caused by the reload
						);
				removeDB(dbidx);
				if (defaultDatabaseIndex==dbidx) {
					defaultDatabaseIndex = -1;
					isdefaultdb = true;
				}
			}			
			return addDB(databaseDirName, databaseName, isdefaultdb);
		}
	}
	
	public boolean addDB(String databaseDirName, String databaseName, boolean isdefaultdb){
		if (databaseName == null) {
			if (Debug.on)
				Debug.println(ModuleName, Debug.DETAIL, ERROR_MSG_NO_DEFINED_DB);
			return false;
		}
		if (databaseDirName == null) {
			if (Debug.on)
				Debug.println(ModuleName, Debug.DETAIL, ERROR_MSG_NO_DEFINED_DBDIR);
			return false;
		}		
		PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_ADD, 		// eventtype
				this														// processor
				);
		synchronized(dbLock) {
			Database adb = new Database();
			
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
					adb,			// created object
					this,			// creator object
					anaEvent		// causer event
					);
			
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
					PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_IMPORT,	// eventtype
					this,													// sender
					adb, 													// receiver
					null													// unknown causer
					);			
			
			adb.importDB(databaseDirName, databaseName);
			int dbidx = dbList.size();
			addDB(dbidx, adb);
			
			if(recentWinners.containsKey(adb.databaseName)) recentWinners.remove(adb.databaseName);
			
			String winnerSet[] = new String[SpherePrefs.getIntProperty("SemanticLocationMapperWinnerSetSize", 7)];
			for (int c = 0; c < winnerSet.length; c++)
				winnerSet[c] = "<init>";
			
			recentWinners.put(adb.databaseName,winnerSet);
			incumbents.put(adb.databaseName,"<init>");
			if (isdefaultdb) defaultDatabaseIndex = dbidx;
		}
		return true;
	}

	/*
	 * Thread safe
	 */
	public Database removeDB(String databaseDirName, String databaseName) {
		if (databaseName == null) {
			if (Debug.on)
				Debug.println(ModuleName, Debug.DETAIL, ERROR_MSG_NO_DEFINED_DB);
			return null;
		}
		if (databaseDirName == null) {
			if (Debug.on)
				Debug.println(ModuleName, Debug.DETAIL, ERROR_MSG_NO_DEFINED_DBDIR);
			return null;
		}
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_REMOVE, 		// eventtype
				this														// processor
				);
		Database removedDB = null;
		synchronized(dbLock) {
			int dbidx = getDatabaseIndex (databaseName);
			if (dbidx>=0) {
				removedDB = removeDB(dbidx);
				if (defaultDatabaseIndex==dbidx) {
					defaultDatabaseIndex = -1;
				}
			}
		}
		return removedDB;
	}
	
	/**
	 * Adding a new Database
	 * NOT thread-safe
	 * 
	 * @param index:	index of new Database
	 * @param db:		new Database
	 */
	protected void addDB(int index, Database db){
		dbList.add(index, db);
	}
	
	/**
	 * Removing a Database
	 * NOT thread-safe
	 * 
	 * @param index:	index of the database to be removed
	 * @return:			The database removed
	 */
	protected Database removeDB(int index){
		return (Database) dbList.remove(index);
	}

	public void run() {
		Event event = null;
		BeaconReading[] brs = null;
		BeaconMeasurement bm = null;

		while (slmThread == Thread.currentThread()) {
			synchronized (eventQueue) {
				for (event = (Event) eventQueue.poll();
					 event == null && slmThread == Thread.currentThread();
					 event = (Event) eventQueue.poll()) {
					try {
						eventQueue.wait(timeout);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					if (Debug.on)
						Debug.println(ModuleName, Debug.DETAIL,
									  "event queue polling...");
				}
				if (Debug.on)
					Debug.println(ModuleName, Debug.DETAIL, "Got Event of type " + EventType.getName(event.getTypeVal()) + event.getSubTypeVal());
			}
			assert event != null : "event != null";
			PanoplyAnalyzerEvent anaEvent = null;
			if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventProcessing(event, this);
			if(event.getTypeVal() == EventType.EXTERNAL) {
				bm = (BeaconMeasurement) event.getAttachment();
				if (Debug.on && bm == null)
					Debug.println(ModuleName, Debug.WARNING,
								  "BeaconMeasurement is null. "
								  + "THIS SHOULDN'T EVER HAPPEN.");
				brs = bm.getReadings();
	
				if (Debug.on && brs == null) {
					Debug.println(ModuleName, Debug.INFO,
								  "Event attachment is null! " + 
								  "Inserting anyway.");
				}
				brb.add(brs);
	
				assert brb != null : "brb != null";
				
				if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventRecved(
						PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_BEACON_MEASUREMENT,	// eventtype
						null,															// unknown sender
						this,															// receiver
						anaEvent														// event causer
						);
	
				if (brb.toArray() == null) {
					if (Debug.on)
						Debug.println(ModuleName, Debug.WARNING,
									  "BeaconReadingBuffer is empty. "
									  + "Cannot estimate location. "
									  + "Continuing...");
					
					if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplySameEvent(
							anaEvent,									// the above event 
							PanoplyAnalyzerEvent.EVENTSTATUS_IGNORE,	// event is dropped
							anaEvent									// causer
							);
					
					continue;
				}
				synchronized (dbLock) {
					for (int i=0; i<dbList.size();i++) {
						boolean spherestate = (defaultDatabaseIndex==i);
						if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventProcessing(
								PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_EST_LOC,		// eventtype
								null,													// unknown sender
								this,													// processor
								anaEvent												// event causer
								);			
						estimateLocationAndSendEvent ((Database) dbList.get(i), brs, spherestate);
					}
				}
			} else if(event.getTypeVal() == EventType.TIMEWARP) {
				if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,"Resetting winner set (timewarp)");
				resetWinnerSets();

			} else if(event.getTypeVal() == EventType.LOCATION) {
				processLocationEvent ((LocationEvent) event);
			}
		} // while
		if (Debug.on)
			Debug.println(ModuleName, Debug.INFO, ModuleName + " stopped");
	}

	public void resetWinnerSets() {
		String winnerSet[];
		for(String loc : recentWinners.keySet()) {
			winnerSet = recentWinners.get(loc);
		
			for (int c = 0; c < winnerSet.length; c++)
				winnerSet[c] = "<init>";
		}
	}
	
	public void processLocationEvent (LocationEvent event) {
		if (event.getSubTypeVal() == EventSubType.ADDLOCDB) {
			AddLocationDBEvent e = (AddLocationDBEvent) event;
			RawTextDatabase rawDB = e.getRawDatabase();
			
			// right now if the database name is existed in local
			// machine, it will be overwritten
			if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,"Receiving new DB map "+rawDB.databaseName);
			rawDB.exportDB(databaseDirName, rawDB.databaseName);
			
			if (rawDB.doReloadDB) {
				if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,"Application request reload new DB map "+rawDB.databaseName);
				reloadDB (databaseDirName, rawDB.databaseName);
				Measurements.applyLocalizationMap = System.currentTimeMillis();
			}
			if (rawDB.isDefaultDB) {
				if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,"Application request change default DB map to "+rawDB.databaseName);
				setDefaultDB(rawDB.databaseName);
			}
		} else if (event.getSubTypeVal() == EventSubType.RELOADDB) {
			ReloadLocationDBEvent e = (ReloadLocationDBEvent) event;
			String dbname = e.getDatabaseName();
			
			// right now if the database name is existed in local
			// machine, it will be overwritten
			if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,"Re/loading new DB map");
			reloadDB (databaseDirName, dbname);
		} else {
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEvent(
					event,			// panoply event
					null,			// unknown creator
					null,			// unknown sender
					this,			// receiver
					PanoplyAnalyzerEvent.EVENTSTATUS_IGNORE	// event is dropped
					);
			if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,"Receiving "+event);
		}
	}
	
	/*
	 * Not thread-safe
	 */
	protected void estimateLocationAndSendEvent (Database adb, BeaconReading[] brs, boolean spherestate){
		String winner = null;
		String[] result = null;

		switch (version) {
		case 0:
			if (Debug.on) {
				Debug.println(ModuleName, Debug.WARNING,
							  "No version specified in " + 
							  "Panoply.properties");
				Debug.println(ModuleName, Debug.WARNING,
							  "Please set SemanticLocationMapperVersion");
				Debug.println(ModuleName, Debug.WARNING,
							  "Using version 4");
			}
		case 4:
			if (Debug.on)
				Debug.println(ModuleName, Debug.DETAIL,
							  "BeaconReadingBuffer Size: " +
							  brb.toArray().length);
			synchronized(adb) {
				winner = estimateLocation04(adb, brb.toArray());
			}
			break;
		case 5:
			if (brs == null) {
				if (Debug.on)
					Debug.println(ModuleName, Debug.WARNING,
								  "brs == null. " +
								  "Cannot estimate location. "
								  + "Continuing...");
				return;
			}
			synchronized(adb) {
				winner = estimateLocation05(adb, brs);
			}
			break;
		default:
			assert false : "version is valid";
		}

		assert winner != null : "winner != null";

		result = new String[4];

		rotateInWinner(winner,adb);
		winner = getWinner((String) incumbents.get(adb.databaseName),adb);

		result[0] = winner;
		result[1] = adb.lookupSSID(winner);
		result[2] = adb.databaseName;
		result[3] = adb.lookupGW(winner);

		
		if (((String) (incumbents.get(adb.databaseName))).equals(winner))
			publishRefresh(result);
		else {
			publishUpdate(result, spherestate);
			incumbents.put(adb.databaseName,winner);
		}
		
	}

	public String estimateLocation04(Database db, BeaconReading[] brs) {
		WiFiReading wfr;
		String mac;
		int signalStrength;

		LocationProfile lp;
		double median;
		double standardDeviation;

		HashMap<String, Double> locVotes = new HashMap<String, Double>();
		locVotes.put(TheVoid, voidThreshold);
		double vote;
		HashMap<String, Double> numVotes = new HashMap<String, Double>();
		numVotes.put(TheVoid, 1d);

		Vector<String> winners;
		String winner;

		for (BeaconReading br : brs) {
			wfr = (WiFiReading) br;

			mac = wfr.getBssid();
			signalStrength = wfr.getRssi();

			if (db.containsMac(mac)) {
				if (Debug.on)
					Debug.println(ModuleName, Debug.DETAIL, "Searching "
								  + db.listLocations().size()
								  + " locations for MAC: " + mac);
				for (String location : db.listLocations()) {
					if (location.startsWith(Anti))
						continue;

					vote = 0;
					if (!numVotes.containsKey(location))
						numVotes.put(location, 0d);

					if (db.containsMacLocation(mac, location)) {
						if (Debug.on)
							Debug.println(ModuleName, Debug.DETAIL,
										  mac + " contains key " + location);
						lp = db.getLocationProfile(mac, location);
						assert lp != null : "lp != null";
						vote = lp.voteOn(signalStrength);

						numVotes.put(location, numVotes.get(location) + 1);

						if (db.containsMacLocation(mac, Anti + location)) {
							if (Debug.on)
								Debug.println(ModuleName, Debug.DETAIL,
											  mac + " also contains key " +
											  Anti + location);
							lp = db.getLocationProfile(mac, Anti + location);
							assert lp != null : "lp != null";
							vote -= lp.voteOn(signalStrength);
						}
					} else if (db.containsMacLocation(mac, Anti + location)) {
						if (Debug.on)
							Debug.println(ModuleName, Debug.DETAIL,
										  mac + " only contains key " +
										  Anti + location);
						lp = db.getLocationProfile(mac, Anti + location);
						assert lp != null : "lp != null";
						vote -= lp.voteOn(signalStrength);
					}

					if (locVotes.containsKey(location))
						vote += locVotes.get(location);
					locVotes.put(location, vote);
				}
			} else if (Debug.on)
				Debug.println(ModuleName, Debug.EXTRAINFO,
							  "MAC: " + mac + " not in database");
		}

		winners = tallyVotes(locVotes, numVotes);

		//assert incumbent != null : "incumbent != null";
		assert winners != null : "winners != null";
		assert winners.size() > 0 : "winners.size() > 0";

		if (winners.size() == 1) {
			winner = winners.firstElement();
		} else if (winners.contains(incumbents.get(db.databaseName))) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.INFO,
							"Resolved tie.	Incumbent wins.");
			winner = incumbents.get(db.databaseName);
		} else {
			if (Debug.on)
				Debug.print(ModuleName, Debug.INFO,
							"Unresolved tie.  Picking arbitrarily.");
			winner = winners.firstElement();
		}

		if (winner.equals(TheVoid))
			voidThreshold = voidExitThreshold;
		else
			voidThreshold = voidEntryThreshold;

		return winner;
	}

	public String estimateLocation05(Database db, BeaconReading[] brs) {
		WiFiReading wfr;
		String mac;
		double rssi;

		Vector<ViewPoint> viewPoints;
		TreeMap<String, Double> readingSet = new TreeMap<String, Double>();
		SortedVector<String> macSet = new SortedVector<String>();

		Vector<String> winners;
		String winner;

		for(BeaconReading br : brs) {
			wfr = (WiFiReading) br;
			//System.out.println("BT: " + wfr.getBeacontime());
			mac = wfr.getBssid();
			rssi = wfr.getRssi();

			if(!db.containsMac(mac)) {
				if(Debug.on)
					Debug.println(ModuleName, Debug.EXTRAINFO,
								  "MAC: " + mac + " not in database");
			}

			if(!wfr.isInfrastructureMode()) {
				if(Debug.on)
					Debug.println(ModuleName, Debug.MOREINFO,
								  "MAC: " + mac + 
								  " is not in infrastructure mode");
				continue;
				
			} else {
				if(Debug.on)
					Debug.println(ModuleName, Debug.MOREINFO,
								  "MAC: " + mac + 
								  " IS in infrastructure mac");
			}
			
			if(wfr.getBssid().toLowerCase().equals("de:8d:33:22:9b:11")) {
				if(Debug.on)
					Debug.println(ModuleName, Debug.MOREINFO,
								  "dropping de:8d:33:22:9b:11");
				continue;
			}
			/*
			if(wfr.getBssid().toLowerCase().equals("00:15:f2:0a:ae:20")) {
				if(Debug.on)
					Debug.println(ModuleName, Debug.WARNING,
								  "dropping (SP-loc3) 00:15:F2:0A:AE:20");
				continue;
			}*/




			if(Debug.on && readingSet.containsKey(mac))
				Debug.println(ModuleName, Debug.WARNING,
							  "Clobbering readingSet entry for " + mac);
			readingSet.put(mac, rssi);
			macSet.insert(mac);
		}

		if(Debug.on)
			Debug.println(ModuleName, Debug.MOREINFO,
						  "Reading now contains " + macSet.size() + " macs");

		// if(Debug.on)
		// Debug.println(ModuleName, Debug.DETAIL,
		// "Searching " + db.listLocations().size() +
		// " locations for MAC: " + mac);

		viewPoints = db.getClosestMatchingViewPoints(macSet);
		if (viewPoints.size() == 0) {
			if (Debug.on) {
				Debug.println(ModuleName, Debug.DETAIL,
							  "Considering readingSet: " +
							  readingSet.toString());
				Debug.println(ModuleName, Debug.MOREINFO,
							  "No acceptable match found. " +
							  "Location is TheVoid.");
			}
			return TheVoid;
		}

		//winners = tallyVotes(viewPoint.checkReadingSet(readingSet));
		winners = tallyVotes(viewPoints,readingSet);
		if (winners.size() == 0)
			winners.add(0, (String)incumbents.get(db.databaseName));

		//assert incumbent != null : "incumbent != null";
		assert winners != null : "winners != null";
		assert winners.size() > 0 : "winners.size() > 0";

		if (winners.size() == 1) {
			winner = winners.firstElement();
		} else if (winners.contains(incumbents.get(db.databaseName))) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.INFO,
							"Resolved tie.	Incumbent wins.");
			winner = incumbents.get(db.databaseName);
		} else {
			if (Debug.on)
				Debug.print(ModuleName, Debug.INFO,
							"Unresolved tie.  Picking arbitrarily.");
			winner = winners.firstElement();
		}

		/*
		 * if(winner.equals(TheVoid)) voidThreshold = voidExitThreshold; else
		 * voidThreshold = voidEntryThreshold;
		 */
		return winner;
	}

	public Vector<String> tallyVotes(Vector<ViewPoint>matches, TreeMap<String,Double> readingSet) {
		Vector<String> winners = new Vector<String>();
		TreeMap<String,Double> voteScore = new TreeMap<String,Double>();
		Hashtable<String,Integer> numVotes = new Hashtable<String,Integer>();
		for(int i = 0;i<matches.size();i++) {
			TreeMap<String,Double> reading = (matches.elementAt(i).checkReadingSet(readingSet));
			
			for(String location : reading.keySet()) {
				Double votes = reading.get(location);
				if(location.equals(TheVoid)) {
					if(reading.size()==1) break;
					location+=canonicalRep(reading);
				}
				//System.out.println("Location: " + location + " , Votes: " + votes);
				if(voteScore.get(location)==null) {					
					voteScore.put(location,votes);
					numVotes.put(location,new Integer(1));
				} else {
					Integer nVotes = numVotes.get(location);
					voteScore.put(location,((voteScore.get(location) * nVotes) + votes)/(nVotes+1));
					//System.out.println(location +((voteScore.get(location) * nVotes) + votes)/(nVotes+1)); 
					numVotes.put(location,nVotes+1);
				}
			}
			
		}
		
		
		Double winningVote = new Double(0);

		for(String loc : voteScore.keySet()) {
			Double votes = voteScore.get(loc);
			
			if(votes>winningVote) { 
				if(loc.startsWith(TheVoid)) {
					boolean voidIncludesWinner = false;
						for(int i = 0 ; i <winners.size();i++) {
							if(loc.contains(winners.elementAt(i)))
								voidIncludesWinner = true;
						}
						if(voidIncludesWinner) {
							winningVote = votes;
							winners.clear();
							winners.add(TheVoid);
							if(Debug.on) Debug.print(ModuleName,Debug.INFO,"Void Winner: " + loc + "," + winningVote);
						}
				} else {
					winningVote = votes;
					winners.clear();
					winners.add(loc);
					if(Debug.on) Debug.print(ModuleName,Debug.INFO,"Non-void Winner: " + loc + "," + winningVote);
				}
			} else if (votes == winningVote) {
				winners.add(loc);
			}
		}
		
		
		return winners;
	}
	
	public Vector<String> tallyVotes(AbstractMap<String, Double> locVotes,
									 AbstractMap<String, Double> numVotes) {
		double maxVotes = 0;
		double votes;
		Vector<String> winners = new Vector<String>();

		for (String location : locVotes.keySet()) {
			votes = locVotes.get(location) / numVotes.get(location);

			if (Debug.on)
				Debug.println(ModuleName, Debug.EXTRAINFO,
							  "Tallying votes: " + votes + "\t" + location);

			if (maxVotes < votes) {
				maxVotes = votes;
				winners.clear();
				winners.add(location);
			} else if (maxVotes == votes) {
				winners.add(location);
			}
		}

		if (Debug.on) {
			String result = "";
			for (String winner : winners) {
				result += "\t" + winner + " has ";
				result += locVotes.get(winner) / numVotes.get(winner)
					+ " votes\n";
			}
			Debug.print(ModuleName, Debug.INFO, result);
		}

		return winners;
	}

	public static Vector<String> tallyVotes(TreeMap<String, Double> locVotes) {
		double maxVotes = 0;
		double votes;
		Vector<String> winners = new Vector<String>();

		for (String location : locVotes.keySet()) {
			votes = locVotes.get(location);

			if (Debug.on)
				Debug.println(ModuleName, Debug.EXTRAINFO,
							  "Tallying votes: " + votes + "\t" + location);

			if (maxVotes < votes) {
				maxVotes = votes;
				winners.clear();
				winners.add(location);
			} else if (maxVotes == votes) {
				winners.add(location);
			}
		}

		if (Debug.on) {
			String result = "";
			for (String winner : winners) {
				result += "\t" + winner + " has ";
				result += locVotes.get(winner) + " votes\n";
			}
			Debug.print(ModuleName, Debug.INFO, result);
		}

		return winners;
	}

	public void rotateInWinner(String winner, Database adb) {
		String[] winnerSet = recentWinners.get(adb.databaseName);
		for (int c = 0; c < (winnerSet.length - 1); c++)
			winnerSet[c] = winnerSet[c + 1];
		winnerSet[winnerSet.length - 1] = winner;
	}

	public String getWinner(String incumbent, Database adb) {
		String winnerSet[] = recentWinners.get(adb.databaseName);
		boolean incumbentIsInSet = false;
		int incumbentVotes = 0;
		String candidates[] = new String[winnerSet.length];
		int candidatevotes[] = new int[winnerSet.length];
		int lastused = -1;
		for (int i = 0; i < candidates.length; i++)
			candidates[i] = "";
		Integer freq;
		for (int c = 0; c < winnerSet.length; c++) {
			if (!incumbentIsInSet)
				if (winnerSet[c].equals(incumbent))
					incumbentIsInSet = true;
			int candidateNumber = lookupCandidate(winnerSet[c], candidates);
			if (candidateNumber < 0) {
				candidates[++lastused] = winnerSet[c];
				candidatevotes[lastused]++;
			} else {
				candidatevotes[candidateNumber]++;
			}
		}
		int winner = 0, currentmax = 0;
		for (int j = 0; j < candidatevotes.length; j++) {
			if (candidatevotes[j] > currentmax) {
				winner = j;
				currentmax = candidatevotes[j];
			}
		}

		//if (candidates[winner].equals("TheVoid") && incumbentIsInSet) {
		if (candidates[winner].equals("TheVoid") && incumbentIsInSet) {
			int incumbentVal = lookupCandidate(incumbent, candidates);
			if (Debug.on)
				Debug.println(ModuleName, Debug.INFO,
							  adb.databaseName + ": Winner is (incumbent)" + incumbent +
							  " with " + candidatevotes[incumbentVal]
							  + " votes.");
			return incumbent;
		}

		
		if(candidatevotes[winner] >= Math.ceil(3*winnerSet.length/4)) { 
			if (Debug.on)
				Debug.println(ModuleName, Debug.INFO,
							  adb.databaseName +": Winner is " + candidates[winner] +
							  " with " + candidatevotes[winner] + " votes.");

			return candidates[winner];
		} else  if(incumbentIsInSet) { 
			if (Debug.on)
				Debug.println(ModuleName, Debug.INFO,
							  adb.databaseName +": Winner is (incumbent) " + incumbent +
							  " but " + candidates[winner] +" has " + candidatevotes[winner] + " votes.");

			return incumbent;
		} else return TheVoid;

	}

	public int lookupCandidate(String candidate, String[] candidateSet) {
		for (int c = 0; c < candidateSet.length; c++) {
			if (candidateSet[c].equals(candidate))
				return c;
		}
		return -1;
	}

	public void publishUpdate(String[] result, boolean spherestate) {
        WiFiReading wfr;
        Hashtable macSsid = new Hashtable();
        Hashtable macMode = new Hashtable();
        if(brb!=null)
	        for (BeaconReading br : brb.toArray()) {
	            wfr = (WiFiReading) br;
	            macSsid.put(wfr.getBssid(), wfr.getSsid());
	            macMode.put(wfr.getBssid(), wfr.isInfrastructureMode());
	        }
        sendMyEvent(new LocationEvent(EventSubType.UPDATE, macSsid, macMode, result));
		//sm.queueEvent(new LocationEvent(EventSubType.UPDATE, result));
        if (spherestate) 
        	sendMyEvent (new StateEvent(new String[] {"Location",result[0]}));
		if(!Debug.on) return;

		try {
			java.applet.AudioClip clip =
				java.applet.Applet.newAudioClip(new URL("file:wildeep.wav"));
			clip.play();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public void publishRefresh(String[] result) {
        WiFiReading wfr;
        Hashtable macSsid = new Hashtable();
        Hashtable macMode = new Hashtable();
		BeaconReadingBuffer brb2 = brb;
		try {
		if(brb2!=null)
	        for (BeaconReading br : brb2.toArray()) {
	            wfr = (WiFiReading) br;
	            macSsid.put(wfr.getBssid(), wfr.getSsid());
	            macMode.put(wfr.getBssid(), wfr.isInfrastructureMode());
	        }
        sendMyEvent(new LocationEvent(EventSubType.REFRESH, macSsid, macMode, result));
		//sm.queueEvent(new LocationEvent(EventSubType.REFRESH, result));
		} catch(NullPointerException npe) {
			if(Debug.on) Debug.println(ModuleName,Debug.WARNING,"Caught NullPointerException in publishRefresh");
			npe.printStackTrace();
		}
	}

	public String canonicalRep(TreeMap<String,Double> reading) {
		StringBuffer sb = new StringBuffer();
		for(String loc : reading.keySet()) {
			if(!loc.equals("TheVoid"))
				sb.append(loc);
		}
		return new String(sb);
	}
}
