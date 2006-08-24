/**
pdate * TraceLogger
 * Wrapper of TraceLogger for Panoply use
 * 
 */

/*
 * How to use it
 * 		+ Basically issue command like
 * 		if (PanoplyTraceLogger.on) 
 * 			PanoplyTraceLogger.logPanoplyEvent(registryevent, uniqueSenderIDString, 
 * 													uniqueReceiverIDString, eventStatus)
 * 		eventstatus can be send/recv/... (const defined in AnalyzerEvent)
 * EXAMPLE:
 * 		+ You send an Event from Doorman() to SphereManager:
 * 			public Doorman(SphereManager spheremgr) {
				.....
				spheremgr.queueEvent(registryevent);
 * 				if (PanoplyTraceLogger.on) 
 * 						PanoplyTraceLogger.logPanoplyEvent(registryevent, this.toString(), 
 * 								spheremgr.toString(), AnalyzerEvent.EVENTSTATUS_SEND);
 * 				Here this = Doorman() = sender
 * 					spheremgr = receiver
 * 	
 * 		+ You receive an Event at Sphere Manager:
 * 			public queueEvent(registryevent) {
 * 				if (PanoplyTraceLogger.on) 
 * 						PanoplyTraceLogger.logPanoplyEvent(registryevent, null, this.toString(),
 * 							AnalyzerEvent.EVENTSTATUS_RECV);
 * 				here you may not know the sender so sender = null
 * 				spheremgr = this = receiver.
 * 			}
 * 		
 * 		+ An Event A occurs because event X triggered it:
 * 			if (PanoplyTraceLogger.on) 
 * 						PanoplyTraceLogger.logPanoplyEvent(eventA, sender, receiver, eventX);
 * 
 */

package panoply.apps.analyzer;

import java.io.*;
import java.nio.channels.FileChannel;
import java.util.*;

import java.nio.channels.*;


import analyzer.*;
import analyzer.event.*;
import analyzer.trace.*;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;
import panoply.event.Event;
import panoply.event.EventType;


public class PanoplyTraceLogger extends TraceLogger{
	static String ModuleName = "PanoplyTraceLogger";
	
	static Vector<String> noLogAppEvent;	// app event that will not be logged
	static Vector<EventType> noLogSphereEvent;	// sphere event that will not be logged
	
    static {
		// auto initialized everything 
		if (on) runForPanoply();
    }
	
	/**
	 * Customized methods for a quick auto run of the logger for Panoply
	 * Note:
	 * 		No need synchronized since it will call other thread-safe methods
	 *
	 */
	static public void runForPanoply () {
		if (isActive) return;			// already running
		
		// is the Logging enable at all?
		String analyzerlogstat = SpherePrefs.getProperty("AnalyzerLogStatus", "OFF");
		if (analyzerlogstat.equalsIgnoreCase("OFF")) return;
		
		// do not log the "analyzer log collector app"
		noLogAppEvent = new Vector();
		noLogAppEvent.add(LogCollector.ANALYZER_LOG_COLLECTOR_EVENT);	
		noLogSphereEvent = new Vector();
		noLogSphereEvent.add(new EventType(EventType.ANALYZERLOGCOLLECT));
		
		init (defaultDirName, vmID.toString());					// init some variable
		readPrefsFromPanoply ();	// read all preferences from Panoply);
		startLog();					// start the logger
	}
	
	/**
	 * Read all the preferences from Panoply for the Logger
	 *
	 */
	synchronized static public void readPrefsFromPanoply () {
		if (isActive) return;			// already running
		
		String blockmode = SpherePrefs.getProperty("AnalyzerLogMode");
		isBlockMode = true;
		if (blockmode!=null) {
			if (blockmode.equalsIgnoreCase("BLOCK")) isBlockMode = true;
			else if (blockmode.equalsIgnoreCase("NONBLOCK")) isBlockMode = false;
		} 
	}

    /**
     * logPanoplyEvent
     * 
     * PanoplyEvent is logged into file immediately through this method
     * Thread safe
     * If you know the sender and/or receiver of this event, 
     * 		please use method logPanoplyEvent instead
     * 
     */
	/*
    static public void logPanoplyEvent(panoply.event.Event panoplyEvent, long eventstatus) {
    	logPanoplyEvent (panoplyEvent, null, null, eventstatus);
    }
    */
	
