package panoply.location;

import java.io.File;
import java.io.FileReader;
import java.io.StreamTokenizer;

import java.lang.Exception;
import java.lang.Double;
import java.lang.Math;
import java.lang.String;

import java.net.URL;

import java.util.concurrent.PriorityBlockingQueue;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Set;
import java.util.Vector;

import org.placelab.core.BeaconMeasurement;
import org.placelab.core.BeaconReading;
import org.placelab.core.WiFiReading;

import panoply.event.*;
import panoply.sphere.*;
import panoply.utils.BeaconReadingBuffer;
import panoply.utils.debug.*;

public class SemanticLocationMapper extends EventReceiver implements Runnable {
    boolean assertionsEnabled;
    
    Database db;
    
    //    HashMap<String,HashMap<String,Vector<Double>>> macLocs;
    //    HashMap<String,Vector<String>> locMacs;
    //HashMap<String,SemanticSignalRange> sigRanges;
    //    HashMap<String,Double> candidates;
    HashMap<String,String> locSSIDs;
    
    final static String TheVoid = "TheVoid";
    double voidThreshold;
    final static String Anti = "Anti-";
    String incumbent;
    
    static Vector<File> locationFiles = new Vector<File>();
    static String defaultDatabaseDirName = "LocationDB";
    String databaseDirName;
    //    File databaseDir;
    
    static int defaultVersion = 1;
    int version; 
    
    SphereManager sm;
    Thread slmThread;
    PriorityBlockingQueue<Event> eventQueue;
    
    long windowSize;
    boolean mergeDuplicates;
    BeaconReadingBuffer brb;
	
    long timeout;
    
    public void init() {
	assertionsEnabled = false;
	assert assertionsEnabled = true;
	if(Debug.on && !assertionsEnabled)
	    Debug.println(Debug.WARNING, 
			  "Warning: SemanticLocationMapper contains " +
			  "assertions, but assertions are not\nenabled.  " +
			  "you can enable them with java -ea");
	
	//macLocs = new HashMap<String,HashMap<String,Vector<Double>>>();
	//locMacs = new HashMap<String,Vector<String>>();
	//sigRanges = new HashMap<String,SemanticSignalRange>();
	//candidates = new HashMap<String,Double>();
	locSSIDs = new HashMap<String,String>();
	
	incumbent = TheVoid;
	voidThreshold = 8;

	eventQueue = new PriorityBlockingQueue<Event>(100);
	
	windowSize = SpherePrefs.getIntProperty("SemanticLocationMapperWindow",
						8000);
	mergeDuplicates = 
	    SpherePrefs.getBooleanProperty("BeaconReadingBufferMergeDuplicates"
					   , false);
	brb = new BeaconReadingBuffer(windowSize, mergeDuplicates);
	
	timeout = SpherePrefs.getIntProperty("SemanticLocationMapperTimeout",
					     (int) windowSize);

	databaseDirName = SpherePrefs.getProperty("LocationMapperTestAppDBdir",
						  defaultDatabaseDirName);
	
	version = SpherePrefs.getIntProperty("SemanticLocationMapperVersion",
					     0);
	
	locSSIDs.put("TheVoid", "UCLAWLAN");
	locSSIDs.put("TheVoid", "");
	locSSIDs.put("BoelterGarden", "CSD");
	locSSIDs.put("InvertedFountain", "UCLAWLAN");
	locSSIDs.put("JanssSteps", "UCLAWLAN");
	locSSIDs.put("LASR", "UCLAWLAN");
	//locSSIDs.put("LASR", "CSD");
	//locSSIDs.put("LASR", "panoply");
	locSSIDs.put("Powell", "UCLAWLAN");
	locSSIDs.put("RoyceSteps", "UCLAWLAN");
	locSSIDs.put("JerrysOffice", "CSD");
	locSSIDs.put("BombShelter", "UCLAWLAN");
	locSSIDs.put("Kleinrock", "CSD");
	locSSIDs.put("KevinsApartment", "saltair");

	locSSIDs.put("KevinsBedroom", "saltair");
	locSSIDs.put("Boelter4750", "CSD");
    }
    
    public SemanticLocationMapper(SphereManager sm) {
	init();
	this.sm = sm;
	sm.queueEvent(new RegistryEvent(this));
	

	db = new Database();
	db.importDB(databaseDirName);

	    //loadLocationFiles(getLocationFiles());
	    //loadSignalRanges();
	
	start();
    }
    
