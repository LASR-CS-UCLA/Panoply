package panoply.location;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.StreamTokenizer;

import java.lang.Exception;
import java.lang.Float;
import java.lang.Math;
import java.lang.String;

import java.util.concurrent.PriorityBlockingQueue;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Set;
import java.util.Vector;

import org.placelab.core.BeaconReading;
import org.placelab.core.WiFiReading;

import panoply.event.*;
import panoply.sphere.*;
import panoply.utils.BeaconReadingBuffer;
import panoply.utils.debug.*;

public class SemanticLocationMapper extends EventReceiver implements Runnable {
    HashMap<String,HashMap<String,Vector<Float>>> macLocs;
    HashMap<String,Vector<Float>> locSigVectors;
    HashMap<String,Float> locVotes;
    HashMap<String,Float> candidates;
    HashMap<String,String> locSSIDs;

    final static String TheVoid = "TheVoid";
    String incumbent;

    static Vector<File> locationFiles = new Vector<File>();
    static String defaultDatabaseDirName = "/home/matt/wifi-test/MAC-Database";
    static String databaseDirName;
    static File databaseDir;

    SphereManager sm;
    Thread slmThread;
    PriorityBlockingQueue<Event> eventQueue;

    long windowSize;
    boolean mergeDuplicates;
    BeaconReadingBuffer brb;

    public void init() {
	macLocs = new HashMap<String,HashMap<String,Vector<Float>>>();
	locVotes = new HashMap<String,Float>();
	candidates = new HashMap<String,Float>();
	locSSIDs = new HashMap<String,String>();

	incumbent = TheVoid;

	eventQueue = new PriorityBlockingQueue<Event>(100);
        slmThread = new Thread(this);

	windowSize = SpherePrefs.getIntProperty("SemanticLocationMapperWindow",
						8000);
	mergeDuplicates = SpherePrefs.getBooleanProperty("BeaconReadingBufferMergeDuplicates", false);

	brb = new BeaconReadingBuffer(windowSize, mergeDuplicates);

	locSSIDs.put("TheVoid", "UCLAWLAN");
	locSSIDs.put("BoelterGarden", "CSD");
	locSSIDs.put("InvertedFountain", "UCLAWLAN");
	locSSIDs.put("JanssSteps", "UCLAWLAN");
	locSSIDs.put("LASR", "panoply");
	locSSIDs.put("Powell", "UCLAWLAN");
	locSSIDs.put("RoyceSteps", "UCLAWLAN");
	locSSIDs.put("JerrysOffice", "CSD");
	locSSIDs.put("BombShelter", "UCLAWLAN");
    
    }

    public SemanticLocationMapper(SphereManager sm) {
	init();
	this.sm = sm;
	loadLocationFiles(getLocationFiles());
	
	if(Debug.on)
	    Debug.println("Starting SemanticLocationMapper");
	slmThread.start();
	sm.queueEvent(new RegistryEvent(this));
    }

    public SemanticLocationMapper(SphereManager sm,
				  Vector<File> locationFiles) {
	init();
	this.sm = sm;
	loadLocationFiles(locationFiles);

	if(Debug.on) 
	    Debug.println("Starting SemanticLocationMapper");
	slmThread.start();
	sm.queueEvent(new RegistryEvent(this));
    }

    public SemanticLocationMapper(Vector<File> locationFiles) {
	init();
	loadLocationFiles(locationFiles);
    }
    
    public int[] getEventInterest() {
        return new int[] {EventType.EXTERNAL}; 
    }
    
    public String[] getSupplementalEventInterest() {
        return null;
    }

    public void queueEvent(Event evt) {
        if((evt.getSubTypeVal() != EventSubType.DISCOVERY))
            return;
        else { 
            synchronized(eventQueue) {
		eventQueue.offer(evt);
		eventQueue.notifyAll();
            }
        }
    }

    public void run() {
	Event evt;
	String winner;
	String[] result;
	BeaconReading[] brs;

	while(true) {
	    //	    if(Debug.on)
	    //	Debug.println("SemanticLocationMapper Run Loop...");
	    synchronized(eventQueue) {
		evt = (Event) eventQueue.poll();
		if(evt == null) {
		    try {
			eventQueue.wait();
		    } catch (InterruptedException e) {
			e.printStackTrace();
		    }
		    continue;
		} else {
		    brs = (BeaconReading[]) evt.getAttachment();
		    if(Debug.on && brs == null) {
			Debug.println("SemanticLocationMapper: " +
				      "Event attachment is null! " + 
				      "Inserting anyway.");
		    }
			

		    brb.add((BeaconReading[]) evt.getAttachment());

		    if(Debug.on) Debug.println("Asserting: brb != null");
		    assert(brb != null);

		    brs = brb.toArray();
		    if(brs == null) {
			if(Debug.on)
			    Debug.println("SemanticLocationMapper: " +
					  "BeaconReadingBuffer is empty. " +
					  "Cannot estimate location. " +
					  "Continuing...");
			continue;
		    }
		    		    
		    if(Debug.on) Debug.println("BeaconReadingBuffer Size: " +
					       brs.length);
		    
		    winner = estimateLocation(brs);

		    result = new String[2];

		    result[0] = winner;
		    result[1] = lookupSSID(winner);
		    
		    if(winner == incumbent) {
			publishRefresh(result);
		    } else {
			publishUpdate(result);
			incumbent = winner;
		    }
		}
	    }
	}
    }

