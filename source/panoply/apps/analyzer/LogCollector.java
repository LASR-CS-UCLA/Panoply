package panoply.apps.analyzer;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.HashMap;

import panoply.event.*;

import panoply.event.RegistryEvent;
import panoply.iface.Interface;
import panoply.sphere.*;
import panoply.utils.debug.*;

public class LogCollector extends SphereApp implements Runnable{
	static String ModuleName = "TraceCollector";

    String []commands = {"list", "close"};
    
	public final static String ANALYZER_LOG_COLLECTOR_EVENT = "analyzer-log-collector";
	public final static String COLLECTED_LOG_DIR_STRING_TAG = "CollectedLogDir";
	public final static String ANALYZER_LOG_COLLECTOR_ADDRESS_TAG = "AnalyzerLogCollectorAddress";
	public final static String DEFAULT_COLLECTED_LOG_DIR = "Log";
	public static long COLLECTOR_BEACON_PERIOD = 10000;
	public static long COLLECTOR_BEACON_TIMEOUT = COLLECTOR_BEACON_PERIOD + 5000;
	protected long lastCollectorBeacon;
	
	String collectedLogDirName;
	LinkedBlockingQueue queue;	// event queue
	
	HashMap<String, LogFileDes> logFileDesMap;
	
	/**
	 * @param args
	 */
	public LogCollector() {
		super();
        initialize(this);
        setSphereApp(this);
        setAppName(ModuleName);
        logFileDesMap = new HashMap<String, LogFileDes>();
        lastCollectorBeacon = 0;
        queue = new LinkedBlockingQueue();
        collectedLogDirName = SpherePrefs.getProperty(COLLECTED_LOG_DIR_STRING_TAG,
                  DEFAULT_COLLECTED_LOG_DIR);
		
        EventMatcher ed = EventMatcher.createEventMatcher(null, 
        		new String[] {
        		ANALYZER_LOG_COLLECTOR_EVENT
        });            
        sendMyEvent (new RegistryEvent(ed)); 
        SpherePrefs.getInstance().registerAppInterface(commands, this);
	}
	
	public static void main(String args[]) {
		LogCollector traceCollector = new LogCollector ();
		Thread t = new Thread(traceCollector);
		t.start();

        Interface.createAndStart();
	}
	
	public void run() {
		while(true) {
			if (System.currentTimeMillis() - lastCollectorBeacon > COLLECTOR_BEACON_PERIOD)
				sendDiscoveryEvent ();
			
			synchronized(queue) {
				Event event = (Event) queue.poll();
				if(event == null) {
					try {
						queue.wait(1000);
					} catch(InterruptedException ie) {}
				} else {
					if(event.getTypeVal() == EventType.APPLICATION) {
						if(ANALYZER_LOG_COLLECTOR_EVENT.equals(event.getUserType())) {
							handleAnalyzerLogEvent (event);
						}
					}	// if event type = app
				}	// else
			}	// sync
		}	// infinite loop
	}	// run

	@Override
	public void queueEvent(Event event) {
		super.queueEvent(event);	// logging trace
		synchronized(queue) {
			queue.offer(event);
			queue.notifyAll();
		}
	}
	
	protected void sendDiscoveryEvent () {
		Event e = new Event();
		e.setType(EventType.APPLICATION);
		e.setUserType(ANALYZER_LOG_COLLECTOR_EVENT);
		e.setSubType(EventSubType.ADVERTISING);
		sendMyEvent(e);
		lastCollectorBeacon = System.currentTimeMillis();
	}
	
	/**
	 * @param event is a AnalyzerLogEvent
	 */
	protected void handleAnalyzerLogEvent(Event event) {
		if (event.getSubTypeVal()==EventSubType.REGISTER) {
			LogFileStatus lfs = (LogFileStatus) event.getAttachment();
			if (lfs!=null) {
				if (Debug.on)
					Debug.print(ModuleName, Debug.EXTRAINFO, "Receiving register from Log provider sphere "+lfs.logDirName+" "+lfs.sphereID);
				processLogFileStatus(lfs);
			}
		}
	}
	
	protected void processLogFileStatus(LogFileStatus lfs){
		if (lfs==null) return;
		if ((lfs.logFileName!=null) && (lfs.logFileName.size()>0)) {
			for (int i=0; i<lfs.logFileName.size(); i++){
				LogFileDes lfd = new LogFileDes();
				lfd.fileName = lfs.logFileName.get(i);
				lfd.sphereOwner = lfs.sphereID;
				synchronized (logFileDesMap) {
					logFileDesMap.put(lfs.logFileName.get(i), lfd);
				}	// sync
			} // for
		} // if
	}

    public void executeCommand(String s) {
        if(s.equals("list")) {
        	printLogFileDesMap();
        } else if(s.equals("close")) {
            //stop();
        }
    }
    
    public void printLogFileDesMap(){
    	synchronized (logFileDesMap) {
    		for (String filename : logFileDesMap.keySet()) {
    			System.out.print(filename + " ");
    			LogFileDes lfd = logFileDesMap.get(filename);
    			System.out.println(lfd.sphereOwner);
    		}
    		System.out.println("Total "+logFileDesMap.size());
    	}	// sync
    }
}