    public int[] getEventInterest() {
	return new int[] {EventType.EXTERNAL}; 
    }
	
    public String[] getUserInterest() {
	return null;
    }
	
    public void queueEvent(Event event) {
	if(event.getSubTypeVal() == EventSubType.DISCOVERY) {
	    synchronized(eventQueue) {
		eventQueue.offer(event);
		eventQueue.notifyAll();
	    }
	}
    }
	
    public void start() {
	if(Debug.on)
	    Debug.println(Debug.INFO, "Starting SemanticLocationMapper");
	slmThread = new Thread(this, "SemanticLocationMapper Thread");
	slmThread.start();
    }
	
    public void stop() {
	if(Debug.on)
	    Debug.println(Debug.INFO, "Stopping SemanticLocationMapper");
	slmThread = null;
    }
	
    public void run() {
	Event event = null;
	String winner = null;
	String[] result = null;
	BeaconReading[] brs = null;
	BeaconMeasurement bm = null;
		
	while(slmThread == Thread.currentThread()) {
	    synchronized(eventQueue) {
		for(event = (Event) eventQueue.poll();
		    event == null && slmThread == Thread.currentThread();
		    event = (Event) eventQueue.poll()) {
		    try {
			eventQueue.wait(timeout);
		    } catch (InterruptedException e) {
			e.printStackTrace();
		    }
		    if(Debug.on)
			Debug.println("SemanticLocationMapper", Debug.DETAIL,
				      "event queue polling...");
		}
		if(Debug.on)
		    Debug.println("SemanticLocationMapper", Debug.DETAIL,
				  "Got Event");
	    }
	    assert event != null : "event != null";
			
	    bm = (BeaconMeasurement) event.getAttachment();
	    brs = bm.getReadings();
			
	    if(Debug.on && brs == null) {
		Debug.println("SemanticLocationMapper", Debug.WARNING,
			      "Event attachment is null! " + 
			      "Inserting anyway.");
	    }
	    brb.add(brs);
			
	    assert brb != null : "brb != null";
			
	    brs = brb.toArray();
	    if(brs == null) {
		if(Debug.on)
		    Debug.println("SemanticLocationMapper", Debug.WARNING,
				  "BeaconReadingBuffer is empty. " +
				  "Cannot estimate location. " +
				  "Continuing...");
		continue;
	    }
			
	    if(Debug.on) Debug.println("SemanticLocationMapper", Debug.INFO,
				       "BeaconReadingBuffer Size: " +
				       brs.length);
			
	    switch(version) {
	    case 0:
		Debug.println("SemanticLocationMapper", Debug.WARNING,
			      "No version specified in Panoply.properties\n" +
			      "Please set SemanticLocationMapperVersion\n" + 
			      "Using version 1");
	    case 1:
		//winner = estimateLocation01(brs);
		break;
	    case 2:
		winner = estimateLocation02(brs);
		break;
	    case 3:
		winner = estimateLocation03(brs);
	    case 4:
		winner = estimateLocation03(brs);
		break;
	    default:
		assert false : "version is valid";
	    }
	    assert winner != null : "winner != null";
	    
	    result = new String[2];
			
	    result[0] = winner;
	    result[1] = lookupSSID(winner);
			
	    if(winner.equals(incumbent))
		publishRefresh(result);
	    else
		publishUpdate(result);

	    incumbent = winner;
	}
	if(Debug.on)
	    Debug.println(Debug.INFO, "SemanticLocationMapper stopped");
    }
	
