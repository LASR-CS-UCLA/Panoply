package panoply.location;

import java.io.File;

import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.*;
import panoply.sphere.*;
import panoply.utils.debug.*;


public class SemanticLocationScanner extends EventReceiver implements Runnable {
    boolean assertionsEnabled;

    static Vector<File> locationFiles = new Vector<File>();
    static String defaultDatabaseDirName = "/home/matt/wifi-test/MAC-Database";
    static String databaseDirName;
    static File databaseDir;

    SphereManager sm;
    Thread slsThread;
    PriorityBlockingQueue<Event> eventQueue;

    long timeout;

    public void init() {
	assertionsEnabled = false;
	assert assertionsEnabled = true;
	if(Debug.on && !assertionsEnabled)
	    Debug.println("Warning: SemanticLocationMapper contains " +
			  "assertions, but assertions are not\nenabled.  " +
			  "you can enable them with java -ea");
	
	eventQueue = new PriorityBlockingQueue<Event>(100);

	timeout = SpherePrefs.getIntProperty("SemanticLocationScannerTimeout",
					     5000);
    }

    public SemanticLocationScanner(SphereManager sm) {
	init();
	this.sm = sm;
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
    }

    public int[] getEventInterest() {
        return new int[] {EventType.EXTERNAL}; 
    }
    
    public String[] getSupplementalEventInterest() {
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

	    
	}
	if(Debug.on) Debug.println("SemanticLocationScanner stopped");
    }
}
