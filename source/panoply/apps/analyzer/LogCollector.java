package panoply.apps.analyzer;

import java.io.File;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.HashMap;
import java.util.Vector;
import java.util.*;

import panoply.event.*;

import panoply.event.RegistryEvent;
import panoply.iface.Interface;
import panoply.sphere.*;
import panoply.utils.debug.*;
import analyzer.trace.*;

public class LogCollector extends SphereApp implements Runnable{
	static String ModuleName = "LogCollector";

    String []commands = {"listremote", "transferentry", "numlogrequest", "help"};
    
	public final static String ANALYZER_LOG_COLLECTOR_EVENT = "analyzer-log-collector";
	public final static String COLLECTED_LOG_DIR_STRING_TAG = "CollectedLogDir";
	public final static String ANALYZER_LOG_COLLECTOR_ADDRESS_TAG = "AnalyzerLogCollectorAddress";
	public final static String DEFAULT_COLLECTED_LOG_DIR = "LogCenter";
	public final static String DEFAULT_COLLECTED_LOG_DIR_FILE_MARKER_NAME = "log-donoterase";
	public final static long DEFAULT_MAX_NUM_ENTRY_TO_TRANSFER = 1000;
	public final static long DEFAULT_MAX_NUM_LOG_FILE_REQUEST = 4;
	public static long COLLECTOR_BEACON_PERIOD = 10000;
	public static long COLLECTOR_BEACON_TIMEOUT = COLLECTOR_BEACON_PERIOD + 5000;
	public static long COLLECTOR_PULL_LOG_PERIOD = 9000;
	protected long maxNumEntryToTransfer = 0;
	protected long maxNumLogFileRequest = 0;
	protected long lastCollectorBeacon;
	protected long lastPullRemoteLogFile;
	
	String collectedLogDirName;
	LinkedBlockingQueue queue;	// event queue
	
	HashMap<String, LogFileDes> remoteLogFileDesMap;
	HashMap<String, SphereID[]> remoteLogFilePathMap;
	HashMap<String, LogFileDes> localLogFileDesMap;
	
	Vector<LogFileDes> lastLogFileRequest;
	
	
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
        
        maxNumEntryToTransfer = DEFAULT_MAX_NUM_ENTRY_TO_TRANSFER;
        maxNumLogFileRequest = DEFAULT_MAX_NUM_LOG_FILE_REQUEST;
        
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
        remoteLogFilePathMap = new HashMap<String, SphereID[]>();
        localLogFileDesMap = new HashMap<String, LogFileDes>();
        lastLogFileRequest = new Vector<LogFileDes>();
        System.out.println("Scanning retrieved log file. Please wait...");
        PanoplyTraceLogger.updateLogFileStatus(collectedLogDirName, localLogFileDesMap);
        System.out.println("Done scanning retrieved log file!");
        
        lastCollectorBeacon = 0;
        lastPullRemoteLogFile = 0;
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

