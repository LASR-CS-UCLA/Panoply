package panoply.location;

import java.io.File;
import java.io.BufferedWriter;
import java.io.FileWriter;

import java.util.HashMap;
import java.util.Vector;
import java.util.StringTokenizer;
import java.util.concurrent.PriorityBlockingQueue;

import org.placelab.core.BeaconReading;
import org.placelab.core.WiFiReading;

import panoply.event.*;
import panoply.sphere.*;
import panoply.utils.debug.*;


public class SemanticLocationScanner extends EventReceiver implements Runnable {
    boolean assertionsEnabled;

    static Vector<File> locationFiles = new Vector<File>();
    static String defaultDatabaseDirName = "/home/matt/wifi-test/MAC-Database";
    static String databaseDirName;
    static File databaseDir;

    Thread slsThread;
    PriorityBlockingQueue<Event> eventQueue;

    long timeout;

    boolean scanning;
    String currentLocation;
    HashMap<String,Vector<String>> macEntrys;
    
    public void init() {
	assertionsEnabled = false;
	assert assertionsEnabled = true;
	if(Debug.on && !assertionsEnabled)
	    Debug.println("Warning: SemanticLocationScanner contains " +
			  "assertions, but assertions are not\nenabled.  " +
			  "you can enable them with java -ea");
	
	eventQueue = new PriorityBlockingQueue<Event>(100);

	timeout = SpherePrefs.getIntProperty("SemanticLocationScannerTimeout",
					     5000);
	databaseDirName = SpherePrefs.getProperty("LocationMapperTestAppDBdir",
						  defaultDatabaseDirName);

	databaseDir = new File(databaseDirName);
	assert databaseDir.isDirectory() : "databaseDir.isDirectory()";

	macEntrys = new HashMap<String,Vector<String>>();
	scanning = false;
    }

    public SemanticLocationScanner(SphereManager sm) {
	init();
	sm.queueEvent(new RegistryEvent(this));
	start();
    }

    public void start() {
	if(Debug.on) Debug.println("Starting SemanticLocationScanner");
	slsThread = new Thread(this, "SemanticLocationScanner Thread");
	slsThread.start();
    }

    public void stop() {
	if(Debug.on) Debug.println("Stopping SemanticLocationScanner");
	slsThread = null;
	//eventQueue.notifyAll();
    }

    public int[] getEventInterest() {
        return new int[] {EventType.EXTERNAL}; 
    }
    
    public String[] getUserInterest() {
        return new String[] {"SLSControl"};
    }

    public void queueEvent(Event event) {
        if(event.getSubTypeVal() == EventSubType.DISCOVERY || 
	   event.getUserType() != null &&
	   event.getUserType().equals("SLSControl") ) {
            synchronized(eventQueue) {
		eventQueue.offer(event);
		eventQueue.notifyAll();
            }
        }
    }

    public void run() {
	Event event;

	while(slsThread == Thread.currentThread()) {
	    synchronized(eventQueue) {
		for(event = (Event) eventQueue.poll();
		    event == null && slsThread == Thread.currentThread();
		    event = (Event) eventQueue.poll()) {
		    try {
			eventQueue.wait(timeout);
		    } catch (InterruptedException e) {
			e.printStackTrace();
		    }
		}
	    }
	    assert event != null : "event != null";

	    if(scanning && event.getSubTypeVal() == EventSubType.DISCOVERY) {
		if(Debug.on) Debug.println("Processing readings");
		processReadings((BeaconReading[]) event.getAttachment());
	    } else if(event.getUserType() != null &&
		      event.getUserType().equals("SLSControl")) {
		if(Debug.on) Debug.println("Processing command.");
		processCommand((String) event.getAttachment());
	    }


	}
	if(Debug.on) Debug.println("SemanticLocationScanner stopped");
    }

    public void processReadings(BeaconReading[] brs) {
	WiFiReading wfr;
	String mac;
	Vector<String> readings;

	for(BeaconReading br : brs) {
	    wfr = (WiFiReading) br;
	    mac = wfr.getBssid();

	    if(!macEntrys.containsKey(mac)) {
		macEntrys.put(mac, new Vector<String>());
	    }
	    
	    readings = macEntrys.get(mac);
	    readings.add(wfr.getNormalizedSignalStrength() + "\t" + 
			 wfr.getRssi() + "\n");
	}
    }
    
    public void beginScan(String location) {
	if(Debug.on) Debug.println("Beginning scan for: \"" + location + "\"");
	currentLocation = location;
	macEntrys.clear();
	scanning = true;
    }

    public void beginAntiScan(String location) {
	beginScan("Anti-" + location);
    }

    public void endScan() {
	if(Debug.on) Debug.println("Ending scan.");
	String mac;
	File f;
	BufferedWriter bw;
	
	for(Object obj : macEntrys.keySet()) {
	    mac = (String) obj;
	    f = new File(databaseDir, mac);
	    if(Debug.on) Debug.println("Writing file:" + f.getAbsoluteFile());
	    try {
		bw = new BufferedWriter(new FileWriter(f, true));

		for(String entry : macEntrys.get(mac)) {
		    bw.write(currentLocation + "\t" + entry);
		}

		bw.close();
	    } catch (Exception e) {
		e.printStackTrace();
	    }
	}

	macEntrys.clear();
	scanning = false;
	if(Debug.on) Debug.println("Scan ended.");
    }

    public void pauseScan() {
	scanning = false;
	if(Debug.on) Debug.println("Scan paused.");
    }

    public void resumeScan() {
	if(Debug.on) Debug.println("Resuming scan.");
	scanning = true;
    }

    public void abortScan() {
	macEntrys.clear();
	scanning = false;
	if(Debug.on) Debug.println("Scan aborted.");
    }

    public void processCommand(String s) {
	assert s != null : "s != null";
	StringTokenizer st = new StringTokenizer(s);
	String cmd;

	if(st.hasMoreTokens()) {
	    cmd = st.nextToken();
	    
	    if(cmd.equalsIgnoreCase("beginScan")) {
		beginScan(st.nextToken());
	    } else if(cmd.equalsIgnoreCase("beginAntiScan")) {
		beginAntiScan(st.nextToken());
	    } else if(cmd.equalsIgnoreCase("endScan")) {
		endScan();
	    } else if(cmd.equalsIgnoreCase("pauseScan")) {
		pauseScan();
	    } else if(cmd.equalsIgnoreCase("resumeScan")) {
		resumeScan();
	    } else if(cmd.equalsIgnoreCase("abortScan")) {
		abortScan();
	    } else {
		System.out.println("Unrecognized command: \"" + cmd + "\""); 
	    }
	    
	} else {
	    System.out.println("Null command: \"" + s + "\"");
	}
    }
}
