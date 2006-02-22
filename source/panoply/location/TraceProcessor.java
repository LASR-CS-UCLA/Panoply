package panoply.location;

import java.io.File;
import java.io.FileReader;
import java.io.StreamTokenizer;

import java.util.HashMap;
import java.util.Vector;

import panoply.utils.debug.*;

public class TraceProcessor {
    boolean assertionsEnabled;

    File locationTraceDirectory;
    HashMap<String,File> locationTraceFiles;
    
    HashMap<String,HashMap<String,Vector<Double>>> macLocs;
    HashMap<String,Vector<String>> locMacs;
    HashMap<String,SemanticSignalRange> sigRanges;
    HashMap<String,Double> candidates;
    HashMap<String,String> locSSIDs;    

    TraceProcessor(File locationTraceDirectory) {
	if(locationTraceDirectory.isDirectory()) {
	    for(File f : locationTraceDirectory.listFiles()) {
		int index = f.getName().lastIndexOf(".trace");
		if(index >=0) {
		    locationTraceFiles.put(f.getName().substring(0,index), f);
		}
	    }
	} else if(Debug.on){
	    Debug.println("TraceProcessor: Warning: \"" +
			  locationTraceDirectory +
			  "\" is not a directory.");
	}
    }
    
    void importDatabase() {
	
    }

    void processLocation(String locationName) {
	StreamTokenizer st = null;
	File f = locationTraceFiles.get(locationName);

	long timestamp;
	String mac;
	double normSigStrength;
	double rssi;
	String ssid;
	String tag;

	assert f != null: "f != null";
	
	try {
	    st = new StreamTokenizer(new FileReader(f));
	    st.wordChars(':',':');
	    st.ordinaryChar(' ');

	    while(st.nextToken() != StreamTokenizer.TT_EOF) {
		assert st.ttype == st.TT_NUMBER: "st.ttype == st.TT_NUMBER";
		timestamp = (long)st.nval;

		st.nextToken();
		assert st.ttype == st.TT_WORD: "st.ttype == st.TT_WORD";
		mac = st.sval;

		st.nextToken();
		assert st.ttype == st.TT_NUMBER: "st.ttype == st.TT_NUMBER";
		normSigStrength = (double)st.nval;

		st.nextToken();
		assert st.ttype == st.TT_NUMBER: "st.ttype == st.TT_NUMBER";
		rssi = (double)st.nval;

		st.nextToken();
		// the ssid
		
		st.nextToken();
		// the tag
	    }
	} catch(Exception e) {
	    e.printStackTrace();
	}
	
    }

    void exportDatabase() {
	
    }
}
