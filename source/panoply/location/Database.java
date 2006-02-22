package panoply.location;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.StreamTokenizer;

import java.lang.Double;

import java.util.HashMap;
import java.util.Vector;

import panoply.utils.debug.*;

public class Database {
    File databaseDir;
    String databaseDirName;

    HashMap<String,AccessPoint> accessPoints;

    Database() {
	boolean assertionsEnabled = false;
	assert assertionsEnabled = true;
	if(Debug.on && !assertionsEnabled) {
	    Debug.println("Error: Database contains " +
			  "assertions, but assertions are not\nenabled.  " +
			  "you must enable them with java -ea");
	    System.exit(-1);
	}

	accessPoints = new HashMap<String,AccessPoint>();
    }

    void addReading(long timestamp, String mac, Double rssi, String location) {
	AccessPoint ap = accessPoints.get(mac);
	
	if(ap == null) {
	    ap = new AccessPoint(mac);
	    accessPoints.put(mac, ap);
	}
	
	ap.addReading(timestamp, rssi, location);
    }

    void exportDB() {
	HashMap<String,BufferedWriter> bufferedWriters = getBufferedWriters();
	String mac;
	BufferedWriter bw;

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
    }

    void exportDB(File databaseDir) {
	this.databaseDir = databaseDir;
	exportDB();
    }
    
    void exportDB(String databaseDirName) {
	this.databaseDirName = databaseDirName;
	exportDB(new File(databaseDirName));
    }


    void importDB() {
	HashMap<String,File> dbFiles = getLocationFiles();
	File f = null;
	String mac;
	AccessPoint ap;

	boolean inSet;
	StreamTokenizer st;

	long timestamp;
	Double rssi;
	String location;

	for(Object o : dbFiles.keySet()) {
	    mac = (String) o;
	    ap = new AccessPoint(mac);

	    inSet = accessPoints.containsKey(mac);
	    assert !inSet : "!inSet";
	    accessPoints.put(mac, ap);
	    
	    try {
		st = new StreamTokenizer(new FileReader(dbFiles.get(mac)));
		st.wordChars(':',':');

		while(st.nextToken() != st.TT_EOF) {
		    assert st.ttype == st.TT_NUMBER: "st.ttype == TT_NUMBER";
		    timestamp = (long) st.nval;
		    
		    st.nextToken();
		    assert st.ttype == st.TT_NUMBER: "st.ttype == TT_NUMBER";
		    rssi = new Double(st.nval);

		    st.nextToken();
		    assert st.ttype == st.TT_WORD: "st.ttype == TT_WORD";
		    location = st.sval;
		    
		    ap.addReading(timestamp, rssi, location);
		}
	    } catch(Exception e) {
		e.printStackTrace();
	    }
	}
    }

    void importDB(File databaseDir) {
	this.databaseDir = databaseDir;
	importDB();
    }
    
    void importDB(String databaseDirName) {
	this.databaseDirName = databaseDirName;
	importDB(new File(databaseDirName));
    }

    public HashMap<String,File> getLocationFiles() {
	HashMap<String,File> dbFiles = new HashMap<String,File>();
	checkDirectory();
	
	for(File f : databaseDir.listFiles()) {
	    int index = f.getName().lastIndexOf(".db");
	    if(index >=0) {
		dbFiles.put(f.getName().substring(0,index), f);
	    }
	}
	
	return dbFiles;
    }
    
    void checkDirectory() {
	try {
	    databaseDirName = databaseDir.getCanonicalPath();
	} catch(Exception e) {
	    e.printStackTrace();
	}

	if(Debug.on && !databaseDir.isDirectory())
	    Debug.println("Warning: " + databaseDirName + 
			  " is not a directory.\n  Please set " +
			  "LocationMapperTestAppDBdir in Panoply.properties\n"+
			  "No locations loaded.");

	assert databaseDir.isDirectory() && databaseDir.canWrite():
	    "databaseDir.isDirectory() && databaseDir.canWrite()";
    }

    public HashMap<String,BufferedWriter> getBufferedWriters() {
	checkDirectory();
	HashMap<String,BufferedWriter> bufferedWriters = new HashMap();
	String mac;
	File f;
	BufferedWriter bw = null;

	for(Object o : accessPoints.keySet()) {
	    mac = (String) o;
	    f = new File(databaseDir, mac + ".db");
	    
	    try{
		bw = new BufferedWriter(new FileWriter(f,true));
	    } catch (Exception e) {
		e.printStackTrace();
	    }
	
	    bufferedWriters.put(mac, bw);
	}
	
	return bufferedWriters;
    }
}