			if (System.currentTimeMillis() - lastPullRemoteLogFile > COLLECTOR_PULL_LOG_PERIOD)
				pullRemoteLogFile();
			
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
				processLogFileStatus(lfs, event.getVisitedSpheres());
			}
		} else if (event.getSubTypeVal()==EventSubType.RESPONSE) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.EXTRAINFO, "Receiving Log file from Log provider");
			processLogFileChunk(event);
		}
	}
	
	/**
	 * @param event MUST be a response containing the log file chunk
	 */
	protected void processLogFileChunk(Event event){
		if (event==null) return;
		LogFileChunk lfc = (LogFileChunk) event.getAttachment();
		if (lfc==null) return;
		if ((lfc.startEntry<0) || (lfc.endEntry<0)) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Invalid start/end entry in log chunk "+lfc.startEntry+" "+lfc.endEntry);
			return;
		}
		synchronized (localLogFileDesMap) {
			LogFileDes localcopy = localLogFileDesMap.get(lfc.fileName);
			if (localcopy==null) {
				// new file
				if (lfc.startEntry!=0) {
					// startentry is not 0? something weird
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Start entry is not 0 for a new log file "+lfc.startEntry);
				}
				localcopy = new LogFileDes();
				localcopy.dirName = collectedLogDirName;
				localcopy.fileName = lfc.fileName;
				localcopy.numEntryWritten = 0;
				localcopy.sphereOwner = lfc.sphereOwner;
				localLogFileDesMap.put(lfc.fileName, localcopy);
			}
			PanoplyTraceLogger.appendLogFile(localcopy, lfc);			
		}	// sync
	}
	
	protected void processLogFileStatus(LogFileStatus lfs, SphereID[] spherePath){
		if (lfs==null) return;
		if ((lfs.logFileDes != null) && (lfs.logFileDes.size()>0)) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.INFO, "Receiving "+lfs.logFileDes.size()+" descriptor");
			for (int i=0; i<lfs.logFileDes.size(); i++){
				LogFileDes lfd = lfs.logFileDes.get(i);
				lfd.sphereOwner = lfs.sphereID;
				if (isLogFileCollected(lfd, localLogFileDesMap)) {
					// already collected
					removeRemoteLogFile(lfd);
				} else {
					synchronized (remoteLogFileDesMap) {
						remoteLogFileDesMap.put(lfd.fileName, lfd);
						remoteLogFilePathMap.put(lfd.fileName, spherePath);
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
	
	protected void requestRemoteLogFile(LogFileDes lfd, SphereID[] spherePath){
		if (lfd==null) return;
		Event e = new Event();
		e.setType(EventType.APPLICATION);
		e.setUserType(ANALYZER_LOG_COLLECTOR_EVENT);
		e.setSubType(EventSubType.REQUEST);
		e.setAttachment(lfd);
		sendMyEvent(new DirectedEvent(e,spherePath));
		if (Debug.on) {
			Debug.print(ModuleName, Debug.INFO, "Requesting entry "+lfd.numEntryWritten+" for "+lfd.fileName);
		}
	}
	
	protected void pullRemoteLogFile(){
		int numrequest = 0;
		synchronized (remoteLogFileDesMap){
			lastPullRemoteLogFile = System.currentTimeMillis();
			for (String filename : remoteLogFileDesMap.keySet()) {
				if (numrequest>=this.maxNumLogFileRequest) return;
				LogFileDes remotelfd = remoteLogFileDesMap.get(filename);
				LogFileDes requestlfd = new LogFileDes();
				requestlfd.dirName = remotelfd.dirName;
				requestlfd.fileName = remotelfd.fileName;
				requestlfd.sphereOwner = remotelfd.sphereOwner;
				requestlfd.numEntryWritten = 0;
				requestlfd.maxNumEntryToTransfer = maxNumEntryToTransfer;
				synchronized (localLogFileDesMap) {
					LogFileDes localcopy = localLogFileDesMap.get(filename);
					if (localcopy!=null) {
						requestlfd.numEntryWritten = localcopy.numEntryWritten;
						if (localcopy.numEntryWritten>=remotelfd.numEntryWritten) continue;	// log file not changed since last request
					}
					requestRemoteLogFile(requestlfd, remoteLogFilePathMap.get(filename));
					numrequest++;
				}	// sync
			}	// for
		}	// sync
	}

    public void executeCommand(String s) {
        if(s.equals("listremote")) printLogFileDesMap();
        else if(s.startsWith("transferentry")) cmdTransferEntry(s);
        else if(s.startsWith("numlogrequest")) cmdNumLogRequest(s);
        else if(s.startsWith("help")) cmdHelp(s);
    } 
    
    public void cmdHelp(String s){
    	for (int i=0; i<commands.length; i++)
    		System.out.println(commands[i]);
    }
    
    public void cmdTransferEntry(String s){
    	StringTokenizer st = new StringTokenizer(s);
        st.nextToken();
        String numstr = null;
        long num = 0;
        if (st.hasMoreTokens()) numstr = st.nextToken();
        else {
        	System.out.println("Max entry = "+this.maxNumEntryToTransfer);
        	return;
        }
        try {
        	num = Long.parseLong(numstr);
        } catch (Exception e){
        	num = 0;
        }
        if ((num>0) && (num<=5000)) {
	    	this.maxNumEntryToTransfer = num;
	    	System.out.println("Max entry to transfer set to "+num);
        } else {
        	System.out.println("Invalid number");        	
        }
    }
    
    public void cmdNumLogRequest(String s){
    	StringTokenizer st = new StringTokenizer(s);
        st.nextToken();
        String numstr = null;
        long num = 0;
        if (st.hasMoreTokens()) numstr = st.nextToken();
        else {
        	System.out.println("Max num log file request = "+this.maxNumLogFileRequest);
        	return;
        }
        try {
        	num = Long.parseLong(numstr);
        } catch (Exception e){
        	num = 0;
        }
        if ((num>=0) && (num<=100)) {
	    	this.maxNumLogFileRequest = num;
	    	System.out.println("Max num log file request is set to "+num);
        } else {
        	System.out.println("Invalid number");        	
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
