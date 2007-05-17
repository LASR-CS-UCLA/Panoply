/**
pdate * TraceLogger
 * The TraceGenerator logs traces into 1 single text file
 * Can be use as a centralized logger for each virtual machine
 * 
 * Note:
 * 		_ Thread safe
 * 		_ Support blocking/unblocking event logging
 * 			Blocking:
 * 				Highly recommend for precide debugger but heavy load	
 * 				Logged all events into the file immediately
 * 			Unblocking:
 * 				Highly recommend for performance
 * 				All events are pushed into queue first and a thread will eventually
 * 					logs them into output file
 * 		_ All logged events are flushed to file immediately 
 * 			(no buffer at the output stream)
 * 		_ To avoid deadlock, alway obtain locks in this order:
 * 			eventQueue, outputFile
 */

package analyzer.log.io;

import java.util.*;
import java.io.*;
import java.util.concurrent.PriorityBlockingQueue;

import java.rmi.dgc.VMID;
import java.nio.channels.*;


import analyzer.*;
import analyzer.event.AnalyzerEvent;
import analyzer.event.AnalyzerEventType;
import analyzer.event.AnalyzerEventInterface;
import analyzer.log.LogEntry;
import analyzer.log.RelationObject;

// some package from Panoply for customized use
import panoply.apps.analyzer.PanoplyAnalyzerEvent;
import panoply.utils.debug.Debug;


public class TraceLogger implements Runnable {
	/**
	 * Is anlyzer enabled (is it compiled in)?
	 */
	public static final boolean on = true;//false;
	static String ModuleName = "TraceLogger";
	public static String traceFileExtension = ".log";
	public static String relFileExtension = ".rel";
	public static String partFileExtension = ".part";
	protected static String defaultDirName = "Log";
	
	public static final String TRACE_HEAD_START_TAG = "<head-start>";
	public static final String TRACE_HEAD_END_TAG = "<head-end>";
	// public static final String TRACE_REL_SEPERATOR_TOKEN = "^";
	public static final String TRACE_NUM_ENTRY_WRITTEN_TAG = "num-written";
	
	public static final String REL_HEAD_START_TAG = "<head-start>";
	public static final String REL_HEAD_END_TAG = "<head-end>";
	public static final String REL_NUM_ENTRY_WRITTEN_TAG = "num-written";
	
    
	// public static Date date = new Date ();		// global clock (kind of)	
	public static VMID vmID = new VMID();		// unique ID of this Logger run
	public static String vmIDStr = null;
    public static boolean isBlockMode = true;			// Blocking/unblocking mode
    
    public static long MAX_ENTRY_PER_PART = 5000;
    protected static String outputDir = null;
	private static String outputFileName = null;		// log file name
	
	// trace header component
	protected static HeaderFile traceHeader = null;
	static Vector<AttributeList> traceHeaderExtraTags = new Vector<AttributeList>();
	
	private static HeaderFile relHeader = null;
	// private static long currentLogFilePart = 0;
	// private static long currentRelFilePart = 0;
	
	protected static String outputLogFileName = null;
	
	private static PrintWriter outputLogFile = null;		// handle to output file
	private static FileWriter outputLogFileFW = null;
	private static BufferedWriter outputLogFileBW = null;
	
	private static FileLock outputLogFileLock = null;
	private static RandomAccessFile  outputLogFileLockRAF = null;
	
	protected static String outputRelFileName = null;
	private static PrintWriter outputRelationFile = null;
	private static FileWriter outputRelationFileFW = null;
	private static BufferedWriter outputRelationFileBW = null;
	private static FileLock outputRelFileLock = null;
	private static RandomAccessFile outputRelFileLockRAF = null;
	
	// private static long numOfTraceEntryIndexWritten = 0;	// overal count from beginning
	// private static long numOfRelEntryIndexWritten = 0;
	private static long numOfLogEntryWrittenInCurrentPart = 0;
	private static long numOfRelEntryWrittenInCurrentPart = 0;
	
	// not synchronized
	protected static HashMap <String, Object> relatedVMID = new HashMap<String, Object>();
	