    /*    public void loadLocationFiles(Vector<File> locationFiles) {
	Long timestamp;
	String location = null;
	HashMap<String,Vector<Double>> locSigVectors;
	Double signalStrength = null;
	Double normalizedSignalStrength = null;

	Iterator<File> i;
	File f = null;
		
	String mac;
		
	StreamTokenizer st = null;
		
	for(i = locationFiles.iterator(); i.hasNext();) {
	    f = i.next();
	    mac = f.getName().toLowerCase();
			
	    if(!macLocs.containsKey(mac)) {
		locSigVectors = new HashMap<String,Vector<Double>>();
		macLocs.put(mac, locSigVectors);
	    } else {
		locSigVectors = macLocs.get(mac);
	    }
			
	    try {
		st = new StreamTokenizer(new FileReader(f));
		st.wordChars(':',':');

		while(st.nextToken() != StreamTokenizer.TT_EOF) {
		    if(version >= 4) {
			assert st.ttype == st.TT_NUMBER :
			"st.ttype == TT_NUMBER";
			timestamp = (long)st.nval;
			st.nextToken();
		    }

		    assert st.ttype == st.TT_WORD : "st.ttype == TT_WORD";
		    location = st.sval;
					
		    st.nextToken();
		    assert st.ttype == st.TT_NUMBER : "st.ttype == TT_NUMBER";
		    normalizedSignalStrength = new Double(st.nval);
		    
		    st.nextToken();
		    assert st.ttype == st.TT_NUMBER : "st.ttype == TT_NUMBER";
		    signalStrength = new Double(st.nval);

		    if(!locSigVectors.containsKey(location)) {
			locSigVectors.put(location, new Vector<Double>());
		    }
		    locSigVectors.get(location).add(signalStrength);
		}
				
	    } catch(Exception e) {
		e.printStackTrace();
	    }
	}
	}*/
	
    /*    public void loadSignalRanges() {
	String mac;
	HashMap locationSet;
	String location = null;
	double signalStrength;
		
	HashMap<String,Vector<Double>> locSigVectors;
	Vector<Double> sigVector;
	//SemanticSignalRange sigRange;
		
	for(Object macObj : macLocs.keySet()) {
	    mac = (String) macObj;
	    locSigVectors = macLocs.get(mac);
			
	    for(Object loc : locSigVectors.keySet()) {
		location = (String) loc;
				
		sigVector = locSigVectors.get(location);
				
		if(!sigRanges.containsKey(mac + location)) 
		    sigRanges.put(mac + location, 
				  new SemanticSignalRange(mac, location));
				
		for(double sig : sigVector)
		    sigRanges.get(mac + location).addReading(sig);
				
		if(!locMacs.containsKey(location))
		    locMacs.put(location, new Vector<String>());
		locMacs.get(location).add(mac);
	    }
	}
	}*/
    
    public String estimateLocation03(BeaconReading[] brs) {
	WiFiReading wfr;
	String mac;
	//	String location;
	int signalStrength;

	LocationProfile lp;
	double median;
	double standardDeviation;

	//	SemanticSignalRange sigRange;
	//	SemanticSignalRange antiSigRange;

	HashMap<String,Double> locVotes = new HashMap<String,Double>();
	locVotes.put(TheVoid, voidThreshold);
	double vote;

	Vector<String> winners;
	String winner;

	for(BeaconReading br : brs) {
	    wfr = (WiFiReading) br;

	    mac = wfr.getBssid();
	    signalStrength = wfr.getRssi();

	    if(db.containsMac(mac)) {
		for(String location : db.listLocations()) {
		    //    location = (String) loc;
		    if(location.startsWith(Anti)) continue;

		    vote = 0;

		    if(db.containsMacLocation(mac,location)) {
			//			if (Debug.on)
			//  Debug.println(mac+" contains key "+location);
			lp = db.getLocationProfile(mac, location);
			//sigRange = sigRanges.get(mac + location);
			//assert sigRange != null : "sigRange != null";
			
			//vote = sigRange.voteOn(signalStrength);
			vote = lp.voteOn(signalStrength);

			if(db.containsMacLocation(mac, Anti+location)) {
			    //  if(Debug.on)
			    //Debug.println(mac+" also contains key "+Anti+location);
			    lp = db.getLocationProfile(mac, Anti+location);
			    //antiSigRange = sigRanges.get(mac + Anti +location);
			    //			    assert antiSigRange != null:"antiSigRange != null";
			    vote -= lp.voteOn(signalStrength);
			    //vote -= 0.5 * antiSigRange.voteOn(signalStrength);
			}
		    } else if(db.containsMacLocation(mac, Anti+location)){
			//		if(Debug.on)
			//  Debug.println(mac+" only contains key "+Anti+location);
			//			antiSigRange = sigRanges.get(mac + Anti + location);
			//assert antiSigRange != null : "sigRange != null";
			lp = db.getLocationProfile(mac, Anti+location);
			
			vote -= lp.voteOn(signalStrength);
		    }
		    
		    if(locVotes.containsKey(location))
			vote += locVotes.get(location);
		    locVotes.put(location, vote);
		}
	    } else if(Debug.on)
		Debug.println("SemanticLocationMapper", Debug.EXTRAINFO,
			      "MAC: "+ mac+" not in database");
	}

	winners = tallyVotes(locVotes);
		
	assert incumbent != null : "incumbent != null";
	assert winners != null : "winners != null";
	assert winners.size() > 0 : "winners.size() > 0";

	if(winners.size() == 1) {
	    winner = winners.firstElement();
	} else if(winners.contains(incumbent)) {
	    if(Debug.on)
		Debug.print(Debug.INFO, "Resolved tie.  Incumbent wins.");
	    winner = incumbent;
	} else {
	    if(Debug.on)
		Debug.print(Debug.INFO, 
			    "Unresolved tie.  Picking arbitrarily.");
	    winner = winners.firstElement();
	}
	
	if(winner.equals(TheVoid)) {
	    voidThreshold = 10;
	} else {
	    voidThreshold = 5;
	}

	return winner;
    }

