/**
 * 
 * A raw copy of a Database from files, can be use as an attachment
 * for an event: Pushing DB from one sphere to another.
 * 
 */
package panoply.location;

import java.io.*;
import java.util.HashMap;
import java.util.Vector;

import panoply.utils.debug.Debug;
import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;

public class RawTextDatabase extends DefaultStatelessAnalyzerObject implements Serializable {
	private static final long serialVersionUID = -8506580100315410717L;
	final static String ModuleName = "RawTextDatabase";
	final static String DefaultDBName = "UnknownDB";
	
	Vector MACAddressList;	// filenames (in the database dir)
	Vector MACTraceList;	// content of each file (in the database dir)
	HashMap<String, String> locSSIDs;
	HashMap<String, String> locGWs;
	
	protected String databaseDirName;	// directory contains all the DB
	protected String databaseName;	// unique name for this database, to distinguishe between different DB
	
	// the following is used when this class is sent inside an event
	public boolean isDefaultDB;
	public boolean doReloadDB;
	
	/*
	 * For serializable
	 */
	private void writeObject(java.io.ObjectOutputStream out) 
		throws IOException {
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_SERIALIZE_OUT, // event
				this	// processor
				);
		
		out.writeObject(databaseDirName);
		out.writeObject(databaseName);
		out.writeBoolean(isDefaultDB);
		out.writeBoolean(doReloadDB);
		
		int numMAC = getNumberOfMAC(); 
		out.writeInt(numMAC);
		for (int i=0; i<getNumberOfMAC(); i++) {
			out.writeObject(MACAddressList.get(i));
		}
		for (int i=0; i<getNumberOfMAC(); i++) {
			out.writeObject(MACTraceList.get(i));
		}
		