	// synchronized hashtable contained the last analyzer event created by each thread
	// key = thread ID
	// value = the analyzer event
	protected static Hashtable<Long, AnalyzerEvent> lastAnalyzerEventLogged = new Hashtable<Long, AnalyzerEvent>();
    
	private static PriorityBlockingQueue eventQueue = null; //incoming event queue
    private static Thread tgThread = null;						// thread for this class
    protected static boolean active = false;					// is the generator still logging traces
	
    
    /**
     * Constructor, not used now, since this is a static class
     *
     */
    public TraceLogger () {
    	init (defaultDirName, vmID.toString());
    }
    
	/**
	 * Constructor for TraceLogger, not used now, since this is a static class
	 * Setup file to write to and init variables
	 *
	 */
	public TraceLogger (String dir, String outfilename) {
		init (dir, outfilename);
	}
	
	synchronized static public void init () {
		init(defaultDirName, vmID.toString());
	}
	
	/**
	 * init variables
	 * Should called once at the beginning only (thread safe)
	 * @param outfilename = output file, cannot be null
	 */
	synchronized static public void init (String dir, String outfilename) {
		outputDir = dir;
		outputFileName = outfilename;
		vmIDStr = vmID.toString();
	}
	
	synchronized static public void setBlockMode(boolean mode){
		isBlockMode = mode;
	}
	
	static public boolean isActive(){
		return active;
	}
	
	static public String getLogDir(){
		return outputDir;
	}
	
	synchronized static public void addTraceHeaderExtraTags(AttributeList extratag){
		traceHeaderExtraTags.add(extratag);
	}
	
	/**
	 * Check if this instance of TraceLogger is owning (outputing log into) a log file
	 * @param fullLogFileName
	 * @return
	 */
	static public boolean isLogFileOwner(String fullLogFileName){
		if (fullLogFileName==null) return false;
		return (fullLogFileName.equals(outputLogFileName));
	}

	
	/**
	 * Check if this instance of TraceLogger is owning (outputing log into) a relation file
	 * @param fullRelFileName
	 * @return
	 */
	static public boolean isRelFileOwner(String fullRelFileName){
		if (fullRelFileName==null) return false;
		return (fullRelFileName.equals(outputRelFileName));
	}
	
	/**
	 * @param parentDir MUST be valid
	 * @param logFileName cannot be null
	 * Not thread-safe
	 */
	static protected void createLogFile(File parentDir, String logFileName) 
		throws IOException {
		if (logFileName==null) return;
		File outfile = new File(parentDir, logFileName);
		outputLogFileName = logFileName;
		FileWriter outputLogFileFW = null;
		outputLogFileFW = new FileWriter (outfile);
		BufferedWriter outputLogFileBW = null;
		outputLogFileBW = new BufferedWriter (outputLogFileFW);
		outputLogFile = new PrintWriter (outputLogFileBW);

		outputLogFileLockRAF = new RandomAccessFile(outfile, "rw");
		FileChannel channel = outputLogFileLockRAF.getChannel();
		outputLogFileLock = channel.lock();
		
		traceHeader.generateHeader(outputLogFile);
	}
	
	/**
	 * @param parentDir MUST be valid
	 * @param logFileName cannot be null
	 * Not thread-safe
	 */
	static protected void createRelFile(File parentDir, String relFileName) 
		throws IOException {
		if (relFileName==null) return;
		File outfile = new File (parentDir, relFileName);
		outputRelFileName = relFileName;
		outputRelationFileFW = new FileWriter (outfile);
		outputRelationFileBW = new BufferedWriter (outputRelationFileFW);
		outputRelationFile = new PrintWriter (outputRelationFileBW);
		
		outputRelFileLockRAF = new RandomAccessFile(outfile, "rw");
		FileChannel channel = outputRelFileLockRAF.getChannel();
		outputRelFileLock = channel.lock();
		
		relHeader.generateHeader(outputRelationFile);
	}
	
