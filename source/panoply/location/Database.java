/*
 * NOT thread-safe
 */
package panoply.location;

import java.io.BufferedWriter;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.InputStreamReader;


import java.lang.Double;

import java.util.HashMap;
import java.util.Set;
import java.util.TreeMap;
import java.util.StringTokenizer;
import java.util.Vector;

import panoply.location.Measurement;

import panoply.utils.debug.*;
import panoply.utils.SortedVector;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.CodeID;
import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;

public class Database extends DefaultStatelessAnalyzerObject {
	final static String ModuleName = "Database";
	public static String LocSSIDFileName = "locssids"; 

	File databaseDir;
	String databaseDirName;
	protected String databaseName;

	HashMap<String, String> locSSIDs;
	HashMap<String, String> locGWs;
	HashMap<String,AccessPoint> accessPoints;
	HashMap<String,LocationScene> locationScenes;

	ViewPointSet viewPoints;
	TreeMap<Long,Measurement> measurements;
	

	public Database() {
		boolean assertionsEnabled = false;
		assert assertionsEnabled = true;
		if(Debug.on && !assertionsEnabled) {
			Debug.println(ModuleName, Debug.WARNING, 
						  "Error: Database contains " +
						  "assertions, but assertions are not\nenabled.  " +
						  "you must enable them with java -ea");
			System.exit(-1);
		}
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				CodeID.P_DB_CREATE,		// protocolID
				this, 						// createdObject
				null, 						// creatorObject
				null, 						// conditionEvent
				null						// no extraParameter
				);

