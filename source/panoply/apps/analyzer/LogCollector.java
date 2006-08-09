package panoply.apps.analyzer;

import java.io.File;
import java.util.concurrent.LinkedBlockingQueue;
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
	public final static long DEFAULT_MAX_NUM_ENTRY_TO_TRANSFER = 2000;
	public final static long DEFAULT_MAX_NUM_LOG_FILE_REQUEST = 10;
	public static long COLLECTOR_BEACON_PERIOD = 10000;
	public static long COLLECTOR_BEACON_TIMEOUT = COLLECTOR_BEACON_PERIOD + 5000;
	public static long COLLECTOR_PULL_LOG_PERIOD = 9000;
	public static long MAX_DES_MAP_LIFETIME = COLLECTOR_BEACON_TIMEOUT * 3;
	protected long maxNumEntryToTransfer = 0;
	protected long maxNumLogFileRequest = 0;
	protected long lastCollectorBeacon;
	protected long lastPullRemoteLogFile;
	
	String collectedLogDirName;
	LinkedBlockingQueue queue;	// event queue
	
	HashMap<String, PanoplyLogFragmentDescriptor> remoteTraceFileDesMap;
	HashMap<String, SphereID[]> remoteTraceFilePathMap;
	HashMap<String, PanoplyLogFragmentDescriptor> localTraceFileDesMap;
	
	HashMap<String, PanoplyLogFragmentDescriptor> remoteRelFileDesMap;
	HashMap<String, SphereID[]> remoteRelFilePathMap;
	HashMap<String, PanoplyLogFragmentDescriptor> localRelFileDesMap;
	
	Vector<PanoplyLogFragmentDescriptor> lastLogFileRequest;
	
	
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
        
        remoteTraceFileDesMap = new HashMap<String, PanoplyLogFragmentDescriptor>();
        remoteTraceFilePathMap = new HashMap<String, SphereID[]>();
        localTraceFileDesMap = new HashMap<String, PanoplyLogFragmentDescriptor>();
        
        remoteRelFileDesMap = new HashMap<String, PanoplyLogFragmentDescriptor>();
        remoteRelFilePathMap = new HashMap<String, SphereID[]>();
        localRelFileDesMap = new HashMap<String, PanoplyLogFragmentDescriptor>();
        
        lastLogFileRequest = new Vector<PanoplyLogFragmentDescriptor>();
        System.out.println("Scanning retrieved log file. Please wait...");
        // PanoplyTraceLogger.updateLogFileStatus(collectedLogDirName, localLogFileDesMap, TraceLogger.logFileExtension);
        // PanoplyTraceLogger.updateLogFileStatus(collectedLogDirName, localRelFileDesMap, TraceLogger.relationFileExtension);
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

			if (System.currentTimeMillis() - lastPullRemoteLogFile > COLLECTOR_PULL_LOG_PERIOD){
				pullRemoteFile(localTraceFileDesMap, remoteTraceFileDesMap, remoteTraceFilePathMap);
				pullRemoteFile(localRelFileDesMap, remoteRelFileDesMap, remoteRelFilePathMap);
			}
			
			discardOldFileDes(remoteTraceFileDesMap, remoteTraceFilePathMap);
			discardOldFileDes(remoteRelFileDesMap, remoteRelFilePathMap);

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
					Debug.print(ModuleName, Debug.EXTRAINFO, "Receiving register from Log provider sphere "+lfs.logDirName+" "+lfs.ownerSphereID);
				processFileStatus(lfs, event.getVisitedSpheres());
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
		PanoplyLogFragmentContent lfc = (PanoplyLogFragmentContent) event.getAttachment();
		if (lfc==null) return;
		if ((lfc.startEntryIndex<0) || (lfc.endEntryIndex<0)) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Invalid start/end entry in log chunk "+lfc.startEntryIndex+" "+lfc.endEntryIndex);
			return;
		}
		if (lfc.isTraceFile()) processFileChunk(localTraceFileDesMap, lfc);
		else if (lfc.isRelFile()) processFileChunk(localRelFileDesMap, lfc);
	}
	
	protected void processFileChunk(HashMap<String, PanoplyLogFragmentDescriptor> localFileDesMap, PanoplyLogFragmentContent lfc){
		synchronized (localFileDesMap) {
			PanoplyLogFragmentDescriptor localcopy = localFileDesMap.get(lfc.fileName);
			if (localcopy==null) {
				// new file
				if (lfc.startEntryIndex!=0) {
					// startentry is not 0? something weird
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Start entry is not 0 for a new log file "+lfc.startEntryIndex);
				}
				localcopy = new PanoplyLogFragmentDescriptor();
				localcopy.dirName = collectedLogDirName;
				localcopy.fileName = lfc.fileName;
				localcopy.endEntryIndex = -1;
				localcopy.sphereOwner = lfc.sphereOwner;
				localFileDesMap.put(lfc.fileName, localcopy);
			}
			PanoplyTraceLogger.appendLogFile(localcopy, lfc);			
		}	// sync
	}
	
	protected void processFileStatus(LogFileStatus lfs, SphereID[] spherePath){
		if (lfs==null) return;
		if ((lfs.logFileDes != null) && (lfs.logFileDes.size()>0)) {
			if (Debug.on) {
				Debug.print(ModuleName, Debug.INFO, "Receiving "+lfs.logFileDes.size()+" log descriptor");
			}
			for (int i=0; i<lfs.logFileDes.size(); i++){
				PanoplyLogFragmentDescriptor lfd = lfs.logFileDes.get(i);
				lfd.sphereOwner = lfs.ownerSphereID;
				if (lfd.isTraceFile()) processFileStatus(lfd, spherePath, localTraceFileDesMap, remoteTraceFileDesMap, remoteTraceFilePathMap);
				else if (lfd.isRelFile()) processFileStatus(lfd, spherePath, localRelFileDesMap, remoteRelFileDesMap, remoteRelFilePathMap);
			} // for
		} else {
			if (Debug.on) {
				Debug.print(ModuleName, Debug.WARNING, "Receiving null logFileDes");
			}
		}
		if ((lfs.relFileDes != null) && (lfs.relFileDes.size()>0)) {
			if (Debug.on) {
				Debug.print(ModuleName, Debug.INFO, "Receiving "+lfs.relFileDes.size()+" rel descriptor");
			}
			for (int i=0; i<lfs.relFileDes.size(); i++){
				PanoplyLogFragmentDescriptor lfd = lfs.relFileDes.get(i);
				lfd.sphereOwner = lfs.ownerSphereID;
				if (lfd.isTraceFile()) processFileStatus(lfd, spherePath, localTraceFileDesMap, remoteTraceFileDesMap, remoteTraceFilePathMap);
				else if (lfd.isRelFile()) processFileStatus(lfd, spherePath, localRelFileDesMap, remoteRelFileDesMap, remoteRelFilePathMap);
			} // for
		} else {
			if (Debug.on) {
				Debug.print(ModuleName, Debug.WARNING, "Receiving null relFileDes");
			}
		}
	}
	
	protected void processFileStatus(PanoplyLogFragmentDescriptor lfd, SphereID[] spherePath, 
			HashMap<String, PanoplyLogFragmentDescriptor> localFileDesMap, 
			HashMap<String, PanoplyLogFragmentDescriptor> remoteFileDesMap,
			HashMap<String, SphereID[]> remoteFilePathMap) {
		
		synchronized (localFileDesMap) {
			PanoplyLogFragmentDescriptor localcopy = localFileDesMap.get(lfd.fileName);
			if (localcopy==null) {
				// check if we have this file?
				localcopy = PanoplyTraceLogger.getLogFileStatus(collectedLogDirName, 
						lfd.fileName, 
						false			// not parsing entry
						);
				if (localcopy!=null) {
					localcopy.dirName = collectedLogDirName;
					localFileDesMap.put(lfd.fileName, localcopy);
				}
			}
		}
		
		if (isFileCollected(lfd, localFileDesMap)) {
			// already collected
			removeRemoteFile(lfd);
		} else {
			synchronized (remoteFileDesMap) {
				lfd.timestampsOfLastCheck = System.currentTimeMillis();
				remoteFileDesMap.put(lfd.fileName, lfd);
				remoteFilePathMap.put(lfd.fileName, spherePath);
			}	// sync
		}	// else
	}
	
	/**
	 * thread-safe
	 * @param lfd MUST not be null
	 * @param localLog
	 * @return
	 */
	protected boolean isFileCollected (PanoplyLogFragmentDescriptor lfd, HashMap<String, PanoplyLogFragmentDescriptor> localFileDesMap){
		if (lfd.endEntryIndex<0) return true;
		if (localFileDesMap==null) return false;
		synchronized (localFileDesMap) {
			PanoplyLogFragmentDescriptor localcopy = localFileDesMap.get(lfd.fileName);
			if (localcopy==null) return false;
			if (localcopy.endEntryIndex < lfd.endEntryIndex) return false;
			return true;
		}
	}
	
	protected void removeRemoteFile(PanoplyLogFragmentDescriptor lfd){
		if (lfd==null) return;
		Event e = new Event();
		e.setType(EventType.APPLICATION);
		e.setUserType(ANALYZER_LOG_COLLECTOR_EVENT);
		e.setSubType(EventSubType.REMOVE);
		e.setAttachment(lfd);
		sendMyEvent(e);
		// lastCollectorBeacon = System.currentTimeMillis();
	}
	
	protected void requestRemoteFile(PanoplyLogFragmentDescriptor lfd, SphereID[] spherePath){
		if (lfd==null) return;
		Event e = new Event();
		e.setType(EventType.APPLICATION);
		e.setUserType(ANALYZER_LOG_COLLECTOR_EVENT);
		e.setSubType(EventSubType.REQUEST);
		e.setAttachment(lfd);
		sendMyEvent(new DirectedEvent(e,spherePath));
		if (Debug.on) {
			Debug.print(ModuleName, Debug.INFO, "Requesting entry "+(lfd.endEntryIndex+1)+" for "+lfd.fileName);
		}
	}
	
	protected void pullRemoteFile(
			HashMap<String, PanoplyLogFragmentDescriptor> localFileDesMap, 
			HashMap<String, PanoplyLogFragmentDescriptor> remoteFileDesMap,
			HashMap<String, SphereID[]> remoteFilePathMap){
		int numrequest = 0;		
		synchronized (remoteFileDesMap){
			lastPullRemoteLogFile = System.currentTimeMillis();
			for (String filename : remoteFileDesMap.keySet()) {
				if (numrequest>=this.maxNumLogFileRequest) return;
				PanoplyLogFragmentDescriptor remotelfd = remoteFileDesMap.get(filename);
				PanoplyLogFragmentDescriptor requestlfd = new PanoplyLogFragmentDescriptor();
				requestlfd.dirName = remotelfd.dirName;
				requestlfd.fileName = remotelfd.fileName;
				requestlfd.sphereOwner = remotelfd.sphereOwner;
				requestlfd.endEntryIndex = -1;
				requestlfd.maxNumEntryToTransfer = maxNumEntryToTransfer;
				synchronized (localFileDesMap) {
					PanoplyLogFragmentDescriptor localcopy = localFileDesMap.get(filename);
					if (localcopy!=null) {
						if (localcopy.endEntryIndex >= remotelfd.endEntryIndex) continue;	// log file not changed since last request
						requestlfd.endEntryIndex = localcopy.endEntryIndex;
					}
					requestRemoteFile(requestlfd, remoteFilePathMap.get(filename));
					numrequest++;
				}	// sync
			}	// for
		}	// sync
	}
	
	protected void discardOldFileDes(
			HashMap<String, PanoplyLogFragmentDescriptor> fileDesMap,
			HashMap<String, SphereID[]> filePathMap){
		synchronized (fileDesMap){
			while (true) {
				boolean changed = false;
				for (String filename : fileDesMap.keySet()) {
					PanoplyLogFragmentDescriptor lfd = fileDesMap.get(filename);
					if (lfd==null) continue;
					if (System.currentTimeMillis()-lfd.timestampsOfLastCheck>MAX_DES_MAP_LIFETIME) {
						fileDesMap.remove(filename);
						filePathMap.remove(filename);
						changed = true;
						break;		// changed the hash, need to re-iterate
					}
				}	// for
				if (!changed) break;	// nothing changed, exit
			} // while
		}	// sync
	}

    public void executeCommand(String s) {
        if(s.equals("listremote")) printRemoteFileDesMap();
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
    
    public void printRemoteFileDesMap(){
    	synchronized (remoteTraceFileDesMap) {
    		for (String filename : remoteTraceFileDesMap.keySet()) {
    			System.out.print(filename + " ");
    			PanoplyLogFragmentDescriptor lfd = remoteTraceFileDesMap.get(filename);
    			System.out.print(lfd.endEntryIndex + " ");
    			System.out.println(lfd.sphereOwner);
    		}
    		System.out.println("Total "+remoteTraceFileDesMap.size());
    	}	// sync
    	synchronized (remoteRelFileDesMap) {
    		for (String filename : remoteRelFileDesMap.keySet()) {
    			System.out.print(filename + " ");
    			PanoplyLogFragmentDescriptor lfd = remoteRelFileDesMap.get(filename);
    			System.out.print(lfd.endEntryIndex + " ");
    			System.out.println(lfd.sphereOwner);
    		}
    		System.out.println("Total "+remoteRelFileDesMap.size());
    	}	// sync
    }
}
