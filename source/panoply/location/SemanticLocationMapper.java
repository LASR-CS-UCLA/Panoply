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
import java.util.AbstractMap;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.Set;
import java.util.TreeMap;
import java.util.Vector;

import org.placelab.core.BeaconMeasurement;
import org.placelab.core.BeaconReading;
import org.placelab.core.WiFiReading;

import panoply.event.*;
import panoply.sphere.*;
import panoply.utils.BeaconReadingBuffer;
import panoply.utils.debug.*;
import panoply.utils.SortedVector;

public class SemanticLocationMapper extends EventReceiver implements Runnable {
    final static String ModuleName = "SemanticLocationMapper";
    boolean assertionsEnabled;
    
    Database db;
    
    //    HashMap<String,HashMap<String,Vector<Double>>> macLocs;
    //    HashMap<String,Vector<String>> locMacs;
    //HashMap<String,SemanticSignalRange> sigRanges;
    //    HashMap<String,Double> candidates;
    HashMap<String,String> locSSIDs;
    
    final static String TheVoid = "TheVoid";
    double voidThreshold;
    double voidEntryThreshold;
    double voidExitThreshold;

    final static String Anti = "Anti-";
    String incumbent;
    
    static Vector<File> locationFiles = new Vector<File>();
    static String defaultDatabaseDirName = "LocationDB";
    String databaseDirName;
    //    File databaseDir;
    static String[] winnerSet = new String[SpherePrefs.getIntProperty("SemanticLocationMapperWinnerSetSize",5)]; 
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
	    Debug.println(ModuleName, Debug.WARNING, 
			  "Warning: SemanticLocationMapper contains " +
			  "assertions, but assertions are not\nenabled.  " +
			  "you can enable them with java -ea");
	
	//macLocs = new HashMap<String,HashMap<String,Vector<Double>>>();
	//locMacs = new HashMap<String,Vector<String>>();
	//sigRanges = new HashMap<String,SemanticSignalRange>();
	//candidates = new HashMap<String,Double>();
	locSSIDs = new HashMap<String,String>();
	
	incumbent = TheVoid;
	voidThreshold = voidExitThreshold;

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

	voidEntryThreshold = SpherePrefs.getDoubleProperty("VoidEntryThreshold"
							   , 0.05);
	voidExitThreshold = SpherePrefs.getDoubleProperty("VoidExitThreshold",
							  0.36);
 
	
	locSSIDs.put("TheVoid", "UCLAWLAN");
	//locSSIDs.put("TheVoid", "");
	locSSIDs.put("BoelterGarden", "UCLAWLAN");
	locSSIDs.put("InvertedFountain", "UCLAWLAN");
	locSSIDs.put("JanssSteps", "UCLAWLAN");
	//locSSIDs.put("LASR", "UCLAWLAN");
	//locSSIDs.put("LASR-B", "UCLAWLAN");
	//locSSIDs.put("LASR", "CSD");
	locSSIDs.put("LASR", "panoply");
	locSSIDs.put("LASR-B", "panoply");
	locSSIDs.put("Powell", "UCLAWLAN");
	locSSIDs.put("Janss", "UCLAWLAN");
	locSSIDs.put("Royce", "UCLAWLAN");
	locSSIDs.put("RoyceSteps", "UCLAWLAN");
	locSSIDs.put("JerrysOffice", "CSD");
	locSSIDs.put("BombShelter", "UCLAWLAN");
	locSSIDs.put("Kleinrock", "UCLAWLAN");
	locSSIDs.put("KevinsApartment", "saltair");
	locSSIDs.put("KevinsLivingRoom", "saltair");
	locSSIDs.put("KevinsDiningRoom", "saltair");