	static public File getFile2Read(String pathDir, String filename, boolean createDirIfNotExisted){
		File parentDir = FileUtils.prepareDirToRead(pathDir, createDirIfNotExisted);
		if (parentDir==null) return null;
		File logFile = new File(parentDir, filename);
		
		if (logFile==null) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Invalid filename "+filename+" when trying to read in dir "+pathDir);
			return null;
		}
		if (!logFile.exists() || !logFile.canRead()) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Cannot read "+logFile.getName());
			return null;
		}
		return logFile;
	}
	
	/**
	 *	Initialize the traceHeader variable
	 *	To add extra tags into the header, child class need to override this methods 
	 */
	static protected void initTraceHeader(){
		traceHeader = new HeaderFile();
		traceHeader.numEntryWrittenBefore = 0;
		traceHeader.partIndex = 0;
		numOfLogEntryWrittenInCurrentPart = 0;
		traceHeader.setAttributeListVector(traceHeaderExtraTags);
	}
	
	/**
	 * Start generate traces into output file
	 * Thread safe
	 */
	synchronized static public void startLog () {
		if (isActive()) return;			// already running
		
		if (isBlockMode) eventQueue = null;		// no need queue for block mode
		else eventQueue = new PriorityBlockingQueue(100); //thread safe queue
		
		if ((outputDir!=null) && (outputFileName != null)) {
			try {
				File parentDir = FileUtils.prepareDirToWrite(outputDir);
				if (parentDir==null) System.exit(1);
				
				initTraceHeader();
				createLogFile (parentDir, outputFileName+partFileExtension+traceHeader.partIndex+traceFileExtension);
								     
				relHeader = new HeaderFile();
				relHeader.numEntryWrittenBefore = 0;
				relHeader.partIndex = 0;
				numOfRelEntryWrittenInCurrentPart = 0;
				createRelFile(parentDir, outputFileName+partFileExtension+relHeader.partIndex+relFileExtension);				
			} catch (IOException e) {
				if (Debug.on) Debug.print(ModuleName,Debug.WARNING, "Cannot open file to write traces " + e);
				outputLogFile = null;
			}	
		} else {
			if (Debug.on) Debug.print(ModuleName,Debug.WARNING, "Need to set logger file name and/or directory");
			outputLogFile = null;
		}
		
		if (outputLogFile == null) return;

		if (!isBlockMode && (tgThread == null)){
	        tgThread = new Thread (ModuleName); //create and start our thread
	        tgThread.start();
		}
		active = true;		
	}
	
	/**
	 * Close the file and release any associate lock with that file
	 * @param outputFile the file is currently opened to write, MUST be valid and not null
	 * @param outputFileLock the lock associating with the outputFile file, MUST be valid and not null
	 * Thread-safe
	 */
	static protected void closeOutputFile(PrintWriter outputFile,
			BufferedWriter outputFileBW, FileWriter outputFileFW,
			FileLock outputFileLock,
			RandomAccessFile outputFileLockRAM){
		synchronized (outputFile) {
			outputFile.flush ();
			outputFile.close();
			outputFile = null;
			
			try {
				outputFileBW.flush();
				outputFileBW.close();
				outputFileBW = null;
				
				outputFileFW.flush();
				outputFileFW.close();
				outputFileFW = null;				
				
			} catch (Exception e){
				if (Debug.on)
					Debug.print(ModuleName, Debug.WARNING, "Cannot close stream "+outputFileBW);				
			}
			
			try {
				outputFileLock.release();
				outputFileLockRAM.close();
			} catch (Exception e) {
				if (Debug.on)
					Debug.print(ModuleName, Debug.WARNING, "Cannot release lock associating with output file"+outputFileLock);
			}
		}	// sync		
	}
	
	/**
	 * Stop generate traces into output file
	 * Thread safe
	 */
	synchronized static public void stopLog (boolean flushQueue) {
		if (!isActive()) return;		// already stop
		active = false;
		
		// flush all events in the queue into file
		if (flushQueue) {
			synchronized(eventQueue) {
				while (!eventQueue.isEmpty()) {
					AnalyzerEvent event = (AnalyzerEvent) eventQueue.poll();
					logEvent (event);		// logged event into file
	        		// temporay not doing anything with newState
	        		// cuz the anaEvent does not have reference to the real object to
	        		// set the state
				}	// while
			}	// sync
		}	// if
		
		// close the output file
		closeOutputFile(outputLogFile, outputLogFileBW, outputLogFileFW, 
				outputLogFileLock, outputLogFileLockRAF);
		closeOutputFile(outputRelationFile, outputRelationFileBW, outputRelationFileFW, 
				outputRelFileLock, outputRelFileLockRAF);
	}

    /**
     * logEvent
     * 
     * Event is logged into file immediately through this method
     * Thread safe
     */
    static public AnalyzerObjectState logEvent(AnalyzerEvent event) {
    	AnalyzerObjectState objectState = null;
    	if (isActive()) {
    		synchronized (outputLogFile) {
    			objectState = new AnalyzerObjectState(
    					event.getSelfGeneratedEventID(),
    					TraceLogger.outputLogFileName);
    				
    			/*
    				newEventState = event.EVENT_STATE_SELF_ID_TAG+event.EVENT_SEPERATOR_TOKEN
    	    			+event.getSelfGeneratedEventID()+event.EVENT_SEPERATOR_TOKEN
    	    			+event.EVENT_STATE_LOG_FILE_TAG+event.EVENT_SEPERATOR_TOKEN
    	    			+TraceLogger.outputLogFileName+event.EVENT_SEPERATOR_TOKEN;
    			*/
    				
    			LogEntry logentry = new LogEntry(event);
    			logentry.subIndex = numOfLogEntryWrittenInCurrentPart;
    			logentry.print(outputLogFile);
    			outputLogFile.flush();
    			lastAnalyzerEventLogged.put(new Long(Thread.currentThread().getId()), event);
    			
    			numOfLogEntryWrittenInCurrentPart++;	// subtotal
    			traceHeader.numEntryWrittenBefore++;	// total
    			if (numOfLogEntryWrittenInCurrentPart>MAX_ENTRY_PER_PART) {
    				// file too long, cut to another file
    				closeOutputFile(outputLogFile, outputLogFileBW, outputLogFileFW, 
    						outputLogFileLock, outputLogFileLockRAF);
    				File parentDir = FileUtils.prepareDirToWrite(outputDir);
    				if (parentDir==null) System.exit(1);
    				
    				traceHeader.partIndex++;
    				numOfLogEntryWrittenInCurrentPart = 0;
    				try {
        				createLogFile (parentDir, outputFileName+partFileExtension+traceHeader.partIndex+traceFileExtension);
    				} catch (IOException e) {
    					if (Debug.on) Debug.print(ModuleName,Debug.WARNING, "Cannot open file to write traces " + e);
    					outputLogFile = null;
    				}	
    			}	// if
        	}	// sync
    	}	// if
    	return objectState;
    }
    
    /**
     * syncronized
     * 
     * @return the last analyzer event is logged (created) by the same calling thread)
     * 
     */
    public static AnalyzerEvent getLastAnalyzerEventLoggedByThread(){
    	return lastAnalyzerEventLogged.get(new Long(Thread.currentThread().getId()));
    }
	

    /**
     * Log an analyzer event specified with a type
     * Thread-safe
     * 
     * @param analyzerEventInterface	the event to be logged
     * @param creator					the creator of the event
     * @param sender					the sender of the event
     * @param receiver					the next-hop receiver of the event
     * @param finalreceiver				the final receiver of the event
     * @param eventstatus				status defined in AnalyzerEvent.EVENTSTATUS_????
     * @param condEvent					the event condEvent that cause/trigger the analyzerEventInterface
     */
    /*
    static public AnalyzerEvent logEvent(
    		AnalyzerEventType analyzerEventType, 
    		Object creator, 
    		Object sender, 
    		Object receiver, 
    		Object finalreceiver, 
    		long eventstatus, 
    		AnalyzerObject condEvent) {
    	if (!TraceLogger.isActive()) return null;
    	
    	AnalyzerEvent e = analyzerEventType.createAnalyzerEvent(
						    			creator, 
						    			sender, 
						    			receiver, 
						    			finalreceiver, 
						    			eventstatus);
    	if (e==null) return null;
    	
    	
    	if (condEvent!= null){
    		e.addPreCondEvent(condEvent);
    	}
    	
    	AnalyzerObjectState newState = TraceLogger.logEvent(e);
    	e.setAnalyzerObjectState(newState);
    	return e;
    }
    */
	

    /**
     * Log an analyzer event
     * Thread-safe
     * 
     * @param analyzerEventInterface	the event to be logged
     * @param creator					the creator of the event
     * @param sender					the sender of the event
     * @param receiver					the next-hop receiver of the event
     * @param finalreceiver				the final receiver of the event
     * @param eventstatus				status defined in AnalyzerEvent.EVENTSTATUS_????
     * @param condEvent					the event condEvent that cause/trigger the analyzerEventInterface
     */
    static public AnalyzerEvent logEvent(
    		AnalyzerEventInterface analyzerEventInterface, 
    		Object creator, 
    		Object sender, 
    		Object receiver, 
    		Object finalreceiver, 
    		int eventstatus, 
    		AnalyzerObject condEvent) {
    	if (!TraceLogger.isActive()) return null;
    	
    	AnalyzerEvent e = analyzerEventInterface.createAnalyzerEvent(
						    			creator, 
						    			sender, 
						    			receiver, 
						    			finalreceiver, 
						    			eventstatus);
    	if (e==null) return null;    	
    	
    	if (condEvent!= null){
    		e.addPreCondEvent(condEvent);
    	}
    	{
    		// since there is no explicit conditional, check
    		// if this analyzerEventInterface has an ObjectState
    		// we can infer that the previous state cause this current event
    		// (object has changed state)
   			if (analyzerEventInterface instanceof AnalyzerObject){
   				AnalyzerObject anaobj = (AnalyzerObject) analyzerEventInterface;
   				if (anaobj.getAnalyzerObjectState()!=null) {
   					e.addPreCondEvent(anaobj);
   				}
   			}
    	}
    	
    	AnalyzerObjectState newState = TraceLogger.logEvent(e);
    	e.setAnalyzerObjectState(newState);
    	return e;
    }

    /**
     * An action is done on an event due to receipt of another event (condEvent)
     * Thread-safe
     * 
     * @param analyzerEventInterface	the event to be logged
     * @param creator					the creator of the event
     * @param sender					the sender of the event
     * @param receiver					the next-hop receiver of the event
     * @param finalreceiver				the final receiver of the event
     * @param eventstatus				status defined in AnalyzerEvent.EVENTSTATUS_????
     * @param condEvents				array of the event that cause/trigger the analyzerEventInterface
     */
    static public AnalyzerEvent logEvent(
    		AnalyzerEventInterface analyzerEventInterface, 
    		Object creator, 
    		Object sender, 
    		Object receiver, 
    		Object finalreceiver, 
    		int eventstatus, 
    		AnalyzerObject[] condEvents) {
    	if (!TraceLogger.isActive()) return null;
    	
    	AnalyzerEvent e = analyzerEventInterface.createAnalyzerEvent(
    			creator, 
    			sender, 
    			receiver, 
    			finalreceiver, 
    			eventstatus);
    	if (e==null) return null;
    	
    	if ((condEvents!=null) && (condEvents.length>0)){
	    	for (int i=0; i<condEvents.length; i++) {
	    		if (condEvents[i]!=null){
		    		e.addPreCondEvent(condEvents[i]);
	    		}
	    	}
    	} 
    	{
    		// since there is no explicit conditional, check
    		// if this analyzerEventInterface has an ObjectState
    		// we can infer that the previous state cause this current event
    		// (object has changed state)
   			if (analyzerEventInterface instanceof AnalyzerObject){
   				AnalyzerObject anaobj = (AnalyzerObject) analyzerEventInterface;
   				if (anaobj.getAnalyzerObjectState()!=null) {
   					e.addPreCondEvent(anaobj);
   				}
   			}
    	}
    	AnalyzerObjectState newState = TraceLogger.logEvent(e);
    	e.setAnalyzerObjectState(newState);
    	return e;
    }
    
    /**
     * Check if vmidstr is a New and external vmid, if so then log it
     * Otherwise ignore it
     * 
     * @param vmidstr	the VMID need to be check/log
     */
    static public void checkAndLogRelation(String vmidstr){
    	if (!vmIDStr.startsWith(vmidstr)) {
    		// external vmid
    		synchronized (relatedVMID) {
    			if (!relatedVMID.containsKey(vmidstr)) {
    				// new external relation (first seen)
    				relatedVMID.put(vmidstr, null);
    				logRelation (vmidstr);
    			} // if new relation
    		} // sync
    	}	// if other vmid
    }

    /**
     * logRelation
     * NEVER call this directly, should call checkAndLogRelation instead
     * 
     * Relation vmid is logged into file immediately through this method
     * Thread safe
     */
    static public void logRelation(String vmidstr) {
    	if (isActive()) {
    		synchronized (outputRelationFile) {
    			LogEntry logentry = new LogEntry(new RelationObject(vmidstr));
    			logentry.subIndex = numOfRelEntryWrittenInCurrentPart;
    			logentry.print(outputRelationFile);
    			outputRelationFile.flush();
    			
    			numOfRelEntryWrittenInCurrentPart++;	// subtotal
    			relHeader.numEntryWrittenBefore++;	// total
    			if (numOfRelEntryWrittenInCurrentPart>MAX_ENTRY_PER_PART) {
    				// file too long
    				closeOutputFile(outputRelationFile, outputRelationFileBW, outputRelationFileFW, 
    						outputRelFileLock, outputRelFileLockRAF);
    				File parentDir = FileUtils.prepareDirToWrite(outputDir);
    				if (parentDir==null) System.exit(1);
    				
    				relHeader.partIndex++;
    				numOfRelEntryWrittenInCurrentPart = 0;
    				try {
	    				createRelFile(parentDir, outputFileName+partFileExtension+relHeader.partIndex+relFileExtension);
    				} catch (IOException e) {
    					if (Debug.on) Debug.print(ModuleName,Debug.WARNING, "Cannot open file to write traces " + e);
    					outputRelationFile = null;
    				}	
    			}	// if
        	}	// sync
    	}	// if
    }
	
	/**
	 * Get next trace entry in the file
	 * Trace entry includes all info about that trace (trace entry index) and the real traceObject
	 * @param inputLogFile
	 * 		PRE: inputLogFile only contains trace entry (no header file)
	 * 		(must call getHeaderFile method to skip header if Header existed prior to calling this method)
	 * @param traceEntry:	its content will be loaded
	 * @param parseTraceObject: whether to parse the traceObject
	 * @return:
	 * 		true: no error; false otherwise
	 * 		traceEntry.subIndex == -1 if no entry (blank file)
	 */
	public static boolean getNextLogEntry(BufferedReader inputLogFile, LogEntry logEntry, boolean parseTraceObject){
		try {
			String line;
			logEntry.index = -1;
			logEntry.subIndex = -1;
			line = inputLogFile.readLine();
			return getLogEntry(line, logEntry, parseTraceObject, null);
		} catch (IOException e) {
			logEntry.subIndex = -1;
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Error at getNextTraceEntry");
			return false;
		}
	}
	
	/**
	 * Get the last trace entry in the file (normally used to get the file status)
	 * Trace entry includes all info about that trace (trace entry index) and the real traceObject
	 * @param inputFile
	 * 			This method will automatically skip the header file
	 * @param traceEntry:	its content will be loaded
	 * @param parseTraceObject: whether to parse the traceObject
	 * @return:
	 * 		true: no error; false otherwise
	 * 		traceEntry.subIndex == -1 if no entry (blank file)
	 */
	public static boolean getLastLogEntry(File inputFile, LogEntry logEntry, boolean parseTraceObject){
		try {
			BufferedReader inputLogFile = new BufferedReader (new FileReader (inputFile));
			if (HeaderFile.getHeaderFile(inputLogFile)==null) return false;
			return getLastLogEntry(inputLogFile, logEntry, parseTraceObject);
		} catch (Exception e){
			return false;
		}
	}

	/**
	 * Get the last trace entry in the file
	 * Trace entry includes all info about that trace (trace entry index) and the real traceObject
	 * @param inputLogFile
	 * 		PRE: inputLogFile only contains trace entry (no header file)
	 * 		(must call getHeaderFile method to skip header if Header existed prior to calling this method)
	 * @param traceEntry:	its content will be loaded
	 * @param parseTraceObject: whether to parse the traceObject
	 * @return:
	 * 		true: no error; false otherwise
	 * 		traceEntry.subIndex == -1 if no entry (blank file)
	 */
	public static boolean getLastLogEntry(BufferedReader inputLogFile, LogEntry logEntry, boolean parseTraceObject){
		try {
			String line;
			String lastline = null;
			logEntry.index = -1;
			logEntry.subIndex = -1;
			for (line = inputLogFile.readLine(); line != null; line = inputLogFile.readLine()) {
				lastline = line;
			}
			return getLogEntry(lastline, logEntry, parseTraceObject, null);
		} catch (IOException e) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Error when reading last trace entry "+ e);
			return false;
		}
	}
	
	/**
	 * Get trace entry in a line
	 * Trace entry includes all info about that trace (trace entry index) and the real traceObject
	 * @param line: a string containing the trace
	 * @param traceEntry:	its content will be loaded
	 * @param parseTraceObject: whether to parse the traceObject
	 * @return:
	 * 		true: no error; false otherwise
	 * 		traceEntry.subIndex == -1 if no entry (blank file)
	 */
	public static boolean getLogEntry(String line, LogEntry logEntry, boolean parseTraceObject,
			HashMap<String,AnalyzerObject> analyzerobjmap){
		logEntry.index = -1;
		logEntry.subIndex = -1;
		if (line==null) return true;	// no more entry
		return logEntry.parse(line, parseTraceObject, analyzerobjmap);
	}

    /**
     * queueEvent
     * 
     * Events are queued to the TraceGenerator queue through this method.
     */
    static public void queueEvent(AnalyzerEvent event) {
    	if (isActive() && !isBlockMode) {
    		synchronized(eventQueue) {	
    			eventQueue.offer(event); //add the incoming event into the queue
    			eventQueue.notifyAll(); //notify any waiting threads
    		}
    	}
    }
    
    /**
     * main event handling loop
     * watched event queue, and when we have a waiting event, pulls it out of the queue
     * and log it into the output file
     * 
     * Note: Not killing the thread when change from non-block to block
     */
    public void run() {
    	AnalyzerEvent event;

		if (Debug.on) Debug.print(ModuleName,Debug.INFO, "*** Logger running as a thread"+isBlockMode);
        while(true) {
        	if (!isActive()) return;	// someone request to stop it
            synchronized(eventQueue) {
                event = (AnalyzerEvent) eventQueue.poll();
            }
            if(event == null) {
            	synchronized(eventQueue) {
            		try {
                        if(eventQueue.peek() == null)
                            eventQueue.wait();
            		} catch (InterruptedException e) {
            			continue;
            		}
            	}
            	continue; 
            } else {
            	logEvent (event);
        		// temporay not doing anything with newState
        		// cuz the anaEvent does not have reference to the real object to
        		// set the state
            }	// else
        }	// while true
    }	// run ()
    
    public synchronized String[] getAllLogFileList() {
		if (outputDir!=null) {
			File parentDir = new File (outputDir);
			assert parentDir != null: "parentDir != null";
			assert parentDir.isDirectory() || parentDir.mkdir():
					"parentDir.isDirectory() || parentDB.mkdir()";
			assert parentDir.canRead(): "parentDir.canRead()";
				File[] files = parentDir.listFiles();
			if ((files==null) || (files.length<=0)) return null;
			String[] res = new String[files.length];
			for (int i=0; i<files.length; i++) {
				res[i] = files[i].getName();	
			}
			return res;
		} else {
			if (Debug.on) Debug.print(ModuleName,Debug.WARNING, "Need to set logger file name and/or directory");
			return null;
		}
    }
    
    /**
     * @param filename: the file (NOT including the path) 
     * @return the name in front of the part extension and trace extension
     * 		For example: id98288838.part3.trace will return id98288838
     */
    public static String getOriginalFileNameWithoutExtension(String filename){
    	if (filename==null) return null;
    	int index = filename.lastIndexOf(partFileExtension);
    	if (index<=0) return null;
    	return filename.substring(0, index);
    }
	
	public static void removeFile(String path, String filename, String markerFileName){
		if (path==null) return;
		
		if (TraceLogger.isLogFileOwner(filename) || TraceLogger.isRelFileOwner(filename)) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.INFO, "I'm producing log, can't delete file "+filename);
			return;
		}
		
		File parentDBDir = FileUtils.prepareDirToWrite(path);
		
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
}
