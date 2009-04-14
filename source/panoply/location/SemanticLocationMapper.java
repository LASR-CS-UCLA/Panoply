package panoply.location;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

import java.lang.Exception;
import java.lang.Double;
import java.lang.Math;
import java.lang.String;

import java.net.URL;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.AbstractMap;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.StringTokenizer;
import java.util.TreeMap;
import java.util.Vector;

import org.placelab.core.BeaconMeasurement;
import org.placelab.core.BeaconReading;
import org.placelab.core.WiFiReading;

import analyzer.event.AnalyzerEvent;
import analyzer.log.AnalyzerEventParameter;

import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.CodeID;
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
	public final static String DefaultLoadLocationModuleTag = "LoadLocationModule";
	public final static String DefaultOverrideLocalizationTag = "OverrideLocalization";
	public final static String YESTag = "YES";
	public final static String NOTag = "NO";
	final static String ERROR_MSG_NO_DEFINED_DB = "Pleade define a default DB name in the property file "+DefaultDBStringTag;
	final static String ERROR_MSG_NO_DEFINED_DBDIR = "Pleade define a default DB Dir name in the property file";
	
	public static int MEASUREMENT_READ_MODE_WIFI = 0;
	public static int MEASUREMENT_READ_MODE_USER = 1;
	public static String MEASUREMENT_READ_MODE_WIFI_STR = "wifi";
	public static String MEASUREMENT_READ_MODE_USER_STR = "user";

	boolean overrideLocalization = false;
	String overrideLocalizationFileName = "/root/workspace/Panoply/overrideloc.txt";
	
    ////////  ----- ONLY for LOCALIZATION TESTS ----- ////////
    static final int readingsPerEvent = 100;
    static int ecount = 0;
    static int totalCount = 0;
    static String checkingLocation = "TheVoid";
    static String determinedLocation;
    static Vector locationUpdates = new Vector(0,1);
    static int correctLocation = 0;
    static int maxCount = 0;
    ////////  ----- DONE LOCALIZATION TESTS ----- ////////
    
	boolean assertionsEnabled;	
	int measurementReadingMode;
	Vector<Database> dbList;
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

	public SemanticLocationMapper(SphereManager sm) {
		if (Debug.on)
			Debug.println(ModuleName, Debug.DETAIL, "in Constructor");
		init();

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				CodeID.P_SEMAN_LOC_MAP_CREATED,
				this,		// createdObject
				sm, 		// creatorObject
				sm,			// conditionEvent
				null		// no extra param
				);
		
		this.sm = sm;
		setOutgoingEventHandler(sm);				// where all outgoing event will be sent to
		sendMyEvent(new RegistryEvent(this));

		if (Debug.on)
			Debug.println(ModuleName, Debug.DETAIL, "declaring database");

		// following code must be executed only after calling the init()
		synchronized(dbLock) {
			dbList = new Vector<Database>();
			defaultDatabaseIndex = -1;
			addDB(databaseDirName, defaultDBName, true);	// load default DB
		}
		start();
	}	
	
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
		
		if (SpherePrefs.getProperty(DefaultOverrideLocalizationTag, NOTag).equals(NOTag)) overrideLocalization=false;
		else overrideLocalization=true;
        
        // Read appropriate map based on device type
        if(defaultDBName != null)
        {
            StringTokenizer dbst = new StringTokenizer(defaultDBName,",");
            String devType = SpherePrefs.getProperty("DeviceType","Unknown");
            String first = "";
            while(dbst.hasMoreTokens())
            {
                String dtype = dbst.nextToken();
                if(!dbst.hasMoreTokens())
                    break;
                String mapname = dbst.nextToken();
                if(!first.equals(""))
                    first = mapname;
                if(dtype.equals(devType))
                {
                    defaultDBName = mapname;
                    break;
                }
            }
            if(!first.equals(""))
                defaultDBName = first;
        }

		version = SpherePrefs.getIntProperty("SemanticLocationMapperVersion",
											 0);

		voidEntryThreshold = SpherePrefs.getDoubleProperty("VoidEntryThreshold", 0.05);
		voidExitThreshold = SpherePrefs.getDoubleProperty("VoidExitThreshold",
														  0.36);
		measurementReadingMode = MEASUREMENT_READ_MODE_WIFI;
	}

	public void run() {
		Event event = null;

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
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(event, this);
			if(event.getTypeVal() == EventType.EXTERNAL) {
				getReadingMeasurements(event);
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
	
	/**
	 * @param dbname
	 * @return the index to the database, -1 if not found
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
		if (logEventQueued(event)){		// logging trace for analyzer
			if (event.getSubTypeVal() == EventSubType.DISCOVERY || event.getTypeVal() == EventType.TIMEWARP
					|| event.getTypeVal() == EventType.LOCATION) {
				synchronized (eventQueue) {
					eventQueue.offer(event);
					eventQueue.notifyAll();
				}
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
		
		AnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_RELOAD, 		// eventtype
				this														// processor
				);
		
		synchronized(dbLock) {
			boolean isdefaultdb = false;
			int dbidx = getDatabaseIndex (databaseName);
			if (dbidx>=0) {
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
						null,														// protocolID
						PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_REMOVE,		// eventtype
						null,														// unknown sender
						this,														// processor
						anaEvent,													// caused by the reload
						new AnalyzerEventParameter(ParameterName.LocDBName, databaseName)	// param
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
		AnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_ADD, 		// eventtype
				this														// processor
				);
		synchronized(dbLock) {
			Database adb = new Database();
			
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
					PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_IMPORT,	// eventtype
					this,													// sender
					adb, 													// receiver
					anaEvent												// causer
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
	
	public void getReadingMeasurements(Event event){
		if (measurementReadingMode != this.MEASUREMENT_READ_MODE_WIFI) return;
		
		BeaconReading[] brs = null;
		BeaconMeasurement bm = null;
		
        Object atch = event.getAttachment();
        if(atch instanceof String[])
        {
            String[] readings = (String[]) atch;
            bm = new BeaconMeasurement(System.currentTimeMillis());
            for(int i=0;i<readings.length;i++)
            {
                java.util.StringTokenizer rst = new java.util.StringTokenizer(readings[i]," \t");
                if(rst.hasMoreTokens())
                {
                    rst.nextToken();
                    String bssid = rst.nextToken().trim();
                    rst.nextToken();
                    int rssi = Integer.parseInt(rst.nextToken().trim());
                    String ssid = rst.nextToken().trim();
                    WiFiReading wfr = new WiFiReading(bssid,ssid,rssi,false,true);
                    bm.addReading(wfr);
                }
            }
        }
        else if(atch instanceof BeaconMeasurement)
            bm = (BeaconMeasurement) atch;
        else if(atch instanceof Vector)
        {   // DUMMY: for the purpose of simulating location
            //String filename = atch.toString();
            Vector readings = (Vector) atch;
            try{
                //parseBeaconTraceFileAndSendExternalEvent(filename);
                parseReadingsAndEstimateLocation(readings);
            } catch(FileNotFoundException fnfe) {fnfe.printStackTrace();}
            catch(IOException ioe) {ioe.printStackTrace();}
            return;
        }
		//bm = (BeaconMeasurement) event.getAttachment();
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
		
		AnalyzerEvent anaEvent;
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventRecved(
				null,		// protocolID
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_BEACON_MEASUREMENT,	// eventtype
				null,															// unknown sender
				this,															// receiver
				null														// event causer
				);

		if (brb.toArray() == null) {
			if (Debug.on)
				Debug.println(ModuleName, Debug.WARNING,
							  "BeaconReadingBuffer is empty. "
							  + "Cannot estimate location. "
							  + "Continuing...");
			
			if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplySameEvent(
					anaEvent,									// the above event 
					AnalyzerEvent.EVENTSTATUS_IGNORE,	// event is dropped
					anaEvent									// causer
					);
			
			return;
		}
		synchronized (dbLock) {
			for (int i=0; i<dbList.size();i++) {
				boolean spherestate = (defaultDatabaseIndex==i);
				if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventProcessing(
						null,													// protocolID
						PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_EST_LOC,		// eventtype
						null,													// unknown sender
						this,													// processor
						anaEvent,												// event causer
						new AnalyzerEventParameter(ParameterName.LocDBName, dbList.get(i).databaseName)
						);			
				estimateLocationAndSendEvent ((Database) dbList.get(i), brs, spherestate);
			}
		}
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
			// ANALYZER
			if (PanoplyLogger.on){
				// lower level causal
				// AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(event);				
				// event.removeObjectStateLayer();		// going up one layer
				PanoplyLogger.logPanoplyEventProcessing(CodeID.P_SEMAN_LOC_MAP_LOC_ADDLOCDB_PROCESS,
						event, this);
			}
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
				if (PanoplyLogger.on){
					int dbidx = getDatabaseIndex(rawDB.databaseName);
					if (dbidx>=0)
						PanoplyLogger.logPanoplyObjectCreated(
								CodeID.P_DB_CREATE_RELOAD,
								dbList.get(dbidx),	// createdObject
								this, 				// creatorObject
								event,				// conditionEvent
								null
								);
				}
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
		} else if (event.getSubTypeVal()== EventSubType.MANUALLOC){
			processManualLocation(event);
		} else if (event.getSubTypeVal() == EventSubType.LOCATIONMODE){
			processLocationMode(event);
		}
		
		else {
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventIgnored(
					null,			// protocolID
					event,			// analyzerEventInterface
					this			// receiver
					);
			if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,"Receiving "+event);
		}
	}

	public void processManualLocation(Event event){
		if (measurementReadingMode != MEASUREMENT_READ_MODE_USER) return;
		String[] attachment = (String[]) event.getAttachment();
		String dbname = attachment[0];
		String winner = attachment[1];
		int dbindex = getDatabaseIndex(dbname);
		if (dbindex < 0){
			if (Debug.on) Debug.println(ModuleName, Debug.WARNING,
						  "Can't find matching database name " + dbname);
			return;
		}
		Database adb = dbList.get(dbindex);
		boolean spherestate = (defaultDatabaseIndex==dbindex);
		processLocation(winner, adb, spherestate);				
	}
	
	public void processLocationMode(Event event){
		String mode = (String) event.getAttachment();
		if (mode.equals(MEASUREMENT_READ_MODE_USER_STR)){
			measurementReadingMode = MEASUREMENT_READ_MODE_USER;
		} else if (mode.equals(MEASUREMENT_READ_MODE_WIFI_STR)){
			measurementReadingMode = MEASUREMENT_READ_MODE_WIFI;
		} else {
			if (Debug.on) Debug.println(ModuleName, Debug.WARNING,
					  "Invalid location mode " + mode);			
		}
	}

    public void measureLocalization()
    {
        String path = SpherePrefs.getProperty("LocalizationMeasurementsDirectory");
        File tracedir = new File(path);
        if(tracedir.isDirectory())
        {
            File[] files = tracedir.listFiles();
            for(int chunkiness = 1; chunkiness <= 10;chunkiness++)
            {
                ViewPoint.chunkiness = chunkiness;
                double fuzzMax = 50.0/chunkiness;
                for(int fuzziness = 1; fuzziness <= (int)fuzzMax;fuzziness++)
                {
                    System.out.println("SLM: Starting test for (c,f): " + chunkiness + "," + fuzziness);
                    ViewPoint.fuzziness = fuzziness;
                    int sentCount = 0;
        		    Vector newLocs;
        		    Vector newLocCounts;
        		    int max = 0;
                    for(int i=0;i<files.length;i++)
                    {
                        String fname = files[i].getAbsolutePath();
                        if(fname.endsWith(".trace"))
                        {
                            String filename = files[i].getName();
                            StringTokenizer st = new StringTokenizer(filename,"-");
                            int x = Integer.parseInt(st.nextToken());
                            int y = Integer.parseInt(st.nextToken());
                            System.out.println("Starting localization test for (" + x + "," + y + ")");
                            String tok = st.nextToken();
                            StringTokenizer st1 = new StringTokenizer(tok,".");
                            String locID = st1.nextToken();
                            if(!(locID.endsWith("A") || locID.endsWith("D") || locID.endsWith("E")))
                                checkingLocation = "TheVoid";
                            else
                                checkingLocation = locID;
                            try{
                                sentCount = parseBeaconTraceFileAndSendExternalEvent(fname);
                            } catch(FileNotFoundException fnfe) {} catch(IOException ioe) {}
                            while(true)
                            {
                                if(ecount == sentCount)
                                    break;
                            }
                            newLocs = new Vector(0,1);
                            newLocCounts = new Vector(0,1);
                            for(int j=0;j<locationUpdates.size();j++)
                            {
                                String loc = locationUpdates.elementAt(j).toString();
                                boolean found = false;
                                for(int k=0;k<newLocs.size();k++)
                                {
                                    String newloc = newLocs.elementAt(k).toString();
                                    if(newloc.equals(loc))
                                    {
                                        int lc = Integer.parseInt(newLocCounts.elementAt(k).toString());
                                        newLocCounts.setElementAt(lc+1,k);
                                        found = true;
                                        break;
                                    }
                                }
                                if(!found)
                                {
                                    newLocs.addElement(loc);
                                    newLocCounts.addElement(1);
                                }
                            }
                            max = 0;
                            if(newLocCounts.size() == 0)
                            {
                                determinedLocation = "TheVoid";
                                max = 0;
                            }
                            else
                            {
                                max = Integer.parseInt(newLocCounts.elementAt(0).toString());
                                determinedLocation = newLocs.elementAt(0).toString();
                            }
                            for(int j=0;j<newLocCounts.size();j++)
                            {
                                int lc = Integer.parseInt(newLocCounts.elementAt(j).toString());
                                if(max < lc)
                                {
                                    max = lc;
                                    determinedLocation = newLocs.elementAt(j).toString();
                                }
                            }
                            try{
                                File f = new File("localization_tests/c" + ViewPoint.chunkiness +
                                        "f" + ViewPoint.fuzziness);
                                if(!f.exists())
                                    f.createNewFile();
                                FileWriter fw = new FileWriter("localization_tests/c" + ViewPoint.chunkiness +
                                        "f" + ViewPoint.fuzziness,true);
                                fw.append(new String(x + " " + y + " " + checkingLocation + " " + 
                                        determinedLocation + " " + max + " " + correctLocation + " " +
                                        totalCount + "\n"));
                                fw.close();
                                
                                // Reset the databases
                                ecount = 0;
                                totalCount = 0;
                				max = 0;
                				correctLocation = 0;
                				locationUpdates.clear();
                                synchronized(dbLock) {
                                    dbList = new Vector();
                                    defaultDatabaseIndex = -1;
                                    reloadDB(databaseDirName, defaultDBName);
                                }
                                resetWinnerSets();
                            } catch(IOException ioe) {ioe.printStackTrace();}
                        }
                    }
                }
            }
        }
        System.exit(0);
    }
    
    void parseReadingsAndEstimateLocation(Vector readings)
    throws FileNotFoundException, IOException
    {
        long currTimestamp = -1;
        Vector bms = new Vector(0,1);
        BeaconMeasurement bm = new BeaconMeasurement(System.currentTimeMillis());
        WiFiReading wfr = null;
        if(readings != null && readings.size() > 0)
        {
            java.util.StringTokenizer rst = 
                new java.util.StringTokenizer(readings.elementAt(0).toString()," \t");
            if(rst.hasMoreTokens())
            {
                currTimestamp = Long.parseLong(rst.nextToken());
                String bssid = rst.nextToken().trim();
                rst.nextToken();
                int rssi = Integer.parseInt(rst.nextToken().trim());
                String ssid = rst.nextToken().trim();
                wfr = new WiFiReading(bssid,ssid,rssi,false,true);
                bm.addReading(wfr);
            }
            for(int i=1;i<readings.size();i++)
            {
                rst = new java.util.StringTokenizer(readings.elementAt(i).toString()," \t");
                if(rst.hasMoreTokens())
                {
                    long timestamp = Long.parseLong(rst.nextToken());
                    if(currTimestamp != timestamp)
                    {
                        bms.addElement(bm);
                        bm = new BeaconMeasurement(System.currentTimeMillis());
                        currTimestamp = timestamp;
                    }
                    String bssid = rst.nextToken().trim();
                    rst.nextToken();
                    int rssi = Integer.parseInt(rst.nextToken().trim());
                    String ssid = rst.nextToken().trim();
                    wfr = new WiFiReading(bssid,ssid,rssi,false,true);
                }
                bm.addReading(wfr);
            }
            bms.addElement(bm);
        }
        int npack = bms.size();
        npack = 30;
        for(int j=0;j<npack;j++)
        {
            BeaconMeasurement vbm = (BeaconMeasurement) bms.elementAt(j);
            BeaconReading brs[] = vbm.getReadings();
            synchronized (dbLock) {
                for (int i=0; i<dbList.size();i++) {
                    boolean spherestate = (defaultDatabaseIndex==i);
                    brb.add(brs);
                    estimateLocationAndSendEvent ((Database) dbList.get(i), brs, spherestate);
                }
            }
        }
        return;
    }
    
    int parseBeaconTraceFileAndSendExternalEvent(String filename)
    throws FileNotFoundException, IOException
    {
        FileReader fr = new FileReader(filename);
        BufferedReader br = new BufferedReader(fr);
        int sentCount = 0;
        int count = 0;
        long currTimestamp = -1;
        Vector bms = new Vector(0,1);
        BeaconMeasurement bm = new BeaconMeasurement(System.currentTimeMillis());
        String readings = br.readLine();
        WiFiReading wfr = null;
        if(readings != null)
        {
            readings = readings.trim();
            count++;
            java.util.StringTokenizer rst = new java.util.StringTokenizer(readings," \t");
            if(rst.hasMoreTokens())
            {
                currTimestamp = Long.parseLong(rst.nextToken());
                String bssid = rst.nextToken().trim();
                rst.nextToken();
                int rssi = Integer.parseInt(rst.nextToken().trim());
                String ssid = rst.nextToken().trim();
                wfr = new WiFiReading(bssid,ssid,rssi,false,true);
            }
            while(true)
            {
                bm.addReading(wfr);
                readings = br.readLine();
                if(readings == null)
                {
                    bms.addElement(bm);
                    break;
                }
                readings = readings.trim();
                count++;
                rst = new java.util.StringTokenizer(readings," \t");
                if(rst.hasMoreTokens())
                {
                    long timestamp = Long.parseLong(rst.nextToken());
                    if(currTimestamp != timestamp)
                    {
                        bms.addElement(bm);
                        bm = new BeaconMeasurement(System.currentTimeMillis());
                        currTimestamp = timestamp;
                        //System.out.println("Sent out location estimation queries: " + count);
                    }
                    String bssid = rst.nextToken().trim();
                    rst.nextToken();
                    int rssi = Integer.parseInt(rst.nextToken().trim());
                    String ssid = rst.nextToken().trim();
                    wfr = new WiFiReading(bssid,ssid,rssi,false,true);
                }
            }
        }
        br.close();
        fr.close();
        int npack = bms.size();
        //npack = 300;
        for(int j=0;j<npack;j++)
        {
            BeaconMeasurement vbm = (BeaconMeasurement) bms.elementAt(j);
            BeaconReading brs[] = vbm.getReadings();
            synchronized (dbLock) {
                for (int i=0; i<dbList.size();i++) {
                    boolean spherestate = (defaultDatabaseIndex==i);
                    //System.out.println("Sending beacon number: " + sentCount);
                    estimateLocationAndSendEvent ((Database) dbList.get(i), brs, spherestate);
                }
            }
            sentCount++;
        }
        return sentCount;
    }
    
	/*
	 * Not thread-safe
	 */
	protected void estimateLocationAndSendEvent (Database adb, BeaconReading[] brs,
					boolean spherestate){
		String winner = null;

		switch (version) {
		case 0:
			if (Debug.on) {
				Debug.println(ModuleName, Debug.WARNING,
							  "No version specified in " + 
							  "Panoply.properties");
				Debug.println(ModuleName, Debug.WARNING,
							  "Please set SemanticLocationMapperVersion");
				Debug.println(ModuleName, Debug.WARNING,
							  "Using version 5");
			}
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
		case 4:
			if (Debug.on)
				Debug.println(ModuleName, Debug.DETAIL,
							  "BeaconReadingBuffer Size: " +
							  brb.toArray().length);
			synchronized(adb) {
				winner = estimateLocation04(adb, brb.toArray());
			}
			break;

		
		default:
			assert false : "version is valid";
		}

		assert winner != null : "winner != null";


		rotateInWinner(winner,adb);
		winner = getWinner((String) incumbents.get(adb.databaseName),adb);
		processLocation(winner, adb, spherestate);		
	}
	
	public void processLocation(String winner, Database adb, boolean spherestate){
		String[] result = null;
        ecount++;
        if(!(winner.equals("<init>")))
        {
            totalCount++;
            locationUpdates.addElement(new String(winner));
            if(winner.endsWith(checkingLocation))
                correctLocation++;
        }
        
        if (overrideLocalization){
        	try {
				BufferedReader input = new BufferedReader(new FileReader(new File(overrideLocalizationFileName)));
				String line = input.readLine();
				if (line!=null){
					StringTokenizer st = new StringTokenizer(line);
					String dbname = st.nextToken();
					String loc = st.nextToken();
					if (adb.databaseName.equals(dbname)){
						winner = loc;
					}
				}
			} catch (FileNotFoundException e) {
				// TODO Auto-generated catch block
				// e.printStackTrace();
			} catch (IOException e){
				// e.printStackTrace();
			}
        }
        
		result = new String[4];
		
		
        
		result[0] = winner;
		result[1] = adb.lookupSSID(winner);
		result[2] = adb.databaseName;
		result[3] = adb.lookupGW(winner);

		
		if(Measurements.on)
			if(!result[0].equals("TheVoid") && !result[0].equals("<init>"))
				if(Measurements.measurementMode == Measurements.INTFICRESCUE && Measurements.localize==0) {
					System.out.println("LocativeMedia: Setting localize time");
					Measurements.localize = System.currentTimeMillis();
					
				}
		
		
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
			if(wfr.getBeacontime()>windowSize) continue;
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
        LocationEvent evt = new LocationEvent(EventSubType.UPDATE, macSsid, macMode, result); 
    	// ANALYZER
        if (PanoplyLogger.on){        	
        	PanoplyLogger.logPanoplyObjectCreated(
        			CodeID.P_SEMAN_LOC_MAP_UPDATE,
        			evt, this, dbList.get(getDatabaseIndex(result[2])),
        			null);
        	// evt.addObjectStateLayer();		// preparing to go down protocol layer
        }
        sendMyEvent(evt);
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
        	LocationEvent evt = new LocationEvent(EventSubType.REFRESH, macSsid, macMode, result);
	    	// ANALYZER
	        if (PanoplyLogger.on){        	
	        	PanoplyLogger.logPanoplyObjectCreated(
	        			CodeID.P_SEMAN_LOC_MAP_REFRESH,
	        			evt, this, dbList.get(getDatabaseIndex(result[2])),
	        			null
	        			);
	        	// evt.addObjectStateLayer();		// preparing to go down protocol layer
	        }
	        sendMyEvent(evt);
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
