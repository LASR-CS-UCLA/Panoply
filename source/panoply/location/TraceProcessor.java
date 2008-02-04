package panoply.location;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.StreamTokenizer;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.Vector;

import panoply.location.Database;
import panoply.utils.Distribution;
import panoply.utils.debug.*;
import panoply.utils.NumericDistribution;
import panoply.utils.SortedVector;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;

public class TraceProcessor extends DefaultStatelessAnalyzerObject{
	final static String ModuleName = "TraceProcessor";

	boolean assertionsEnabled;

	File newTraceDir;
	File oldTraceDir;
	HashMap<String,File> newTraceFiles;
	HashMap<String,File> oldTraceFiles;
	Database db;

	HashMap<String,HashMap<String,Vector<Double>>> macLocs;
	HashMap<String,Vector<String>> locMacs;
	HashMap<String,SemanticSignalRange> sigRanges;
	HashMap<String,Double> candidates;
	HashMap<String,String> locSSIDs;    

	StreamTokenizer st;

	long timestamp;
	String mac;
	double normSigStrength;
	double rssi;
	String ssid;
	String tag;

	public TraceProcessor(String databaseDirName, String databaseName) {
		PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyObjectCreated(this);
		
		db = new Database();
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				db,			// createdObject
				this, 		// creatorObject
				anaEvent	// conditionEvent
				);
		