	locSSIDs.put("KevinsBedroom", "saltair");
	//locSSIDs.put("Boelter4750", "CSD");
	locSSIDs.put("Cacao","cacao");
    }
    
    public SemanticLocationMapper(SphereManager sm) {
	if(Debug.on) Debug.println(ModuleName, Debug.DETAIL, "in Constructor");
	init();
	this.sm = sm;
	sm.queueEvent(new RegistryEvent(this));
	
	if(Debug.on)
	    Debug.println(ModuleName, Debug.DETAIL, "declaring database");
	db = new Database();
	db.importDB(databaseDirName);
	
	//loadLocationFiles(getLocationFiles());
	//loadSignalRanges();
	
	for(int c = 0; c<winnerSet.length; c++)
		winnerSet[c] = "TheVoid";
	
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
	    Debug.println(ModuleName, Debug.INFO, "Starting...");
	slmThread = new Thread(this, "SemanticLocationMapper Thread");
	slmThread.start();
    }
	
    public void stop() {
	if(Debug.on)
	    Debug.println(ModuleName, Debug.INFO, "Stopping...");
	slmThread = null;
    }

    public void reloadDB() {
	db = new Database();
	db.importDB(databaseDirName);
    }

    public void reloadDB(String databaseDirName) {
	this.databaseDirName = databaseDirName;
	reloadDB();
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
			Debug.println(ModuleName, Debug.DETAIL,
				      "event queue polling...");
		}
		if(Debug.on)
		    Debug.println(ModuleName, Debug.DETAIL,
				  "Got Event");
	    }
	    assert event != null : "event != null";
			
	    bm = (BeaconMeasurement) event.getAttachment();
	    if(Debug.on && bm == null)
		Debug.println(ModuleName, Debug.WARNING,
			      "BeaconMeasurement is null. " +
			      "THIS SHOULDN'T EVER HAPPEN.");
	    brs = bm.getReadings();
			
	    if(Debug.on && brs == null) {
		Debug.println(ModuleName, Debug.INFO,
			      "Event attachment is null! " + 
			      "Inserting anyway.");
	    }
	    brb.add(brs);
			
	    assert brb != null : "brb != null";
			
	    if(brb.toArray() == null) {
		if(Debug.on)
		    Debug.println(ModuleName, Debug.WARNING,
				  "BeaconReadingBuffer is empty. " +
				  "Cannot estimate location. " +
				  "Continuing...");
		continue;
	    }
			

	    switch(version) {
	    case 0:
		if(Debug.on) {
		    Debug.println(ModuleName, Debug.WARNING,
				  "No version specified in " + 
				  "Panoply.properties");
		    Debug.println(ModuleName, Debug.WARNING,
				  "Please set SemanticLocationMapperVersion");
		    Debug.println(ModuleName, Debug.WARNING,
				  "Using version 4");
		}
	    case 4:
		if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
					   "BeaconReadingBuffer Size: " +
					   brb.toArray().length);
		winner = estimateLocation04(brb.toArray());
		break;
	    case 5:
		if(brs == null) {
		    if(Debug.on) Debug.println(ModuleName, Debug.WARNING,
					       "brs == null. " +
					       "Cannot estimate location. " +
					       "Continuing...");
		    continue;
		}
		winner = estimateLocation05(brs);
		break;
	    default:
		assert false : "version is valid";
	    }

	    //	    winner = estimateLocation(brs);
	    assert winner != null : "winner != null";
	    
	    result = new String[2];
		
		rotateInWinner(winner);
		winner = getWinner(incumbent);
		
	    result[0] = winner;
	    result[1] = lookupSSID(winner);
		
		
	    if(winner.equals(incumbent))
		publishRefresh(result);
	    else
		publishUpdate(result);

	    incumbent = winner;
	}
	if(Debug.on)
	    Debug.println(ModuleName, Debug.INFO, ModuleName + " stopped");
    }
	
    public String estimateLocation04(BeaconReading[] brs) {
	WiFiReading wfr;
	String mac;
	int signalStrength;

	LocationProfile lp;
	double median;
	double standardDeviation;

	HashMap<String,Double> locVotes = new HashMap<String,Double>();
	locVotes.put(TheVoid, voidThreshold);
	double vote;
	HashMap<String,Double> numVotes = new HashMap<String,Double>();
	numVotes.put(TheVoid, 1d);

	Vector<String> winners;
	String winner;

	for(BeaconReading br : brs) {
	    wfr = (WiFiReading) br;

	    mac = wfr.getBssid();
	    signalStrength = wfr.getRssi();

	    if(db.containsMac(mac)) {
		if(Debug.on)
		    Debug.println(ModuleName, Debug.DETAIL,
				  "Searching " + db.listLocations().size() +
				  " locations for MAC: " + mac);
		for(String location : db.listLocations()) {
		    if(location.startsWith(Anti)) continue;

		    vote = 0;
		    if(!numVotes.containsKey(location))
			numVotes.put(location, 0d);

		    if(db.containsMacLocation(mac,location)) {
			if (Debug.on)
			    Debug.println(ModuleName, Debug.DETAIL, 
					  mac + " contains key " + location);
			lp = db.getLocationProfile(mac, location);
			assert lp != null: "lp != null";
			vote = lp.voteOn(signalStrength);

			numVotes.put(location,
				     numVotes.get(location) + 1);

			if(db.containsMacLocation(mac, Anti+location)) {
			    if(Debug.on)
				Debug.println(ModuleName, Debug.DETAIL,
					      mac + " also contains key " +
					      Anti+location);
			    lp = db.getLocationProfile(mac, Anti+location);
			    assert lp != null: "lp != null";
			    vote -= lp.voteOn(signalStrength);
			    //vote -= 0.5 * antiSigRange.voteOn(signalStrength);
			}
		    } else if(db.containsMacLocation(mac, Anti+location)){
			if(Debug.on)
			    Debug.println(ModuleName, Debug.DETAIL, 
					  mac + " only contains key " +
					  Anti+location);
			lp = db.getLocationProfile(mac, Anti+location);
			assert lp != null: "lp != null";
			vote -= lp.voteOn(signalStrength);
		    }
		    
		    if(locVotes.containsKey(location))
			vote += locVotes.get(location);
		    locVotes.put(location, vote);
		}
	    } else if(Debug.on)
		Debug.println(ModuleName, Debug.EXTRAINFO,
			      "MAC: "+ mac+" not in database");
	}

	winners = tallyVotes(locVotes, numVotes);
		
	assert incumbent != null : "incumbent != null";
	assert winners != null : "winners != null";
	assert winners.size() > 0 : "winners.size() > 0";

	if(winners.size() == 1) {
	    winner = winners.firstElement();
	} else if(winners.contains(incumbent)) {
	    if(Debug.on)
		Debug.print(ModuleName, Debug.INFO,
			    "Resolved tie.  Incumbent wins.");
	    winner = incumbent;
	} else {
	    if(Debug.on)
		Debug.print(ModuleName, Debug.INFO, 
			    "Unresolved tie.  Picking arbitrarily.");
	    winner = winners.firstElement();
	}
	
	if(winner.equals(TheVoid))
	    voidThreshold = voidExitThreshold;	
	else
	    voidThreshold = voidEntryThreshold;
	
	return winner;
    }

    public String estimateLocation05(BeaconReading[] brs) {
	WiFiReading wfr;
	String mac;
	double rssi;

	//LocationProfile lp;
	//double median;
	//double standardDeviation;

	//HashMap<String,Double> locVotes = new HashMap<String,Double>();
	//locVotes.put(TheVoid, voidThreshold);
	//double vote;
	//HashMap<String,Double> numVotes = new HashMap<String,Double>();
	//numVotes.put(TheVoid, 1d);

	ViewPoint viewPoint;
	TreeMap<String,Double> readingSet = new TreeMap<String,Double>();
	SortedVector<String> macSet = new SortedVector<String>();

	Vector<String> winners;
	String winner;

	for(BeaconReading br : brs) {
	    wfr = (WiFiReading) br;

	    mac = wfr.getBssid();
	    rssi = wfr.getRssi();

	    if(!db.containsMac(mac)) {
		if(Debug.on)
		    Debug.println(ModuleName, Debug.EXTRAINFO,
				  "MAC: "+ mac+" not in database");
	    }
	    
	    if(Debug.on && readingSet.containsKey(mac))
		Debug.println(ModuleName, Debug.WARNING,
			      "Clobbering readingSet entry for " + mac);
	    readingSet.put(mac, rssi);
	    macSet.insert(mac);
	}

	//	if(Debug.on)
	//  Debug.println(ModuleName, Debug.DETAIL,
	//	  "Searching " + db.listLocations().size() +
	//	  " locations for MAC: " + mac);
	
	viewPoint = db.getClosestMatchingViewPoint(macSet);
	if(viewPoint == null) {
	    if(Debug.on) {
		Debug.println(ModuleName, Debug.DETAIL,
			      "Considering readingSet: " +
			      readingSet.toString());
		Debug.println(ModuleName, Debug.MOREINFO,
			      "No acceptable match found. " + 
			      "Location is TheVoid.");
	    }
	    return TheVoid;
	}

	winners = tallyVotes(viewPoint.checkReadingSet(readingSet));
	if(winners.size() == 0)
	    winners.add(0, incumbent);

		
	assert incumbent != null : "incumbent != null";
	assert winners != null : "winners != null";
	assert winners.size() > 0 : "winners.size() > 0";

	if(winners.size() == 1) {
	    winner = winners.firstElement();
	} else if(winners.contains(incumbent)) {
	    if(Debug.on)
		Debug.print(ModuleName, Debug.INFO,
			    "Resolved tie.  Incumbent wins.");
	    winner = incumbent;
	} else {
	    if(Debug.on)
		Debug.print(ModuleName, Debug.INFO, 
			    "Unresolved tie.  Picking arbitrarily.");
	    winner = winners.firstElement();
	}
	
	/*	if(winner.equals(TheVoid))
	  voidThreshold = voidExitThreshold;	
	  else
	  voidThreshold = voidEntryThreshold;
	*/	
	return winner;
    }

    public Vector<String> tallyVotes(AbstractMap<String,Double> locVotes,
				     AbstractMap<String,Double> numVotes) {
	double maxVotes = 0;
	double votes;
	Vector<String> winners = new Vector<String>();

	for(String location : locVotes.keySet()) {
	    votes = locVotes.get(location) / numVotes.get(location);
			
	    if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO,
				       "Tallying votes: " + votes +
				       "\t" + location);
			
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
		result += "\t" + winner + " has ";
		result += locVotes.get(winner) / numVotes.get(winner) +
		    " votes\n";
	    }
	    Debug.print(ModuleName, Debug.INFO, result);
	}
		
	return winners;
    }
	
    public static Vector<String> tallyVotes(TreeMap<String,Double> locVotes) {
	double maxVotes = 0;
	double votes;
	Vector<String> winners = new Vector<String>();
	
	for(String location : locVotes.keySet()) {
	    votes = locVotes.get(location);
			
	    if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO,
				       "Tallying votes: " + votes +
				       "\t" + location);
			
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
		result += "\t" + winner + " has ";
		result += locVotes.get(winner) + " votes\n";
	    }
	    Debug.print(ModuleName, Debug.INFO, result);
	}
		
	return winners;
    }

	public void rotateInWinner(String winner) {
		for(int c = 0;c<(winnerSet.length-1);c++)
			winnerSet[c] = winnerSet[c+1];
		winnerSet[winnerSet.length-1] = winner;
	}
	
	public String getWinner(String incumbent) {
		boolean incumbentIsInSet = false;
		int incumbentVotes = 0;
		String candidates[] = new String[winnerSet.length];
		int candidatevotes[] = new int[winnerSet.length];
		int lastused = -1;
		for(int i = 0 ; i<candidates.length; i++) candidates[i] = "";
		Integer freq;
		for(int c = 0; c<winnerSet.length; c++) {
			if(!incumbentIsInSet) if(winnerSet[c].equals(incumbent)) incumbentIsInSet = true;
			int candidateNumber = lookupCandidate(winnerSet[c],candidates);
			if(candidateNumber<0) { 
				candidates[++lastused] = winnerSet[c];
				candidatevotes[lastused]++;
			}
			else {
				candidatevotes[candidateNumber]++;
			}
		}
		int winner = 0, currentmax = 0;
		for(int j=0;j<candidatevotes.length;j++) {
			if(candidatevotes[j]>currentmax) { 
				winner = j;
				currentmax = candidatevotes[j];
			}
		}
		if(candidates[winner].equals("TheVoid") && incumbentIsInSet) {
			int incumbentVal = lookupCandidate(incumbent,candidates);
			System.out.println("Winner is (incumbent)" + incumbent + " with " + 
					candidatevotes[incumbentVal] + " votes.");
			return incumbent;
		}
		System.out.println("Winner is " + candidates[winner] + " with " + 
				candidatevotes[winner] + " votes.");
		return candidates[winner];
	
	}
	
	public int lookupCandidate(String candidate, String[]candidateSet) {
		for(int c = 0; c<candidateSet.length; c++) {
			if(candidateSet[c].equals(candidate)) return c;
		}
		return -1;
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
	
}