    public String estimateLocation02(BeaconReading[] brs) {
	WiFiReading wfr;
	String mac;
	//	String location;
	int signalStrength;
		
	//	SemanticSignalRange sigRange;
	LocationProfile lp;

	HashMap<String,Double> locVotes = new HashMap<String,Double>();
	locVotes.put(TheVoid, new Double(0.1));
	double vote;
		
	Vector<String> winners;
		
	for(BeaconReading br : brs) {
	    wfr = (WiFiReading) br;
			
	    mac = wfr.getBssid();
	    //	    signalStrength = wfr.getNormalizedSignalStrength();
	    signalStrength = wfr.getRssi();
			
	    if(db.containsMac(mac)) {
		for(String location : db.listLocations()) {
		    //location = (String) loc;
		    vote = -1;
					
		    if(db.containsMacLocation(mac, location)) {
			//sigRange = sigRanges.get(mac + location);
			//assert sigRange != null : "sigRange != null";
				
			lp = db.getLocationProfile(mac, location);
			//			vote = sigRange.voteOn(signalStrength);
			vote = lp.voteOn(signalStrength);
		    }
					
		    if(locVotes.containsKey(location))
			vote += locVotes.get(location);
		    locVotes.put(location, vote);
		}
	    } else if(Debug.on)
		Debug.println("SemanticLocationMapper", Debug.EXTRAINFO, 
			      "MAC: "+ mac +" not in database");
	}	
		
	winners = tallyVotes(locVotes);
		
	assert incumbent != null : "incumbent != null";
	assert winners != null : "winners != null";
	assert winners.size() > 0 : "winners.size() > 0";
		
	if(winners.size() == 1)
	    return winners.firstElement();
		
	if(winners.contains(incumbent)) {
	    if(Debug.on)
		Debug.print(Debug.INFO, "Resolved tie.  Incumbent wins.");
	    return incumbent;
	}
		
	if(Debug.on) Debug.print(Debug.INFO, 
				 "Unresolved tie.  Picking arbitrarily.");
		
	return winners.firstElement();
    }
	