    /**
     * Log a PanoplyEvent to be forwarded - the sender is NOT the creator 
     *
     * @param panoplyEvent the event to be sent
     * @param sender the sender of this event (normally "this")
     * @param receiver the next hop receiver in the chain (normally the ???? in "????".queueEvent)
     * 
     *
     * Thread safe 
     * This action will be logged into file immediately
     */
    static public void logPanoplyEventForwarding(
    		panoply.event.Event panoplyEvent,	// the event
    		Object forwarder,					// forwarder of this event 
    		Object receiver						// receiver (next hop/receiver in the chain)
    		) {
    	logPanoplyEvent(panoplyEvent, null, forwarder, receiver, AnalyzerEvent.EVENTSTATUS_SENDING);
    }
    
    /**
     * Log "a panoply event is received"
     * Thread safe 
     *  
     * @param eventtype			type of the event
     * @param forwarder			forwarder of this event
     * @param receiver			receiver of this event
     * @param conditionEvent	the event that triggered panoplyEvent (null if not known)
     */
    static public void logPanoplyEventForwarding(
    		AnalyzerEventType eventtype,		// the event type
    		Object forwarder,					// forwarder of this event 
    		Object receiver,					// receiver (next hop/receiver in the chain)
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {
    	logPanoplyExtraEvent(eventtype,			// event type
    			null,							// unknown creator
    			forwarder,						// forwarder of this event
    			receiver,						// receiver of the event
    			AnalyzerEvent.EVENTSTATUS_SENDING,
    			conditionEvent					// the event that triggered panoplyEvent (null if not known)
    			);
    }
    

    /**
     * Log a PanoplyEvent to be sent - the sender IS the creator
     * 
     * @param panoplyEvent	the event to be sent
     * @param sender		the sender
     * @param receiver		the receiver
     */
    static public void logPanoplyEventSending(
    		panoply.event.Event panoplyEvent,	// the event to be sent
    		Object sender,						// sender and creator (normally "this") 
    		Object receiver						// receiver (next hop/receiver in the chain)
    		) {
    	logPanoplyEventSending(panoplyEvent, sender, receiver, null);
    }
    

    /**
     * Log a PanoplyEvent to be sent - the sender IS the creator
     * 
     * @param panoplyEvent	the event to be sent
     * @param sender		the sender
     * @param receiver		the receiver
     * @param conditionEvent the previous event that triggered this event
     */
    static public void logPanoplyEventSending(
    		panoply.event.Event panoplyEvent,	// the event to be sent
    		Object sender,						// sender and creator (normally "this") 
    		Object receiver,					// receiver (next hop/receiver in the chain)
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {
    	logPanoplyEventWithPreCondition(panoplyEvent, sender, sender, receiver, 
    			AnalyzerEvent.EVENTSTATUS_SENDING, conditionEvent);
    }
    

    /**
     * Log a PanoplyEvent to be sent - the sender IS the creator
     * 
     * @param panoplyEvent	the event to be sent
     * @param sender		the sender
     * @param receiver		the receiver
     */
    static public void logPanoplyEventSending(
    		AnalyzerEventType eventtype,	// the event to be sent
    		Object sender,						// sender and creator (normally "this") 
    		Object receiver,					// receiver (next hop/receiver in the chain)
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {
    	logPanoplyExtraEvent(eventtype,			// event type
    			sender,							// creator
    			sender,							// sender
    			receiver,						// receiver of the event
    			AnalyzerEvent.EVENTSTATUS_SENDING,
    			conditionEvent					// the event that triggered panoplyEvent (null if not known)
    			);
    }
	
    /**
     * Log "a panoply event is received"
     * Thread safe 
     * 
     * @param panoplyEvent:		event of panoply
     * @param receiver:			receiver of this event
     * @param conditionEvent:	the event that triggered panoplyEvent (null if not known)
     */
    static public void logPanoplyEventRecved(
    		panoply.event.Event panoplyEvent, 
    		Object receiver,
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {
    	logPanoplyEventWithPreCondition(panoplyEvent, null, null, receiver, 
    			AnalyzerEvent.EVENTSTATUS_RECVED, conditionEvent);
    }
	
    /**
     * Log "an extra event is received"
     * Thread safe 
     * 
     * @param eventtype:		type of this extra event
     * @param receiver:			receiver of this event
     * @param conditionEvent:	the event that triggered panoplyEvent (null if not known)
     */
    static public void logPanoplyEventRecved(
    		AnalyzerEventType eventtype, 
    		Object receiver,
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {
    	logPanoplyExtraEvent(eventtype,			// event type
    			null,							// unknown creator
    			null,							// unknown sender
    			receiver,						// receiver of the event
    			AnalyzerEvent.EVENTSTATUS_RECVED,
    			conditionEvent					// the event that triggered panoplyEvent (null if not known)
    			);
    }
	
    /*
    static public void logPanoplyEventProcess(panoply.event.Event panoplyEvent, 
    		Object sender, Object receiver) {
    	logPanoplyEvent (panoplyEvent, sender, receiver, AnalyzerEvent.EVENTSTATUS_PROCESS);
    }
    */
    /**
     * Log a PanoplyEvent (that is processing)
     * Thread safe 
     * This action will be logged into file immediately
     * 
     * @param panoplyEvent	the event processed
     * @param processor	the one processing this event (normally "this")
     */
    static public void logPanoplyEventProcessing(panoply.event.Event panoplyEvent, Object processor) {
    	logPanoplyEvent (panoplyEvent, null, null, processor, AnalyzerEvent.EVENTSTATUS_PROCESSING);
    }
    
    /**
     * Log "an extra event is processing"
     * Thread safe 
     * 
     * @param eventtype:		type of this extra event
     * @param processor:		who processing this event
     * @param conditionEvent:	the event that triggered panoplyEvent (null if not known)
     */
    static public void logPanoplyEventProcessing(
    		AnalyzerEventType eventtype, 
    		Object processor,
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {
    	logPanoplyExtraEvent(eventtype,			// event type
    			null,							// unknown creator
    			null,							// unknown sender
    			processor,						// receiver of the event
    			AnalyzerEvent.EVENTSTATUS_PROCESSING,
    			conditionEvent					// the event that triggered panoplyEvent (null if not known)
    			);
    }
	

    /**
     * Log a Panoply event
     * 
     * @param panoplyEvent	the event to be logged
     * @param creator	who create this event
     * @param sender	the sender of this event (null if unknown)
     * @param receiver	the next hop receiver of this event (null if unknown)
     * @param eventstatus	status defined in AnalyzerEvent.EVENTSTATUS_????
     */
    static public void logPanoplyEvent(panoply.event.Event panoplyEvent, 
    		Object creator, Object sender, 
    		Object receiver, long eventstatus) {
    	logPanoplyEventWithPreCondition(panoplyEvent, creator, sender, receiver, eventstatus, (AnalyzerObject)null);
    }
	

    /**
     * An action is done on an event due to receipt of another event (condEvent)
     * Thread-safe
     * 
     * @param panoplyEvent the event to be logged
     * @param sender	the sender of the event
     * @param receiver	the next-hop receiver of the event
     * @param eventstatus	status defined in AnalyzerEvent.EVENTSTATUS_????
     * @param condEvent	the event condEvent that cause/trigger the panoplyEvent
     */
    static public void logPanoplyEventWithPreCondition(panoply.event.Event panoplyEvent, 
    		Object creator, Object sender, Object receiver, long eventstatus, 
    		AnalyzerObject condEvent) {
    	if (!isActive) return;
    	if (!isPanoplyEventLogAble(panoplyEvent)) return;
    	
    	checkAndLogRelation(panoplyEvent);
    	PanoplyAnalyzerEvent e = new PanoplyAnalyzerEvent (panoplyEvent, creator, sender, receiver, eventstatus);
    	if (condEvent!= null){
        	checkAndLogRelation(condEvent);
    		e.addPreCondPanoplyEvent(condEvent);
    	}
    	TraceLogger.logEvent(e);
    }	

    /**
     * An action is done on an event due to receipt of another event (PRE_COND)
     * Thread-safe
     * 
     * @param panoplyEvent	the event to be logged
     * @param sender	the sender of the event
     * @param receiver	the receiver of the event
     * @param eventstatus	status defined in AnalyzerEvent.EVENTSTATUS_????
     * @param preCond[]:	array of preCond event that cause/trigger the panoplyEvent
     */
    static public void logPanoplyEventWithPreCondition(panoply.event.Event panoplyEvent, 
    		Object creator, Object sender, Object receiver, long eventstatus, 
    		panoply.event.Event[] preCond) {
    	if (!isActive) return;
    	if (!isPanoplyEventLogAble(panoplyEvent)) return;

    	checkAndLogRelation(panoplyEvent);
    	PanoplyAnalyzerEvent e = new PanoplyAnalyzerEvent (panoplyEvent, creator, sender, receiver, eventstatus);
    	for (int i=0; i<preCond.length; i++) {
    		if (preCond[i]!=null){
	    		e.addPreCondPanoplyEvent(preCond[i]);
	        	checkAndLogRelation(preCond[i]);
    		}
    	}
    	TraceLogger.logEvent(e);
    }
    
    /**
     * Log an extra event is done due to a receipt of another event (condEvent)
     * Thread-safe
     * 
     * @param panoplyEvent the event to be logged
     * @param sender	the sender of the event
     * @param receiver	the next-hop receiver of the event
     * @param eventstatus	status defined in AnalyzerEvent.EVENTSTATUS_????
     * @param condEvent	the event condEvent that cause/trigger this extra event
     * return the extra event logged
     * 
     */
    static public PanoplyAnalyzerEvent logPanoplyExtraEvent(AnalyzerEventType eventtype, 
    		Object creator, Object sender, Object receiver, long eventstatus, 
    		AnalyzerObject condEvent) {
    	if (!isActive) return null;
    	
    	PanoplyAnalyzerEvent e = PanoplyAnalyzerEvent.generateExtraEvent(eventtype, creator, sender, receiver, eventstatus);
    	if (condEvent != null) {
    		checkAndLogRelation(condEvent);
    		e.addPreCondPanoplyEvent(condEvent);
    	}
    	TraceLogger.logEvent(e);
    	return e;
    }
    
    /**
     * Log "an Object is created", when the creator is unknown
     * @param createdObject		the created object (child) 
     * @return
     */
    static public PanoplyAnalyzerEvent logPanoplyObjectCreated(Object createdObject){
    	return logPanoplyObjectCreated(createdObject, null, null);
    }
    
    /**
     * Log "an Object is created"
     * @param createdObject		the child
     * @param creatorObject		the creator
     * @param conditionEvent	the event conditionEvent that cause/trigger this creation
     * @return
     */
    static public PanoplyAnalyzerEvent logPanoplyObjectCreated(Object createdObject, Object creatorObject,
    		AnalyzerObject conditionEvent){
    	if (!isActive) return null;
    	
    	PanoplyAnalyzerEvent e = PanoplyAnalyzerEvent.generateObjectCreatedEvent(creatorObject, createdObject);
    	if (conditionEvent!=null) {
    		checkAndLogRelation(conditionEvent);
    		e.addPreCondPanoplyEvent(conditionEvent);
    	}
    	TraceLogger.logEvent(e);    	
    	return e;
    }
    
    /**
     * @param pathDir
     * @param filename
     * @param isParseFirstLastTraceObject: to parse the first and last entry or not
     * @return
     * 		Descriptor of that file
     * 		Null if failed
     * Can be used for both trace+rel files
     */
    static public PanoplyLogFragmentDescriptor getLogFileStatus(String pathDir, String filename,
			boolean isParseFirstLastTraceObject){
    	File logFile = getFile2Read(pathDir, filename, false);
    	return getLogFileStatus(logFile, isParseFirstLastTraceObject);
    }
    
    /**
     * @param logFile must be valid
     * @return
     * 		Descriptor of that file
     * 		Null if failed
     * Can be used for both trace+rel files
     */
    static public PanoplyLogFragmentDescriptor getLogFileStatus(
    		File logFile,
			boolean isParseFirstLastTraceObject){
    	try {
			BufferedReader inputLogFile = new BufferedReader (new FileReader (logFile));
			PanoplyLogFragmentDescriptor lfd = new PanoplyLogFragmentDescriptor();
			lfd.headerFile = HeaderFile.getHeaderFile(inputLogFile);
			if (lfd.headerFile==null){
				return null;
			}
	    	lfd.dirName = logFile.getParent();
			lfd.fileName = logFile.getName();
			LogEntry logEntry = lfd.createLogEntry();
			if (logEntry==null) {
				if (Debug.on)
					Debug.print(Debug.WARNING, "Invalid log file "+logFile.getPath());
				return null;
			}
			
			// get info of the first entry
			if (!TraceLogger.getNextLogEntry(inputLogFile, logEntry, isParseFirstLastTraceObject)) return null;
			lfd.startEntryIndex = logEntry.subIndex;
			if (lfd.startEntryIndex<0) return null;
			if (isParseFirstLastTraceObject) lfd.setFirstEntry(logEntry.getLogEntryObject());
			
			// get info of the last entry
			logEntry = lfd.createLogEntry();
	    	if (!getLastLogEntry(logFile, logEntry, isParseFirstLastTraceObject)) return null;
	    	lfd.endEntryIndex = logEntry.subIndex;
			if (isParseFirstLastTraceObject) lfd.setLastEntry(logEntry.getLogEntryObject());
	    	
			lfd.setVMID(PanoplyTraceLogger.getVMIDFromFileName(lfd.fileName));
			lfd.sphereOwner = null;
			return lfd;
    	} catch (Exception e){
    		return null;
    	}
    }
	
	static public LogFileStatus getAllLogFileStatus(boolean isParseFirstLastTraceObject){
		return getAllLogFileStatus(getLogDir(), isParseFirstLastTraceObject);
	}
	
	static public LogFileStatus getAllLogFileStatus(String pathDir,
			boolean isParseFirstLastTraceObject){
		if (pathDir==null) return null;
		File parentDir = new File (pathDir);
		if (!parentDir.isDirectory() || !parentDir.canRead()) return null;
		LogFileStatus lfs = new LogFileStatus();
		lfs.logDirName = pathDir;
		lfs.logFileDes = new Vector<PanoplyLogFragmentDescriptor>();
		lfs.relFileDes = new Vector<PanoplyLogFragmentDescriptor>();

		for(File f : parentDir.listFiles()) {
			if (f.getName().endsWith(TraceLogger.traceFileExtension)){
				PanoplyLogFragmentDescriptor lfd = getLogFileStatus(f, isParseFirstLastTraceObject);
				if ((lfd==null) || (lfd.endEntryIndex<0)) {
					PanoplyTraceLogger.removeFile(pathDir, f.getName(), LogCollector.DEFAULT_COLLECTED_LOG_DIR_FILE_MARKER_NAME);
					continue;
				}
				lfd.dirName = pathDir;
				lfs.logFileDes.add(lfd);
			}
			if (f.getName().endsWith(TraceLogger.relFileExtension)){
				PanoplyLogFragmentDescriptor lfd = getLogFileStatus(f, isParseFirstLastTraceObject);
				if ((lfd==null) || (lfd.endEntryIndex<0)) {
					PanoplyTraceLogger.removeFile(pathDir, f.getName(), LogCollector.DEFAULT_COLLECTED_LOG_DIR_FILE_MARKER_NAME);
					continue;
				}
				lfd.dirName = pathDir;
				lfs.relFileDes.add(lfd);
			}
		} // for			
		return lfs;
	}
	
	static public void updateAllLogFileStatus(String pathDir, HashMap<String, PanoplyLogFragmentDescriptor> logFileDesMap, String extension){
		if ((pathDir==null) || (logFileDesMap==null)) return;
		File parentDir = new File (pathDir);
		if (!parentDir.isDirectory() || !parentDir.canRead()) return;

		for(File f : parentDir.listFiles()) {
			if (f.getName().endsWith(extension)){
				PanoplyLogFragmentDescriptor lfd = getLogFileStatus(f, false);	// no need to parse entry's detail
				if ((lfd==null) || (lfd.endEntryIndex<0)) continue;
				lfd.dirName = pathDir;
				logFileDesMap.put(lfd.fileName, lfd);
			}
		} // for
	}
	
	/**
	 * @param pathDir must be valid and not null
	 * @return
	 * 		Called by LogViewerFrame
	 */
	static public PanoplyLogDescriptorList getAllLogDescriptor(File pathDir,
			boolean isParseFirstLastTraceObject){
		if ((pathDir==null) || !pathDir.isDirectory() || !pathDir.canRead()) return null;
		PanoplyLogDescriptorList lds = new PanoplyLogDescriptorList();
		for (File f : pathDir.listFiles()) {
			if (f.getName().endsWith(TraceLogger.traceFileExtension)){
				PanoplyLogFragmentDescriptor lfd = getLogFileStatus(f, isParseFirstLastTraceObject);
				if ((lfd==null) || (lfd.endEntryIndex<0)) continue;
				lds.addFragment(lfd);				
			}			
		}	// for
		if (lds.getLogCount()<=0) return null;
		return lds;		
	}
	
	
	
	public static PanoplyLogFragmentContent readFile(String path, String filename, long startEntry, long maxNumEntryToRead){
		File logFile = getFile2Read(path, filename, false);
		PanoplyLogFragmentContent lfc = new PanoplyLogFragmentContent();
		lfc.dirName = path;
		lfc.fileName = filename;
		readFile(logFile, startEntry, lfc, maxNumEntryToRead);
		
		if (lfc.startEntryIndex==-1) return null;
		else return lfc;
	}
	
	/**
	 * Parse entries from a log file starting from a certain index
	 * 
	 * @param logFile: MUST be a valid log file
	 * @param startEntry: starting entry to read 
	 * @param lfc: return entry
	 * @param maxNumEntryToRead: maximum number of entry to read (-1: no limit)
	 * 
	 * If no entry is found/satisfied, return lfc.startEntryIndex==-1
	 */
	protected static boolean parseFile(File logFile, long startEntry, PanoplyLogProcessor myLog, 
			PanoplyLogFragmentContent lfc, long maxNumEntryToRead){
		try {
			int numentry = 0;
			lfc.endEntryIndex = -1;
			lfc.startEntryIndex = -1;
			BufferedReader inputLogFile = new BufferedReader (new FileReader (logFile));
			lfc.headerFile = HeaderFile.getHeaderFile(inputLogFile);
			if (startEntry==0) {
				if (lfc.headerFile==null) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Error when parsing header file "+logFile.getName());
					inputLogFile.close();
					return false;
				}
			}
			String line;
			for (line = inputLogFile.readLine(); line != null; line = inputLogFile.readLine()) {
				// get the entry info
				LogEntry logEntry = new LogEntry(new PanoplyAnalyzerEvent());
				if (!getLogEntry(line, logEntry, true)) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Error at readfile in "+line);
					inputLogFile.close();
					return false;					
				}
				// only process entry starting from startEntry
				if (logEntry.subIndex>=startEntry) {
					if (lfc.startEntryIndex==-1) lfc.startEntryIndex = logEntry.subIndex;
					myLog.addLogEntry(logEntry);
					lfc.endEntryIndex = logEntry.subIndex;
					if ((maxNumEntryToRead>=0) && 
							(lfc.endEntryIndex-lfc.startEntryIndex>maxNumEntryToRead)) break;
				}
			}
			inputLogFile.close();
			return true;
		} catch (IOException e) {
			return false;
		}		
	}
	
	/**
	 * Read entry from a log file starting from a certain index
	 * 
	 * @param logFile: MUST be a valid log file
	 * @param startEntry: starting entry to read 
	 * @param lfc: return entry
	 * @param maxNumEntryToRead: maximum number of entry to read
	 * 
	 * If no entry is found/satisfied, return lfc.startEntryIndex==-1
	 */
	protected static void readFile(File logFile, long startEntry, PanoplyLogFragmentContent lfc, 
			long maxNumEntryToRead){
		try {
			int numentry = 0;
			lfc.endEntryIndex = -1;
			lfc.startEntryIndex = -1;
			BufferedReader inputLogFile = new BufferedReader (new FileReader (logFile));
			lfc.headerFile = HeaderFile.getHeaderFile(inputLogFile);
			if (startEntry==0) {
				if (lfc.headerFile==null) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Error when parsing header file "+logFile.getName());
					inputLogFile.close();
					return;
				}
			}
			String line;
			StringBuffer sb = new StringBuffer();
			lfc.logContent = sb;
			for (line = inputLogFile.readLine(); line != null; line = inputLogFile.readLine()) {
				// get the entry info
				LogEntry logEntry = new LogEntry();
				if (!getLogEntry(line, logEntry, false)) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Error at readfile in "+line);
					inputLogFile.close();
					return;					
				}
				// only process entry starting from startEntry
				if (logEntry.subIndex>=startEntry) {
					if (lfc.startEntryIndex==-1) lfc.startEntryIndex = logEntry.subIndex;
					sb.append(line);
					sb.append("\r\n");
					lfc.endEntryIndex = logEntry.subIndex;
					if (lfc.endEntryIndex-lfc.startEntryIndex>maxNumEntryToRead) break;
				}
			}
			inputLogFile.close();
			return;
		} catch (IOException e) {
			return;
		}		
	}
	
	public static void appendLogFile(PanoplyLogFragmentDescriptor lfd, PanoplyLogFragmentContent lfc){
		if (lfd.dirName==null) return; 
		File parentDBDir = new File(lfd.dirName);
		if ((parentDBDir==null) || !parentDBDir.isDirectory() || !parentDBDir.canWrite()) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Invalid Dir Name "+lfd.dirName+" when performing deleting log "+lfd.fileName);
			return;
		}
		File logFile = new File(parentDBDir, lfd.fileName);
		try {
			if ((logFile==null) || (!logFile.exists() && !logFile.createNewFile())) {
				if (Debug.on)
					Debug.print(ModuleName, Debug.WARNING, "Cannot create log file "+lfd.dirName+" "+lfd.fileName);
				return;
			}
		} catch (Exception e) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Cannot create log file "+lfd.dirName+" "+lfd.fileName);
			return;
		}
		if (lfd.endEntryIndex != lfc.startEntryIndex - 1) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Mismatch entry index "+lfd.endEntryIndex+" "+lfc.startEntryIndex);
			return;
		}
		StringBuffer sb = lfc.logContent;
		if (sb==null) return;
		try {
			PrintWriter outputLogFile = new PrintWriter(new BufferedWriter (new FileWriter (logFile, true)));
			if (lfc.startEntryIndex==0){
				// first entry, need to generate headerfile
				if (lfc.headerFile==null){
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING, "Cannot find header in PanoplyLogFragmentContent to append to log file "+lfd.dirName+" "+lfd.fileName);
					return;					
				} 
				lfc.headerFile.generateHeader(outputLogFile);
			}
			outputLogFile.print(sb.toString());
			if (Debug.on)
				Debug.print(ModuleName, Debug.INFO, "Appended "+(lfc.endEntryIndex-lfc.startEntryIndex+1)+" entries from "
						+lfc.startEntryIndex+" to "+lfc.endEntryIndex+" for log file "+lfd.fileName);
			outputLogFile.close();
		} catch (Exception e){
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Error appending "+(lfc.endEntryIndex-lfc.startEntryIndex)+" entries from "
						+lfc.startEntryIndex+" to "+lfc.endEntryIndex+" for log file "+lfd.fileName);
		}
		// get the info of the last entry
		LogEntry logEntry = new LogEntry();
		if (!getLastLogEntry(logFile, logEntry, false) || (logEntry.subIndex<0)){
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Invalid entry count in log file "+lfd.fileName);
			return;
		}
		lfd.endEntryIndex = logEntry.subIndex;
		if (Debug.on)
			Debug.print(ModuleName, Debug.INFO, "Entry written = "+lfd.endEntryIndex);
	}
	
	public static void removeFile(String path, String filename, String markerFileName){
		if (path==null) return;
		
		if (TraceLogger.isLogFileOwner(filename) || TraceLogger.isRelFileOwner(filename)) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.INFO, "I'm producing log, can't delete file "+filename);
			return;
		}
		
		File parentDBDir = prepareDirToWrite(path);
		
		if (markerFileName!=null) {
			// make sure not removing the file in the collected log dir
			File markerFile = new File(parentDBDir, markerFileName);
			if ((markerFile!=null) && markerFile.exists()) {
				if (Debug.on)
					Debug.print(ModuleName, Debug.WARNING, "Marker file detected, possibly Log dir and Collected Log Dir is the same.  Ignore remove Log request.");
				return;
			}
		}
		
		File logFile = new File(parentDBDir, filename);
		if ((logFile==null) || !logFile.exists()) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "File "+logFile.getName()+" not existed when performing deleting log ");
			return;
		}
		
		try {
			RandomAccessFile raf = new RandomAccessFile(logFile, "rw");
			FileChannel channel = raf.getChannel();
			// Try acquiring the lock without blocking. This method returns
	        // null or throws an exception if the file is already locked.
			FileLock tmplock = channel.tryLock();
			tmplock.release();
		} catch (Exception e) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Cannot lock file to delete "+logFile.getName()+" when performing deleting log ");
			return;			
		}
		
		if (!logFile.delete()) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Cannot delete "+logFile.getName()+" when performing deleting log ");
			return;
		}
		
		if (Debug.on)
			Debug.print(ModuleName, Debug.INFO, "Delete "+logFile.getName()+" successfully");
	}
    
    protected static boolean isPanoplyEventLogAble (panoply.event.Event panoplyEvent) {
    	if ((panoplyEvent==null) || (noLogAppEvent==null)
    			|| (noLogAppEvent.size()==0)) return true;
    	
    	if (panoplyEvent.getTypeVal()==EventType.APPLICATION) {
	    	for (int i=0; i<noLogAppEvent.size(); i++) {
	    		String utype = noLogAppEvent.get(i);
	    		if (utype==null) continue;
	    		if (utype.equals(panoplyEvent.getUserType())) return false;
	    	}
	    	return true;
    	} else {
    		for (int i=0; i<noLogSphereEvent.size(); i++) {
    			if (panoplyEvent.getTypeVal()==noLogSphereEvent.elementAt(i).val) return false;
    		}
    	}
    	return true;
    }
    
    protected static void checkAndLogRelation(AnalyzerObject panoplyEvent){ 
		if (panoplyEvent instanceof panoply.event.Event){			
	    	String eventvmid = getVMID((panoply.event.Event) panoplyEvent);
	    	if (eventvmid==null) {
	    		if (Debug.on) Debug.print(ModuleName, Debug.WARNING, "Panoply event unique ID doesn't contain VMID "+panoplyEvent);
	    	} else {
		    	if (!vmIDStr.startsWith(eventvmid)) {
		    		// other vmid
		    		synchronized (relatedVMID) {
		    			if (!relatedVMID.containsKey(eventvmid)) {
		    				// new relation
		    				relatedVMID.put(eventvmid, null);
		    				TraceLogger.logRelation (eventvmid);
		    			} // if new relation
		    		} // sync
		    	}	// if other vmid
	    	} // else
		}
    }
    
    public static String getVMID(panoply.event.Event panoplyEvent) {
    	if (panoplyEvent!=null) {
    		String id = panoplyEvent.getUniqueID().toString();
    		if (id==null) return null;
    		int i = id.lastIndexOf(':');
    		if (i<0) return null;
    		return id.substring(0, i);
    	} else return null;
    }
	
	/**
     * @param filename: the file (NOT including the path) 
     * @return the vmid in the filename
     * 		For example: id98288838.part3.trace will return id98288838
	 */
	public static String getVMIDFromFileName(String filename){
		return TraceLogger.getOriginalFileNameWithoutExtension(filename);
	}
}