    public void loadLocationFiles(Vector<File> locationFiles) {
	String location = null;

	Float signalStrength = null;

	Iterator<File> i;
	File f = null;

	String mac;

	StreamTokenizer st = null;

	for(i = locationFiles.iterator(); i.hasNext();) {
	    f = i.next();
	    mac = f.getName().toLowerCase();

	    if(!macLocs.containsKey(mac)) {
		locSigVectors = new HashMap<String,Vector<Float>>();
		macLocs.put(mac, locSigVectors);
	    } else {
		locSigVectors = macLocs.get(mac);
	    }

	    try {
		st = new StreamTokenizer(new FileReader(f));
		
		while(st.nextToken() != st.TT_EOF) {
		    assert(st.ttype == st.TT_WORD);
		    location = st.sval;
		    
		    st.nextToken();
		    assert(st.ttype == st.TT_NUMBER);
		    signalStrength = new Float(st.nval);
		    
		    //System.err.println(location);
		    if(!locSigVectors.containsKey(location)) {
			locSigVectors.put(location, new Vector<Float>());
		    }
		    locSigVectors.get(location).add(signalStrength);
		}

	    } catch(Exception e) {
		e.printStackTrace();
	    }

	}
	//	for(Object so : macLocs.keySet()) {
	    //System.err.println("Database: " + so);
	//	}
    }

    public String estimateLocation(BeaconReading[] brs) {
	WiFiReading wfr;

	String mac;
	String location;
	int signalStrength;
	Set locations;
	    
	float magnitude;
	float proximity;
	float totalProx;
	int exactMatches;
	float maxProximity;

	float weightedVote;
	float maxVotes;
	float votes;

	Vector<String> winners = new Vector<String>();

	locVotes.clear();
	locVotes.put(TheVoid, new Float(0));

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

	    if(macLocs.containsKey(mac)) {
		locSigVectors = macLocs.get(mac);
		
		for(Object loc : locSigVectors.keySet()) {
		    location = (String) loc;
		    maxProximity = 0;

		    for(float sig: locSigVectors.get(location)) {
			magnitude = Math.abs(signalStrength - sig);

			if(magnitude == 0) {
			    proximity = Float.POSITIVE_INFINITY;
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
		    if(candidates.get(location) == Float.POSITIVE_INFINITY) {
			weightedVote += 1 / exactMatches;
		    }
		}
		locVotes.put(location, weightedVote);
	    }
	    if(candidates.isEmpty()) {
		locVotes.put(TheVoid, locVotes.get(TheVoid) + 1);
	    }
	}

	maxVotes = 0;

	for(Object loc : locVotes.keySet()) {
	    location = (String) loc;
	    votes = locVotes.get(location);
	    
	    if(Debug.on)
		Debug.println("Tallying votes: " + votes + "\t" + location);
	    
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
	    Debug.print(result);
	}

	if(Debug.on) Debug.println("Asserting: incumbent != null");
	assert(incumbent != null);
	if(Debug.on) Debug.println("Asserting: winners.size() > 0");
	assert(winners.size() > 0);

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
    }

    public String lookupSSID(String location) {
	return locSSIDs.get(location);
    }

    public void publishUpdate(String[] result) {
	sm.queueEvent(new LocationEvent(EventSubType.UPDATE, result));
    }
    
    public void publishRefresh(String[] result) {
	sm.queueEvent(new LocationEvent(EventSubType.REFRESH, result));
    }

    public Vector<File> getLocationFiles() {
	databaseDirName = SpherePrefs.getProperty("LocationMapperTestAppDBdir",
						  defaultDatabaseDirName);
	databaseDir = new File(databaseDirName);
	
	for(File f : databaseDir.listFiles()) {
	    locationFiles.add(f.getAbsoluteFile());
	}
	
	return locationFiles;
    }

    //    public void clearVotes() {
    //	locVotes = new HashMap<String,Float>();
    //    }
    
    //    public void vote(String location, float vote) {
    //if(locVotes.containsKey(location)) {
    //	    locVotes.put(location, locVotes.get(location) + vote);
    //	} else {
    //    locVotes.put(location, vote);
    //	}
	
    //    }
}