    /*    public String estimateLocation01(BeaconReading[] brs) {
	WiFiReading wfr;
		
	String mac;
	String location;
	int signalStrength;
	Set locations;
		
	double magnitude;
	double proximity;
	double totalProx;
	int exactMatches;
	double maxProximity;
		
	double weightedVote;
		
	HashMap<String,Vector<Double>> locSigVectors;
	HashMap<String,Double> locVotes = new HashMap<String,Double>();
	locVotes.put(TheVoid, new Double(0));
		
	Vector<String> winners;
		
	for(BeaconReading br : brs) {
	    magnitude = 0;
	    proximity = 0;
	    totalProx = 0;
	    exactMatches = 0;
	    maxProximity = 0;
	    candidates.clear();
			
	    wfr = (WiFiReading) br;
			
	    mac = wfr.getBssid();
	    //signalStrength = wfr.getNormalizedSignalStrength();
	    signalStrength = wfr.getRssi();
			
	    //if(Debug.on)
	    //Debug.println("Checking reading for MAC: " + mac);
			
	    if(db.containsMac(mac)) {
		locSigVectors = macLocs.get(mac);
				
		for(Object loc : locSigVectors.keySet()) {
		    location = (String) loc;
		    maxProximity = 0;
					
		    for(double sig : locSigVectors.get(location)) {
			magnitude = Math.abs(signalStrength - sig);
						
			if(magnitude == 0) {
			    proximity = Double.POSITIVE_INFINITY;
			    exactMatches++;
			    break;
			}
						
			proximity = 1 / magnitude;
			if(maxProximity < proximity) {
			    maxProximity = proximity;
			}
		    }
		    candidates.put(location, proximity);
		}
		totalProx += maxProximity;
	    }// else if(Debug.on)
	    //Debug.println("MAC not found in training data.");
			
	    for(Object loc : candidates.keySet()) {
		location = (String) loc;
		weightedVote = 0;	
				
		if(locVotes.containsKey(location)) {
		    weightedVote = locVotes.get(location);
		}
				
		if(exactMatches == 0) {
		    weightedVote += candidates.get(location) / totalProx;
		} else {
		    if(candidates.get(location) == Double.POSITIVE_INFINITY) {
			weightedVote += 1 / exactMatches;
		    }
		}
		locVotes.put(location, weightedVote);
	    }
	    if(candidates.isEmpty()) {
		locVotes.put(TheVoid, locVotes.get(TheVoid) + 1);
	    }
	}
		
	winners = tallyVotes(locVotes);
		
	assert incumbent != null : "incumbent != null";
	assert winners != null : "winners != null";
	assert winners.size() > 0 : "winners.size() > 0";
		
	if(winners.size() == 1)
	    return winners.firstElement();
		
	if(winners.contains(incumbent)) {
	    if(Debug.on)
		Debug.print("Resolved tie.  Incumbent wins.");
	    return incumbent;
	}
		
	if(Debug.on)
	    Debug.print("Unresolved tie.  Picking arbitrarily.");
		
	return winners.firstElement();
	}*/
	
    public Vector<String> tallyVotes(HashMap<String,Double> locVotes) {
	double maxVotes = 0;
	String location;
	double votes;
	Vector<String> winners = new Vector<String>();
		
	for(Object loc : locVotes.keySet()) {
	    location = (String) loc;
	    votes = locVotes.get(location);
			
	    if(Debug.on)
		Debug.println("SemanticLocationMapper",Debug.DETAIL,"Tallying votes: " + votes + "\t" + location);
			
	    if(maxVotes < votes) {
		maxVotes = votes;
		winners.clear();
		winners.add(location);
	    } else if(maxVotes == votes){
		winners.add(location);
	    }
	}
		
	if(Debug.on) {
	    String result = "";
	    for(String winner : winners) {
		result += 
		    "SemanticLocationMapper: " + 
		    winner + " has " + locVotes.get(winner) + " votes\n";
	    }
	    Debug.print("SemanticLocationMapper",Debug.INFO,result);
	}
		
	return winners;
    }
	
    public String lookupSSID(String location) {
	return locSSIDs.get(location);
    }
	
    public void publishUpdate(String[] result) {
	sm.queueEvent(new LocationEvent(EventSubType.UPDATE, result));

	if(Debug.on) try {
	    java.applet.AudioClip clip =
		java.applet.Applet.newAudioClip(new URL("file:wildeep.wav"));
	    clip.play();
	} catch (Exception e) {
	    e.printStackTrace();
	}
    }
	
    public void publishRefresh(String[] result) {
	sm.queueEvent(new LocationEvent(EventSubType.REFRESH, result));
    }
	
    /*    public Vector<File> getLocationFiles() {
	databaseDirName = SpherePrefs.getProperty("LocationMapperTestAppDBdir",
						  defaultDatabaseDirName);
	databaseDir = new File(databaseDirName);
		
	if(databaseDir.isDirectory()) {
	    for(File f : databaseDir.listFiles()) {
		locationFiles.add(f.getAbsoluteFile());
	    }
	} else if(Debug.on) 
	    Debug.println("Warning: " + databaseDirName + 
			  " is not a directory.\n  Please set " +
			  "LocationMapperTestAppDBdir in Panoply.properties\n"+
			  "No locations loaded.");
		
	return locationFiles;
	}*/
	
    //    public void vote(String location, double vote) {
    //if(locVotes.containsKey(location)) {
    //	    locVotes.put(location, locVotes.get(location) + vote);
    //	} else {
    //    locVotes.put(location, vote);
    //	}
	
    //    }
}