		int numLoc = locSSIDs.size();
		out.writeInt(numLoc);
		for (String loc : locSSIDs.keySet()) {
			out.writeObject(loc);
			out.writeObject(locSSIDs.get(loc));
		}
		numLoc = locGWs.size();
		out.writeInt(numLoc);
		for (String loc : locGWs.keySet()) {
			out.writeObject(loc);
			out.writeObject(locGWs.get(loc));
		}
	}

	private void readObject(java.io.ObjectInputStream in) 
		throws IOException, ClassNotFoundException {
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_SERIALIZE_IN,	// event
				this	// processor
				);
		
		MACAddressList = new Vector();
		MACTraceList = new Vector();
		locSSIDs = new HashMap<String, String>();
		locGWs = new HashMap<String, String>();
		
		databaseDirName = (String) in.readObject();
		databaseName = (String) in.readObject();
		isDefaultDB = in.readBoolean();
		doReloadDB = in.readBoolean();
		
		int numMAC = in.readInt();

		for (int i=0; i<numMAC; i++) {
			MACAddressList.add(i,in.readObject());
		}
		for (int i=0; i<numMAC; i++) {
			MACTraceList.add(i,in.readObject());
		}
		
		int numLoc = in.readInt();
		for (int i=0; i<numLoc; i++) {
			String loc = (String) in.readObject();
			String essid = (String) in.readObject();
			locSSIDs.put(loc, essid);
		}
		
		numLoc = in.readInt();
		for (int i=0; i<numLoc; i++) {
			String loc = (String) in.readObject();
			String gw = (String) in.readObject();
			locGWs.put(loc, gw);
		}
	}
	
	public RawTextDatabase () {
		init("", DefaultDBName);
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
	}
	
	public RawTextDatabase (String dbdir, String dbname) {
		init(dbdir, dbname);
	}

	public void init (String dbdir, String dbname) {
		MACAddressList = new Vector ();
		MACTraceList = new Vector ();
		locSSIDs = new HashMap<String, String>();
		locGWs = new HashMap<String, String>();
		databaseDirName = dbdir;
		databaseName = dbname;
		
		isDefaultDB = false;
		doReloadDB = false;
	}
	
	public void setDatabaseName (String dbname) {
		databaseName = dbname;
	}
	
	public String getDatabaseName () {
		return databaseName;
	}
	
	public void addMAC (String macaddress, String mactrace) {
		MACAddressList.add(MACAddressList.size(), macaddress);
		MACTraceList.add(MACTraceList.size(),mactrace);
	}
	
	public void addMAC (File file) {
		if (file==null) {
			if (Debug.on) 
				Debug.println(ModuleName, Debug.DETAIL, 
						  "Null file");
			return;
		} 
		try {
			BufferedReader inputfile = new BufferedReader (new FileReader(file));
			StringBuffer mactrace = new StringBuffer ();
			for (;;) {
				String entry = inputfile.readLine();
				if (entry == null) break;
				mactrace.append(entry);
				mactrace.append("\r\n");
			}
			addMAC (file.getName(),mactrace.toString());
		} catch (IOException e) {
			if (Debug.on) 
				Debug.println(ModuleName, Debug.DETAIL, 
						  "Cannot open file to read "+file.getAbsolutePath());
		}
	}
	
	public int getNumberOfMAC () {
		return MACAddressList.size();
	}
	
	public String getMACAddressAt (int i) {
		if (i>=getNumberOfMAC()) return null;
		else return (String) MACAddressList.get(i);
	}
	
	public String getMACTraceAt (int i){
		if (i>=getNumberOfMAC()) return null;
		else return (String) MACTraceList.get(i);
	}
	
	public static long lastModified(String dbDir, String dbName) {		
		File parentDBDir = new File (dbDir);
		assert parentDBDir != null: "parentDBDir != null";
		assert parentDBDir.isDirectory(): "parentDBDir.isDirectory()";
		assert parentDBDir.canRead(): "parentDBDir.canRead()";

		File subDBDir = new File(parentDBDir, dbName);
		assert subDBDir != null: "subDBDir != null";
		assert subDBDir.isDirectory() :	"subDBDir.isDirectory()";
		assert subDBDir.canRead(): "subDBDir.canRead()";
		return subDBDir.lastModified();
	}

	/*
	 * Not thread safe
	 */
	public void importDB() {		
		File parentDBDir = new File (databaseDirName);
		assert parentDBDir != null: "parentDBDir != null";
		assert parentDBDir.isDirectory(): "parentDBDir.isDirectory()";
		assert parentDBDir.canRead(): "parentDBDir.canRead()";

		File subDBDir = new File(parentDBDir, databaseName);
		assert subDBDir != null: "subDBDir != null";
		assert subDBDir.isDirectory() :	"subDBDir.isDirectory()";
		assert subDBDir.canRead(): "subDBDir.canRead()";
		
		importDB(subDBDir);
	}
	
	/*
	 * Not thread safe
	 * PRE: dbDir MUST be correct
	 */
	public void importDB (File dbDir) {
		if (Debug.on) 
			Debug.println(ModuleName, Debug.DETAIL, 
					  dbDir.getAbsolutePath());
		if (dbDir==null) {
			if (Debug.on) 
				Debug.println(ModuleName, Debug.DETAIL, 
						  "Null dbDir");
			return;
		} else {
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
					PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_IMPORT, // event
					this	// processor
					);
			// import DB files
			for(File f : dbDir.listFiles()) {
				int index = f.getName().lastIndexOf(".db1");
				if(index >=0) {
					addMAC(f);
				}
			} // for			

			// import the locESSIDs
			File locESSIDFile = new File (dbDir, Database.LocSSIDFileName);
			if (!locESSIDFile.isFile() || !locESSIDFile.canRead()){
				if(Debug.on) Debug.println(ModuleName, Debug.WARNING, "LocSSID file not existed or can't read "+locESSIDFile.getPath());
				return;
			} else Database.importLocESSIDs (locESSIDFile, locSSIDs, locGWs);
		} // else	
	}

	/*
	 * Not thread safe
	 */
	public void exportDB(String dbDirName, String dbname) {
		databaseDirName = dbDirName;
		databaseName = dbname;
		
		File parentDBDir = new File (databaseDirName);
		assert parentDBDir != null: "parentDBDir != null";
		assert parentDBDir.isDirectory() || parentDBDir.mkdir(): 
					"parentDBDir.isDirectory() || parentDBDir.mkdir()";
		assert parentDBDir.canWrite(): "parentDBDir.canWrite()";

		File subDBDir = new File(parentDBDir, databaseName);
		assert subDBDir != null: "subDBDir != null";
		assert subDBDir.isDirectory() || subDBDir.mkdir():
					"subDBDir.isDirectory() || subDBDir.mkdir()";
		assert subDBDir.canWrite(): "subDBDir.canWrite()";
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_EXPORT,	// event 
				this	// processor
				);

		// export to DB files
		for (int i=0; i<getNumberOfMAC(); i++) {
			exportDB (subDBDir, i);
		}	// for
		
		// export locESSID
		File locESSIDFile = new File (subDBDir, Database.LocSSIDFileName);
		Database.exportLocESSIDs (locESSIDFile, false, locSSIDs, locGWs);
	}
	
	/*
	 * Not thread safe
	 * PRE: subDBDir MUST be valid (called from other exportDB method)
	 * 
	 */
	protected void exportDB (File subDBDir, int macindex) {
		if (macindex >= getNumberOfMAC()) return;
		String filename = this.getMACAddressAt(macindex);
		if (filename==null) return;
		String trace = this.getMACTraceAt(macindex);
		if (trace==null) return;
		File file = new File (subDBDir, filename);
		try {
			PrintWriter outputfile = new PrintWriter(new BufferedWriter (new FileWriter(file)));
			outputfile.print(trace);
			outputfile.flush();
			outputfile.close();
		} catch (IOException e) {
			if (Debug.on) 
				Debug.println(ModuleName, Debug.DETAIL, 
						  "Cannot create DB file "+file.getAbsolutePath());
		}
	}
}