		if (databaseName!=null) {
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
					PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_IMPORT,	// eventtype
					this,													// sender
					db, 													// receiver
					null													// unknown causer
					);			
			db.importDB(databaseDirName, databaseName);
		}

		newTraceDir = new File(databaseDirName, "NewTraces");
		oldTraceDir = new File(databaseDirName, "OldTraces");
		newTraceFiles = new HashMap<String,File>();
		oldTraceFiles = new HashMap<String,File>();

		if(newTraceDir == null || !newTraceDir.isDirectory()) {
			if(Debug.on) Debug.println(ModuleName, Debug.WARNING,
									   "Error: " + databaseDirName +
									   "/NewTraces does not exist " + 
									   "or is not a directory. " +
									   "Setting newTraceDir to null");
			newTraceDir = null;
			return;
		}
		if(!newTraceDir.canWrite()) {
			if(Debug.on) Debug.println(ModuleName, Debug.WARNING,
									   "Error: " +
									   newTraceDir.getAbsolutePath() + 
									   " is not writable by you. " + 
									   "Setting newTraceDir to null");
			newTraceDir = null;
			return;
		}
		if(oldTraceDir == null || !oldTraceDir.isDirectory()) {
			if(Debug.on) Debug.println(ModuleName, Debug.WARNING,
									   "Error: " + databaseDirName +
									   "/OldTraces does not exist " +
									   "or is not a directory. " +
									   "Attepmting to create...");
			if(!oldTraceDir.mkdir() && Debug.on) {
				Debug.println(ModuleName, Debug.WARNING,
							  "Failed to create " + databaseDirName +
							  "/OldTraces.  Setting oldTraceDir to null");
				oldTraceDir = null;
				return;
			}
			if(Debug.on)
				Debug.println(ModuleName, Debug.WARNING,
							  "Created " + oldTraceDir.getAbsolutePath());
		}
		for(File f : newTraceDir.listFiles()) {
			String name = f.getName();
			if(name.endsWith(".trace"))
				newTraceFiles.put(name.substring(0, name.length() - 
												 ".trace".length()), f);
		}
		for(File f: oldTraceDir.listFiles()) {
			String name = f.getName();
			if(name.endsWith(".trace"))
				oldTraceFiles.put(name.substring(0, name.length() -
												 ".trace".length()), f);
		}
	}

	public void processTraces(String dbdirname, String dbname) {
		if ((dbdirname==null) || (dbname==null)) {
			if(Debug.on)
				Debug.println(ModuleName, Debug.WARNING,
							  "No DB (map) name specified");
			return;
		}
		for(Map.Entry<String,File> entry : newTraceFiles.entrySet()) {
			File f = entry.getValue();
			String location = entry.getKey();

			processTrace(location, f);

			File movedFile = new File(oldTraceDir, f.getName());
			//assert movedFile.isFile() : movedFile.isFile();

			if(movedFile.exists()) {
				if(append(movedFile, f))
					f.delete(); //we successfully appended, so delete it.
				else if(Debug.on)
					Debug.println(ModuleName, Debug.WARNING,
								  "Could not append trace file:" +
								  f.getName());
			} else if(!f.renameTo(movedFile) && Debug.on)
				Debug.println(ModuleName, Debug.WARNING,
							  "Could not move trace file:" + f.getName());
		}
		exportDatabase(dbdirname, dbname, false);
	}

	void processTrace(String location, File f) {
		assert f != null: "f != null";
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_PROCESS_TRACE,	// eventtype
				this														// processor
				);	

		try {
			st = new StreamTokenizer(new FileReader(f));
			st.ordinaryChars(' ','~');
			st.wordChars(' ','~');

			//	    st.wordChars(':',':');
			//st.ordinaryChar(' ');
			//st.wordChars(' ',' ');
			//st.ordinaryChars('0');
			//st.wordChars('0','0');
			//st.ordinaryChars('<','>');
			//st.wordChars('<','>');

			while(st.nextToken() != StreamTokenizer.TT_EOF) {
				if(Debug.on) 
					Debug.println("TraceProcessor", Debug.DETAIL,
								  "Processing: " + location +
								  " line: " + st.lineno());
				parseLine();
				db.addReading(timestamp, mac, rssi, location);
			}

		} catch(Exception e) {
			e.printStackTrace();
		}
	}

	public void parseLine() throws IOException {
		if(Debug.on) Debug.println("TraceProcessor", Debug.DETAIL, st + "");
		assert st.ttype == st.TT_WORD: st + " is type WORD";
		timestamp = Long.parseLong(st.sval);

		st.nextToken();
		if(Debug.on) Debug.println("TraceProcessor", Debug.DETAIL, st + "");
		assert st.ttype == st.TT_WORD: st + " is type WORD";
		mac = st.sval;

		st.nextToken();
		if(Debug.on) Debug.println("TraceProcessor", Debug.DETAIL, st + "");
		assert st.ttype == st.TT_WORD: st + " is type WORD";
		normSigStrength = Double.parseDouble(st.sval);

		st.nextToken();
		if(Debug.on) Debug.println("TraceProcessor", Debug.DETAIL, st + "");
		assert st.ttype == st.TT_WORD: st + " is type WORD";
		rssi = Double.parseDouble(st.sval);

		st.nextToken();
		if(Debug.on) Debug.println("TraceProcessor", Debug.DETAIL, st + "");
		ssid = st.sval;

		
		
		st.nextToken();
		if(Debug.on) Debug.println("TraceProcessor", Debug.DETAIL, st + "");
		tag = st.sval;
		
		//SKIP LAST BEACON TIME if trace file doesn't include it
		//Assumes timestamp is longer than 5 digits, and last beacon is 5 digits
		//or less
		
		st.nextToken();
		if(st.sval.length()>5) st.pushBack();

		
	}

	public void checkTraces() {
		for(Map.Entry<String,File> entry : oldTraceFiles.entrySet()) {
			File f = entry.getValue();
			String location = entry.getKey();

			if(Debug.on)
				Debug.println(ModuleName, Debug.INFO,
							  "Checking trace file for: " + location);

			checkTrace(location, f);
		}
	}

	public void checkTrace(String location, File f) {
		assert f != null: "f != null";

		NumericDistribution<Double> distribution;
		distribution = new NumericDistribution<Double>();

		try {
			st = new StreamTokenizer(new FileReader(f));
			st.ordinaryChars(' ','~');
			st.wordChars(' ','~');

			while(st.nextToken() != StreamTokenizer.TT_EOF) {
				if(Debug.on) 
					Debug.println("TraceProcessor", Debug.DETAIL,
								  "Processing: " + location +
								  " line: " + st.lineno());
				parseLine();
				distribution.insert(Math.ceil(db.checkReading(timestamp,
															  mac,
															  rssi,
															  location)));
			}

		} catch(Exception e) {
			e.printStackTrace();
		}
		System.out.println(distribution.toString());

		int truePositives = 0;

		for(double d = 0; d <= 3; ++d)
			if(distribution.containsKey(d))
				truePositives += distribution.get(d);

		int falseNegatives = distribution.size() - truePositives;
		double percentFalseNegatives = 100.0 * falseNegatives /
			(double) distribution.size();

		System.out.println("\tDistribution size: " + distribution.size());
		System.out.println("\tFalse negatives: " + falseNegatives);
		System.out.println("\tPercent false negatives: "+ percentFalseNegatives);

		/* statistical information about the distributions that make up
		   the database entries for each ap */

		db.printStats(location);
	}

	public void playTrace(String location) {
		File f = oldTraceFiles.get(location);
		if(f == null || !f.exists() || !f.isFile()) {
			System.out.println("Can't open location: " + location);
			return;
		}

		Distribution<String> distribution;
		distribution = new Distribution<String>();

		ViewPoint viewPoint;
		SortedVector<String> macSet = new SortedVector<String>();
		TreeMap<String,Double> readingSet = new TreeMap<String,Double>();
		TreeMap<String,Double> votes;
		Vector<String> winners;

		long lastTimestamp = 0;

		try {
			st = new StreamTokenizer(new FileReader(f));
			st.ordinaryChars(' ','~');
			st.wordChars(' ','~');
			st.nextToken();

			while(st.ttype != StreamTokenizer.TT_EOF) {
				if(Debug.on) 
					Debug.println("TraceProcessor", Debug.DETAIL,
								  "Playing: " + location +
								  " line: " + st.lineno());

				macSet.clear();
				readingSet.clear();

				do{
					parseLine();
					macSet.insert(mac);
					readingSet.put(mac, rssi);
					lastTimestamp = timestamp;
				} while(st.nextToken() != StreamTokenizer.TT_EOF &&
						lastTimestamp == Long.parseLong(st.sval));


				viewPoint = db.getClosestMatchingViewPoint(macSet);
				if(viewPoint == null) {
					if(Debug.on)
						Debug.println(ModuleName, Debug.WARNING,
									  "Couldn't find acceptable match.");
					distribution.insert("TheVoid");
				} else {
					votes = viewPoint.checkReadingSet(readingSet);
					winners = SemanticLocationMapper.tallyVotes(votes);

					for(String winner : winners) {
						distribution.insert(winner);
					}
				}
			}

		} catch(Exception e) {
			e.printStackTrace();
		}
		System.out.println(distribution.toString());
	}

	/**
	 * append
	 * 
	 * Appends src file to dest file.
	 * @param dest File to which we are appending.
	 * @param src File which gets appended to dest.
	 * @return true if the append succeeds, false otherwise.
	 */
	public boolean append(File dest, File src) {
		if(!src.canRead() || !dest.canWrite()) return false;
		FileReader fr = null;
		FileWriter fw = null;
		try {
			fr = new FileReader(src);
			fw = new FileWriter(dest,true);
			while(fr.ready()) 
				fw.write(fr.read());
		} catch (FileNotFoundException fnfe) { return false; }
		catch (IOException ie) { return false; }
		finally {
			try {
				if(fr!=null) fr.close();
				if(fw!=null) fw.close();
			} catch (IOException ie) { }
		}
		return true;
	}
	
	public void exportDatabase(String databaseDirName, String dbname, boolean append) {
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
				PanoplyAnalyzerEventTypes.PANOPLY_LOCATION_MAP_EXPORT,	// eventtype
				this,													// sender
				db, 													// receiver
				null													// unknown causer
				);
		db.exportDB(databaseDirName, dbname, append);
	}
	
	public long getTimestamp() { return timestamp; }
	public String getMac() { return mac; }
	public double getNormSigStrength() { return normSigStrength; }
	public double getRssi() { return rssi; }
	public String getSsid() { return ssid; }
	public String getTag() { return tag; }
}
