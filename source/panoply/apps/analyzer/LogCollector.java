package panoply.apps.analyzer;

import java.io.File;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.HashMap;

import panoply.event.*;

import panoply.event.RegistryEvent;
import panoply.iface.Interface;
import panoply.sphere.*;
import panoply.utils.debug.*;
import analyzer.trace.*;

public class LogCollector extends SphereApp implements Runnable{
	static String ModuleName = "LogCollector";

    String []commands = {"listremote", "close"};
    
	public final static String ANALYZER_LOG_COLLECTOR_EVENT = "analyzer-log-collector";
	public final static String COLLECTED_LOG_DIR_STRING_TAG = "CollectedLogDir";
	public final static String ANALYZER_LOG_COLLECTOR_ADDRESS_TAG = "AnalyzerLogCollectorAddress";
	public final static String DEFAULT_COLLECTED_LOG_DIR = "LogCenter";
	public final static String DEFAULT_COLLECTED_LOG_DIR_FILE_MARKER_NAME = "log-donoterase";
	public static long COLLECTOR_BEACON_PERIOD = 10000;
	public static long COLLECTOR_BEACON_TIMEOUT = COLLECTOR_BEACON_PERIOD + 5000;
	protected long lastCollectorBeacon;
	
	String collectedLogDirName;
	LinkedBlockingQueue queue;	// event queue
	
	HashMap<String, LogFileDes> remoteLogFileDesMap;
	HashMap<String, LogFileDes> localLogFileDesMap;
	
	/**
	 * @param args
	 */
	public LogCollector() {
		super();
        initialize(this);
        setSphereApp(this);
        setAppName(ModuleName);

        collectedLogDirName = SpherePrefs.getProperty(COLLECTED_LOG_DIR_STRING_TAG,
                  DEFAULT_COLLECTED_LOG_DIR);
        
		File parentDBDir = new File (collectedLogDirName);
		if ((parentDBDir==null) || !(parentDBDir.isDirectory() ||
				parentDBDir.mkdir()) || !parentDBDir.canWrite()) {
			System.out.println("Invalid Dir Name "+collectedLogDirName+". Abort");
			System.exit(0);
		}
		
		File markerFile = new File(parentDBDir, DEFAULT_COLLECTED_LOG_DIR_FILE_MARKER_NAME);
		if (!markerFile.exists()) {
			try {
				markerFile.createNewFile();
			} catch (Exception e) {
				System.out.println("Cannot create marker file "+markerFile.getName()+", abort.");
				System.exit(0);
			}
		}
        
        remoteLogFileDesMap = new HashMap<String, LogFileDes>();
        localLogFileDesMap = new HashMap<String, LogFileDes>();
        PanoplyTraceLogger.updateLogFileStatus(collectedLogDirName, localLogFileDesMap);
        
        lastCollectorBeacon = 0;
        queue = new LinkedBlockingQueue();
		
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
			pullRemoteLogFile();
		} else if (event.getSubTypeVal()==EventSubType.RESPONSE) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.EXTRAINFO, "Receiving Log file from Log provider");
		}
	}
	
	protected void processLogFileStatus(LogFileStatus lfs){
		if (lfs==null) return;
		if ((lfs.logFileDes != null) && (lfs.logFileDes.size()>0)) {
			for (int i=0; i<lfs.logFileDes.size(); i++){
				LogFileDes lfd = lfs.logFileDes.get(i);
				lfd.sphereOwner = lfs.sphereID;
				if (isLogFileCollected(lfd, localLogFileDesMap)) {
					// already collected
					removeRemoteLogFile(lfd);
				} else {
					synchronized (remoteLogFileDesMap) {
						remoteLogFileDesMap.put(lfd.fileName, lfd);
					}	// sync
				}	// else
			} // for
		} // if
	}
	
	/**
	 * thread-safe
	 * @param lfd MUST not be null
	 * @param localLog
	 * @return
	 */
	protected boolean isLogFileCollected (LogFileDes lfd, HashMap<String, LogFileDes> localLog){
		if (localLog==null) return false;
		synchronized (localLog) {
			LogFileDes localcopy = localLog.get(lfd.fileName);
			if (localcopy==null) return false;
			if (localcopy.numEntryWritten < lfd.numEntryWritten) return false;
			return true;
		}
	}
	
	protected void removeRemoteLogFile(LogFileDes lfd){
		if (lfd==null) return;
		Event e = new Event();
		e.setType(EventType.APPLICATION);
		e.setUserType(ANALYZER_LOG_COLLECTOR_EVENT);
		e.setSubType(EventSubType.REMOVE);
		e.setAttachment(lfd);
		sendMyEvent(e);
		// lastCollectorBeacon = System.currentTimeMillis();
	}
	
	protected void requestRemoteLogFile(LogFileDes lfd){
		if (lfd==null) return;
		Event e = new Event();
		e.setType(EventType.APPLICATION);
		e.setUserType(ANALYZER_LOG_COLLECTOR_EVENT);
		e.setSubType(EventSubType.REQUEST);
		e.setAttachment(lfd);
		sendMyEvent(e);
	}
	
	protected void pullRemoteLogFile(){
		synchronized (remoteLogFileDesMap){
			for (String filename : remoteLogFileDesMap.keySet()) {
				LogFileDes remotelfd = remoteLogFileDesMap.get(filename);
				LogFileDes requestlfd = new LogFileDes();
				requestlfd.dirName = remotelfd.dirName;
				requestlfd.fileName = remotelfd.fileName;
				requestlfd.sphereOwner = remotelfd.sphereOwner;
				requestlfd.numEntryWritten = 0;
				synchronized (localLogFileDesMap) {
					LogFileDes localcopy = localLogFileDesMap.get(filename);
					if (localcopy!=null) {
						requestlfd.numEntryWritten = localcopy.numEntryWritten;
					}
					requestRemoteLogFile(requestlfd);
				}	// sync
			}	// for
		}	// sync
	}

    public void executeCommand(String s) {
        if(s.equals("listremote")) {
        	printLogFileDesMap();
        } else if(s.equals("close")) {
            //stop();
        }
    }
    
    public void printLogFileDesMap(){
    	synchronized (remoteLogFileDesMap) {
    		for (String filename : remoteLogFileDesMap.keySet()) {
    			System.out.print(filename + " ");
    			LogFileDes lfd = remoteLogFileDesMap.get(filename);
    			System.out.print(lfd.numEntryWritten + " ");
    			System.out.println(lfd.sphereOwner);
    		}
    		System.out.println("Total "+remoteLogFileDesMap.size());
    	}	// sync
    }
}
