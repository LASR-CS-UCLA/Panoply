package panoply.location;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.StreamTokenizer;

import java.util.HashMap;
import java.util.Vector;

import panoply.location.Database;
import panoply.utils.debug.*;

public class TraceProcessor {
    boolean assertionsEnabled;

    File newTraceDir;
    File oldTraceDir;
    Database db;

    HashMap<String,HashMap<String,Vector<Double>>> macLocs;
    HashMap<String,Vector<String>> locMacs;
    HashMap<String,SemanticSignalRange> sigRanges;
    HashMap<String,Double> candidates;
    HashMap<String,String> locSSIDs;    

    TraceProcessor(String databaseDirName) {
	db = new Database();
	db.importDB(databaseDirName);

	newTraceDir = new File(databaseDirName, "NewTraces");
	oldTraceDir = new File(databaseDirName, "OldTraces");

	if(newTraceDir.isDirectory() && newTraceDir.canWrite() &&
	   oldTraceDir.isDirectory() && oldTraceDir.canWrite() ||
	   oldTraceDir.mkdir()) {
	    for(File f : newTraceDir.listFiles()) {
		int index = f.getName().lastIndexOf(".trace");
		if(index >=0) {
		    //traceFiles.put(f.getName().substring(0,index), f);
		    processTrace(f.getName().substring(0, index), f);
		}
		File movedFile = new File(oldTraceDir, f.getName());
		if(movedFile.exists()) {
			if(!append(movedFile, f) && Debug.on) {
				Debug.println("TraceProcessor", Debug.WARNING,
						  "Could not append trace file:" + f.getName());
			} else { //we successfully appended file, so delete it.
				f.delete();
			}
		} else if(!f.renameTo(movedFile) && Debug.on) {
		    Debug.println("TraceProcessor", Debug.WARNING,
				  "Could not move trace file:" + f.getName());
		}
	    }
	    exportDatabase();
	} else if(Debug.on){
	    Debug.println("TraceProcessor", Debug.WARNING, 
			  "Error: Trace Directory Problems.");
	}
    }
    
    void processTrace(String location, File f) {
	StreamTokenizer st = null;

	long timestamp;
	String mac;
	double normSigStrength;
	double rssi;
	String ssid;
	String tag;

	assert f != null: "f != null";
	
	try {
	    st = new StreamTokenizer(new FileReader(f));
	    //	    st.wordChars(':',':');
	    //st.ordinaryChar(' ');
	    //st.wordChars(' ',' ');
	    //st.ordinaryChars('0');
	    //st.wordChars('0','0');
	    //st.ordinaryChars('<','>');
	    //st.wordChars('<','>');
	    
	    st.ordinaryChars(' ','~');
	    st.wordChars(' ','~');

	    while(st.nextToken() != StreamTokenizer.TT_EOF) {
		if(Debug.on) 
		    Debug.println("TraceProcessor", Debug.DETAIL,
				  "Processing: " + location +
				  " line: " + st.lineno());
		if(Debug.on)
		    Debug.println("TraceProcessor", Debug.DETAIL,
				  "sval: " + st.sval);
		assert st.ttype == st.TT_WORD: "st.ttype == st.TT_WORD";
		timestamp = Long.parseLong(st.sval);

		st.nextToken();
		if(Debug.on)
		    Debug.println("TraceProcessor", Debug.DETAIL,
				  "sval: " + st.sval);
		assert st.ttype == st.TT_WORD: "st.ttype == st.TT_WORD";
		mac = st.sval;

		st.nextToken();
		if(Debug.on)
		    Debug.println("TraceProcessor", Debug.DETAIL,
				  "sval: " + st.sval);
		assert st.ttype == st.TT_WORD: "st.ttype == st.TT_WORD";
		normSigStrength = Double.parseDouble(st.sval);

		st.nextToken();
		if(Debug.on)
		    Debug.println("TraceProcessor", Debug.DETAIL,
				  "sval: " + st.sval);
		assert st.ttype == st.TT_WORD: "st.ttype == st.TT_WORD";
		rssi = Double.parseDouble(st.sval);

		st.nextToken();
		if(Debug.on)
		    Debug.println("TraceProcessor", Debug.DETAIL,
				  "sval: " + st.sval);
		// the ssid
		
		st.nextToken();
		if(Debug.on)
		    Debug.println("TraceProcessor", Debug.DETAIL,
				  "sval: " + st.sval);
		// the tag

		db.addReading(timestamp, mac, rssi, location);
	    }
	    
	    //	    f.close();
	} catch(Exception e) {
	    e.printStackTrace();
	}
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

    public void exportDatabase() {
	db.exportDB(false);
    }

    public void exportDatabase(boolean append) {
	db.exportDB(append);
    }

    public void exportDatabase(String databaseDirName, boolean append) {
	db.exportDB(databaseDirName, append);
    }

    public void exportDatabase(File databaseDir, boolean append) {
	db.exportDB(databaseDir, append);
    }
}