		locSSIDs = new HashMap<String, String>();
		locGWs = new HashMap<String, String>();
		accessPoints = new HashMap<String,AccessPoint>();
		locationScenes = new HashMap<String,LocationScene>();
		viewPoints = new ViewPointSet();
		measurements = new TreeMap<Long,Measurement>();
	}
	
	public boolean isSameDB (String dbname) {
		if (dbname==null) return false;
		return dbname.equals(databaseName);
	}

	public String lookupSSID(String location) {
		return locSSIDs.get(location);
	}
	
	public String lookupGW(String location) {
		return locGWs.get(location);
	}

	void addReading(long timestamp, String mac, Double rssi, String location) {
		// if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(eventtype, this, null);
		AccessPoint ap = accessPoints.get(mac);

		if(ap == null) {
			ap = new AccessPoint(mac);
			accessPoints.put(mac, ap);
		}

		ap.addReading(timestamp, rssi, location);
		updateLocationScene(location, mac, ap);
	}

	double checkReading(long timestamp, String mac, Double rssi, String location) {
		if(accessPoints.containsKey(mac))
			return accessPoints.get(mac).checkReading(timestamp, rssi, location);
		if(Debug.on)
			Debug.println(ModuleName, Debug.INFO,
						  "Mac: " + mac + " not in database.");
		assert false;
		return -1;
	}

	Vector<ViewPoint> getClosestMatchingViewPoints(SortedVector<String> macSet) {
		return viewPoints.getClosestMatchingViewPoints(macSet);
	}

	
	ViewPoint getClosestMatchingViewPoint(SortedVector<String> macSet) {
		return viewPoints.getClosestMatchingViewPoint(macSet);
	}

	void printStats(String location) {
		assert locationScenes.containsKey(location);
		locationScenes.get(location).printStats();
	}


	/*
	 * databaseDir MUST be valid (never call this directly)
	 */
	protected void exportDB(boolean append) {
		HashMap<String,BufferedWriter> bufferedWriters;
		String mac;
		BufferedWriter bw;

		bufferedWriters = getBufferedWriters(append);
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_EXPORT,	// event
				this	// processor
				);

		// export the MAC DB
		for(Object o : accessPoints.keySet()) {
			mac = (String) o;
			bw = bufferedWriters.get(mac);
			assert bw != null : "bw != null";

			try {
				accessPoints.get(mac).toFile(bw);
			} catch(Exception e) {
				e.printStackTrace();
			}
		}
		
		// export the locESSIDs
		File locESSIDFile = new File (databaseDir, LocSSIDFileName);
		exportLocESSIDs (locESSIDFile, append, locSSIDs, locGWs);
	}
	
	/*
	 * Export locESSID from HashTable locssid to file
	 */
	public static void exportLocESSIDs (File locESSIDFile, boolean append, 
			HashMap<String, String> locssid,
			HashMap<String, String> locgw) {
		try{
			BufferedWriter bw = new BufferedWriter(new FileWriter(locESSIDFile,append));
			for (String loc : locssid.keySet()) {
				bw.write(loc + " " + locssid.get(loc));
				String gw = locgw.get(loc); 
				if (gw!=null) bw.write (" " + gw);
				bw.write("\n");
			}
			bw.flush();
			bw.close();
		} catch (Exception e) {
			if(Debug.on)
				Debug.println(ModuleName, Debug.WARNING,
							  "Can't export locESSID to file " + locESSIDFile);
			e.printStackTrace();
		}
	}
		

	/*
	 * databaseDir MUST be valid
	 */
	protected void exportDB(File databaseDir, boolean append) {
		this.databaseDir = databaseDir;

		exportDB(append);
	}

	void exportDB(String databaseDirName, String dbname, boolean append) {
		this.databaseDirName = databaseDirName;
		this.databaseName = dbname;
		
		File parentDBDir = new File (databaseDirName);
		assert parentDBDir != null: "parentDBDir != null";
		assert parentDBDir.isDirectory(): "parentDBDir.isDirectory()";
		assert parentDBDir.canWrite(): "parentDBDir.canWrite()";

		File subDBDir = new File(parentDBDir, dbname);
		assert subDBDir != null: "subDBDir != null";
		assert subDBDir.isDirectory() || subDBDir.mkdir():
					"subDBDir.isDirectory() || subDBDir.mkdir()";
		assert subDBDir.canWrite(): "subDBDir.canWrite()";
					
		exportDB(subDBDir, append);
	}


	/*
	 * Never called this directly
	 * PRE: databaseDir MUST be valid
	 * 
	 */
	protected void importDB() {
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_IMPORT,	// event
				this	// processor
				);
		
		if(Debug.on)
			Debug.println(ModuleName, Debug.INFO, "Loading Database");
		HashMap<String,File> dbFiles = getLocationFiles();
		//	String mac;
		AccessPoint ap;

		boolean inSet;
		StringTokenizer st;

		long timestamp;
		Double rssi;
		String location;

		// import MAC DB
		for(String mac : dbFiles.keySet()) {
			if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO,
									   "Loading mac: " + mac);
			ap = new AccessPoint(mac);

			inSet = accessPoints.containsKey(mac);
			assert !inSet : "!inSet";
			accessPoints.put(mac, ap);

			try {
				BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(dbFiles.get(mac))));
				//st = new StreamTokenizer(new FileReader(dbFiles.get(mac)));
				/*st.wordChars(':',':');
				st.wordChars('_','_');*/
				int lineno = 0;
				long lastparsetime = System.currentTimeMillis();
				while(br.ready()) {
					st = new StringTokenizer(br.readLine());
					if(Debug.on) {
						Debug.println(ModuleName, Debug.DETAIL,
									  "Parsing line: " + lineno++);

						if(lineno%100==0) {
							Debug.println(ModuleName,Debug.DETAIL,
									"Parsing speed : " + (System.currentTimeMillis()-lastparsetime)/100.0);
							lastparsetime = System.currentTimeMillis();
						}
					}
					
					/*assert st.ttype == st.TT_NUMBER
						: st + " (1) is type NUMBER for mac: " + mac;*/
					timestamp = Long.parseLong(st.nextToken());

					//st.nextToken();
					//assert st.ttype == st.TT_NUMBER
					//	: st + " (2) is type NUMBER for mac: " + mac;
					rssi = Double.parseDouble(st.nextToken());

					//st.nextToken();
					//assert st.ttype == st.TT_WORD
					//	: st + " (3) is type WORD for mac: " + mac;
					location = st.nextToken();

					ap.addReading(timestamp, rssi, location);
					updateLocationScene(location, mac, ap);

					updateMeasurements(mac, timestamp, rssi, location);
				}
				if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
										   "ap has " +
										   accessPoints.size() + " aps");
			} catch(Exception e) {
				e.printStackTrace();
			}
			ap.refreshProfiles();
		}
		for(Measurement measurement : measurements.values()) {
			if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
									   "Adding Measurement: " +
									   measurement.toString());
			viewPoints.add(measurement);
		}
				
		// import the locESSIDs
		File locESSIDFile = new File (databaseDir, LocSSIDFileName);
		if (!locESSIDFile.isFile() || !locESSIDFile.canRead()){
			if(Debug.on) Debug.println(ModuleName, Debug.WARNING, "LocSSID file not existed or can't read "+locESSIDFile.getPath());
			return;
		} else importLocESSIDs (locESSIDFile, locSSIDs, locGWs);
	}
	
	/*
	 * Import locESSID from files to the HashTable locssid
	 */
	public static void importLocESSIDs (File locESSIDFile, 
			HashMap<String, String> locssid,
			HashMap<String, String> locgw) {
		try{
			BufferedReader br = new BufferedReader(new FileReader(locESSIDFile));
			while (true) {
				String line = br.readLine();
				String loc, essid;
				if (line == null) break;
				line = line.trim();
				if (line.startsWith("#")) continue;
				StringTokenizer stn = new StringTokenizer (line);
				if (stn.hasMoreTokens()) loc = stn.nextToken();
				else {
					if(Debug.on) Debug.println(ModuleName, Debug.WARNING, 
											   "Parsing error in " + locESSIDFile);
					continue;
				}
				if (stn.hasMoreTokens()) essid = stn.nextToken();
				else {
					if(Debug.on) Debug.println(ModuleName, Debug.WARNING, 
											   "Parsing error in " + locESSIDFile);
					continue;
				}
				locssid.put(loc, essid);
				if (stn.hasMoreTokens()) locgw.put (loc, stn.nextToken());
			}
			br.close();
		} catch (Exception e) {
			if(Debug.on)
				Debug.println(ModuleName, Debug.WARNING,
							  "Can't import locESSID from file " + locESSIDFile);
			e.printStackTrace();
		}
	}

	/*
	public void importDB(File databaseDir) {
		this.databaseDir = databaseDir;
		assert databaseDir != null : "databaseDir != null";

		try {
			databaseDirName = databaseDir.getCanonicalPath();
		} catch (Exception e) {
			e.printStackTrace();
		}
		importDB();
	}
	*/

	public void importDB(String databaseDirName, String dbName) {
		this.databaseDirName = databaseDirName;
		this.databaseName = dbName;
		
		File parentDBDir = new File (databaseDirName);
		assert parentDBDir != null: "parentDBDir != null";
		assert parentDBDir.isDirectory(): "parentDBDir.isDirectory()";
		assert parentDBDir.canRead(): "parentDBDir.canRead()";

		File subDBDir = new File(parentDBDir, dbName);
		assert subDBDir != null: "subDBDir != null";
		assert subDBDir.isDirectory() || subDBDir.mkdir() :
			"subDBDir.isDirectory()";
		assert subDBDir.canRead(): "subDBDir.canRead()";
		
		databaseDir = subDBDir;

		importDB();
	}

	HashMap<String,File> getLocationFiles() {
		HashMap<String,File> dbFiles = new HashMap<String,File>();
		checkDirectory();

		for(File f : databaseDir.listFiles()) {
			int index = f.getName().lastIndexOf(".db1");
			if(index >=0) {
				if(Debug.on)
					Debug.println(ModuleName, Debug.DETAIL, 
								  "Adding file: " + f.getName());
				dbFiles.put(f.getName().substring(0,index), f);
			}
		}
		if(Debug.on)
			Debug.println(ModuleName, Debug.EXTRAINFO,
						  "got " + dbFiles.size() + "db files");
		return dbFiles;
	}

	void checkDirectory() {
		assert databaseDir != null : "databaseDir != null";
		try {
			databaseDirName = databaseDir.getCanonicalPath();
		} catch(Exception e) {
			e.printStackTrace();
		}

		if(Debug.on && !databaseDir.isDirectory())
			Debug.println(ModuleName, Debug.WARNING,
						  "Warning: " + databaseDirName + 
						  " is not a directory.\n  Please set " +
						  SemanticLocationMapper.DefaultDBDirStringTag + 
						  " in Panoply.properties\n"+
						  "No locations loaded.");

		assert databaseDir.isDirectory() && databaseDir.canWrite():
			"databaseDir.isDirectory() && databaseDir.canWrite()";
	}

	public HashMap<String,BufferedWriter> getBufferedWriters(boolean append) {
		checkDirectory();
		HashMap<String,BufferedWriter> bufferedWriters;
		bufferedWriters = new HashMap<String,BufferedWriter>();
		String mac;
		File f;
		BufferedWriter bw = null;

		for(Object o : accessPoints.keySet()) {
			mac = (String) o;
			f = new File(databaseDir, mac + ".db1");

			try{
				bw = new BufferedWriter(new FileWriter(f,append));
			} catch (Exception e) {
				e.printStackTrace();
			}

			bufferedWriters.put(mac, bw);
		}

		return bufferedWriters;
	}

	public boolean containsMac(String mac) {
		return accessPoints.containsKey(mac);
	}

	public boolean containsMacLocation(String mac, String location) {
		AccessPoint ap = accessPoints.get(mac);
		if(ap == null)
			return false;
		else
			return ap.containsLocation(location);
	}

	public void updateLocationScene(String loc, String mac, AccessPoint ap) {
		assert loc != null: "loc != null";
		assert mac != null: "mac != null";
		assert ap != null: "ap != null";

		LocationScene ls = locationScenes.get(loc);
		if(ls == null) {
			ls = new LocationScene(loc);
			locationScenes.put(loc, ls);
		}
		ls.put(mac, ap);
	}

	public void updateMeasurements(String mac, long timestamp,
								   double rssi, String location) {
		Measurement measurement = measurements.get(timestamp);
		if(measurement == null) {
			measurement = new Measurement(timestamp, location);
			measurements.put(timestamp, measurement);
		}

		measurement.addReading(mac, rssi, location);
	}

	public Set<String> listLocations() {
		return locationScenes.keySet();
	}

	public LocationProfile getLocationProfile(String mac, String location) {
		return accessPoints.get(mac).getLocationProfile(location);
	}

	public double getMedian(String mac, String location) {
		return accessPoints.get(mac).getMedian(location);
	}
}
