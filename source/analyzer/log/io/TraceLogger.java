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

import analyzer.event.AnalyzerEvent;
import analyzer.event.AnalyzerEventInterface;
import analyzer.event.EnhancedAnalyzerEventList;
import analyzer.log.AnalyzerEventParameter;
import analyzer.log.LogDescriptorList;
import analyzer.log.LogEntry;
import analyzer.log.LogFragmentDescriptor;
import analyzer.log.RelationObject;
import analyzer.log.StackTraceWrapper;
import analyzer.log.processor.LogProcessor;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectState;
import analyzer.utils.AttributeList;

import panoply.apps.analyzer.log.PanoplyLogFragmentDescriptor;
import panoply.utils.debug.Debug;


public class TraceLogger implements Runnable {
	/**
	 * Is anlyzer enabled (is it compiled in)?
	 */
	public static final boolean on = true;//false;
	protected static boolean logStackTraceStatus = false; 
	static String ModuleName = "TraceLogger";		
	
	public static String HEADER_TAG_NAME = "AnalyzerTraceFileTag";
	
	public static int EVENT_DETAIL_LOG_FILE_IDX = 0;
	public static int EVENT_RELATION_LOG_FILE_IDX = 1;
	public static int EVENT_STACK_TRACE_LOG_FILE_IDX = 2;	
	public static int NUM_LOG_FILE_TYPES = 3;
	
	public static String[] logFileExtension = new String[NUM_LOG_FILE_TYPES];
	public static final String[] LOG_FILE_HEADER_TAG_START = new String[NUM_LOG_FILE_TYPES];
	public static final String[] LOG_FILE_HEADER_TAG_END = new String[NUM_LOG_FILE_TYPES];
	public static final String[] LOG_FILE_HEADER_TAG_NUM_ENTRY_WRITTEN = new String[NUM_LOG_FILE_TYPES];
	static Vector[] LOG_FILE_HEADER_TAG_EXTRA = new Vector[NUM_LOG_FILE_TYPES];
	
	protected static HeaderFile[] logFileHeader = new HeaderFile[NUM_LOG_FILE_TYPES];
	
	protected static String[] logFileName = new String[NUM_LOG_FILE_TYPES];		
	private static FileWriter[] logFileFW = new FileWriter[NUM_LOG_FILE_TYPES];
	private static BufferedWriter[] logFileBW = new BufferedWriter[NUM_LOG_FILE_TYPES];	
	// handle to output file
	private static Object[] logFileSynchObj = new Object[NUM_LOG_FILE_TYPES];	
	private static PrintWriter[] logFilePW = new PrintWriter[NUM_LOG_FILE_TYPES];
	private static FileLock[] logFileLock = new FileLock[NUM_LOG_FILE_TYPES];
	private static RandomAccessFile[] logFileLockRAF = new RandomAccessFile[NUM_LOG_FILE_TYPES];
	private static long[] numOfEntryWrittenInCurrentLogFilePart = new long[NUM_LOG_FILE_TYPES]; 
	static {
		// auto initialized everything
		logFileExtension[EVENT_DETAIL_LOG_FILE_IDX] = ".log";
		logFileExtension[EVENT_RELATION_LOG_FILE_IDX] = ".rel";
		logFileExtension[EVENT_STACK_TRACE_LOG_FILE_IDX] = ".sta";
		
		for (int i=0; i<NUM_LOG_FILE_TYPES; i++){
			logFileSynchObj[i] = new Object();
			LOG_FILE_HEADER_TAG_START[i] = "<head-start>";
			LOG_FILE_HEADER_TAG_END[i] = "<head-end>";
			LOG_FILE_HEADER_TAG_NUM_ENTRY_WRITTEN[i] ="num-written";
			LOG_FILE_HEADER_TAG_EXTRA[i] = new Vector<AttributeList>();
			logFileHeader[i] = null;
			logFileName[i] = null;
			logFileFW[i] =  null;
			logFileBW[i] = null;
			logFilePW[i] = null;
			logFileLock[i] = null;
			logFileLockRAF[i] = null;
			numOfEntryWrittenInCurrentLogFilePart[i] = 0;
		}
	}
	
	// public static String traceFileExtension = ".log";
	// public static String relFileExtension = ".rel";
	
	public static String partFileExtension = ".part";
	protected static String defaultDirName = "Log";

	/*
	public static final String TRACE_HEAD_START_TAG = "<head-start>";
	public static final String TRACE_HEAD_END_TAG = "<head-end>";
	public static final String TRACE_NUM_ENTRY_WRITTEN_TAG = "num-written";
	
	public static final String REL_HEAD_START_TAG = "<head-start>";
	public static final String REL_HEAD_END_TAG = "<head-end>";
	public static final String REL_NUM_ENTRY_WRITTEN_TAG = "num-written";
	*/
	
    
	public static VMID vmID = new VMID();		// unique ID of this Logger run
	public static String vmIDStr = null;
    public static boolean isBlockMode = true;			// Blocking/unblocking mode
    
    public static long MAX_ENTRY_PER_PART = 5000;
    protected static String outputDir = null;
	private static String outputFileNamePrefix = null;		// log file name
	
	// trace header component
	/*
	protected static HeaderFile traceHeader = null;
	static Vector<AttributeList> traceHeaderExtraTags = new Vector<AttributeList>();
	
	private static HeaderFile relHeader = null;
	*/
	
	/*
	protected static String outputLogFileName = null;	
	private static PrintWriter outputLogFile = null;		// handle to output file
	private static FileWriter outputLogFileFW = null;
	private static BufferedWriter outputLogFileBW = null;	
	private static FileLock outputLogFileLock = null;
	private static RandomAccessFile  outputLogFileLockRAF = null;

	protected static String outputStackTraceFileName = null;
	private static PrintWriter outputStackTraceFile = null;		// handle to output file
	private static FileWriter outputStackTraceFileFW = null;
	private static BufferedWriter outputStackTraceFileBW = null;	
	private static FileLock outputStackTraceFileLock = null;
	private static RandomAccessFile  outputStackTraceFileLockRAF = null;
	
	protected static String outputRelFileName = null;
	private static PrintWriter outputRelationFile = null;
	private static FileWriter outputRelationFileFW = null;
	private static BufferedWriter outputRelationFileBW = null;
	private static FileLock outputRelFileLock = null;
	private static RandomAccessFile outputRelFileLockRAF = null;
	*/
	
	// private static long numOfTraceEntryIndexWritten = 0;	// overal count from beginning
	// private static long numOfRelEntryIndexWritten = 0;
	// private static long numOfLogEntryWrittenInCurrentPart = 0;
	// private static long numOfRelEntryWrittenInCurrentPart = 0;
	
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
    	init (defaultDirName);
    }
	
	synchronized static public void init () {
		init(defaultDirName);
	}
	
	/**
	 * init variables
	 * Should called once at the beginning only (thread safe)
	 * 
	 * @param dir		:		directory to write the log files
	 * @param outfilename:		output file name prefix, cannot be null
	 */
	synchronized static public void init (String dir) {
		outputDir = dir;
		outputFileNamePrefix = vmID.toString();		// don't change this, it will affect getVMIDFromFileName
		vmIDStr = vmID.toString();
	}

	/**
	 * @param filename:
	 *            the file (NOT including the path)
	 * @return the vmid in the filename For example: id98288838.part3.trace will
	 *         return id98288838
	 */
	public static String getVMIDFromFileName(String filename) {
		return TraceLogger.getOriginalFileNameWithoutExtension(filename);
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
	
	public static void setLogStackTraceStatus(boolean logstacktrace){
		logStackTraceStatus = logstacktrace; 
	}
	
	public static boolean getLogStackTraceStatus(){
		return logStackTraceStatus; 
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
	

	//**************************************************************************
    //************************** WRITE *****************************************
	//**************************************************************************
	
	/**
	 * Add extra tag into a header of a log file type
	 * 
	 * @param logFileTypeIdx:		index to the log file type
	 * @param extratag		:		the tag to add
	 */
	synchronized static public void addHeaderExtraTags(int logFileTypeIdx, AttributeList extratag){
		LOG_FILE_HEADER_TAG_EXTRA[logFileTypeIdx].add(extratag);
	}
	
	/**
	 * Check if this instance of TraceLogger is owning (outputing log into) a log file
	 * 
	 * @param logFileTypeIdx:		index to the log file type
	 * @param fullLogFileName:		fullname of the log file
	 * @return
	 */
	static public boolean isLogFileOwner(int logFileTypeIdx, String fullLogFileName){
		if (fullLogFileName==null) return false;
		return (fullLogFileName.equals(logFileName[logFileTypeIdx]));
	}
	
	/**
	 * Create a new log file
	 * Not thread-safe
	 * 
	 * @param logFileTypeIdx:		index to the log file type
	 * @param parentDir:			MUST be valid
	 * @param logFileNamePrefix:	prefix of the file name, cannot be null
	 */
	static protected void createLogFile(int logFileTypeIdx, File parentDir, String logFileNamePrefix) 
		throws IOException {
		if (logFileNamePrefix==null) return;
		String fullLogFileName = 
			logFileNamePrefix + partFileExtension +
			logFileHeader[logFileTypeIdx].partIndex + 
			logFileExtension[logFileTypeIdx];
		
		File outfile = new File(parentDir, fullLogFileName);
		logFileName[logFileTypeIdx] = fullLogFileName;
		logFileFW[logFileTypeIdx] = new FileWriter (outfile);
		logFileBW[logFileTypeIdx] = new BufferedWriter (logFileFW[logFileTypeIdx]);
		logFilePW[logFileTypeIdx] = new PrintWriter (logFileBW[logFileTypeIdx]);

		logFileLockRAF[logFileTypeIdx] = new RandomAccessFile(outfile, "rw");
		FileChannel channel = logFileLockRAF[logFileTypeIdx].getChannel();
		logFileLock[logFileTypeIdx] = channel.lock();
		
		logFileHeader[logFileTypeIdx].generateHeader(logFilePW[logFileTypeIdx]);
	}
	
	/**
	 *	Initialize the traceHeader variable
	 *	To add extra tags into the header, child class need to override this methods 
	 */
	/*
	static protected void initTraceHeader(){
		traceHeader = new HeaderFile();
		traceHeader.numEntryWrittenBefore = 0;
		traceHeader.partIndex = 0;
		numOfLogEntryWrittenInCurrentPart = 0;
		traceHeader.setAttributeListVector(traceHeaderExtraTags);
	}
	*/
	/**
	 *	Initialize the traceHeader variable
	 *	To add extra tags into the header, child class need to override this methods 
	 *
	 * @param logFileTypeIdx:		index to the log file type
	 */
	static protected void initLogFileHeader(int logFileTypeIdx){
		logFileHeader[logFileTypeIdx] = new HeaderFile();
		logFileHeader[logFileTypeIdx].numEntryWrittenBefore = 0;
		logFileHeader[logFileTypeIdx].partIndex = 0;		
		logFileHeader[logFileTypeIdx].setAttributeListVector(LOG_FILE_HEADER_TAG_EXTRA[logFileTypeIdx]);
		
		numOfEntryWrittenInCurrentLogFilePart[logFileTypeIdx] = 0;
	}
	
	
	/**
	 * Start generate traces into output file
	 * Thread safe
	 */
	synchronized static public void startLog () {
		if (isActive()) return;			// already running
		
		if (isBlockMode) eventQueue = null;		// no need queue for block mode
		else eventQueue = new PriorityBlockingQueue(100); //thread safe queue
		
		if ((outputDir!=null) && (outputFileNamePrefix != null)) {
			try {
				File parentDir = FileUtils.prepareDirToWrite(outputDir);
				if (parentDir==null) System.exit(1);
				
				initLogFileHeader(EVENT_DETAIL_LOG_FILE_IDX);
				createLogFile (EVENT_DETAIL_LOG_FILE_IDX, parentDir, outputFileNamePrefix);
				
				initLogFileHeader(EVENT_RELATION_LOG_FILE_IDX);								     
				createLogFile(EVENT_RELATION_LOG_FILE_IDX, parentDir, outputFileNamePrefix);	
				
				if (logStackTraceStatus){
					initLogFileHeader(EVENT_STACK_TRACE_LOG_FILE_IDX);								     
					createLogFile(EVENT_STACK_TRACE_LOG_FILE_IDX, parentDir, outputFileNamePrefix);					
				}
			} catch (IOException e) {
				if (Debug.on) Debug.print(ModuleName,Debug.WARNING, "Cannot open file to write traces " + e);
				logFilePW[EVENT_DETAIL_LOG_FILE_IDX] = null;
			}	
		} else {
			if (Debug.on) Debug.print(ModuleName,Debug.WARNING, "Need to set logger file name and/or directory");
			logFilePW[EVENT_DETAIL_LOG_FILE_IDX] = null;
		}
		
		if (logFilePW[EVENT_DETAIL_LOG_FILE_IDX] == null) return;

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
	/*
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
	*/
	
	/**
	 * Close the file and release any associate lock with that file 
	 * Thread-safe
	 * 
	 * @param logFileTypeIdx:			index to the log file type
	 */
	static protected void closeLogFile(int logFileTypeIdx){
		synchronized (logFileSynchObj[logFileTypeIdx]) {
			logFilePW[logFileTypeIdx].flush();
			logFilePW[logFileTypeIdx].close();
			logFilePW[logFileTypeIdx] = null;
			
			try {
				logFileBW[logFileTypeIdx].flush();
				logFileBW[logFileTypeIdx].close();
				logFileBW[logFileTypeIdx] = null;
				
				logFileFW[logFileTypeIdx].flush();
				logFileFW[logFileTypeIdx].close();
				logFileFW[logFileTypeIdx] = null;					
			} catch (Exception e){
				if (Debug.on)
					Debug.print(ModuleName, Debug.WARNING, "Cannot close stream " + logFileBW);				
			}
			
			try {
				logFileLock[logFileTypeIdx].release();
				logFileLockRAF[logFileTypeIdx].close();
			} catch (Exception e) {
				if (Debug.on)
					Debug.print(ModuleName, Debug.WARNING, "Cannot release lock associating with output file " + logFileLock[logFileTypeIdx]);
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
		closeLogFile(EVENT_DETAIL_LOG_FILE_IDX);
		closeLogFile(EVENT_RELATION_LOG_FILE_IDX);
		if (logStackTraceStatus) closeLogFile(EVENT_STACK_TRACE_LOG_FILE_IDX);
	}

    /**
     * Event is logged into file immediately through this method
     * Thread safe
     * 
     * @param event:	event	event to be logged
     * @return:			the new state of the event
     * 
     */
    static public AnalyzerObjectState logEvent(AnalyzerEvent event) {    	
    	AnalyzerObjectState objectState = null;
    	if (isActive()) {
    		synchronized (logFileSynchObj[EVENT_DETAIL_LOG_FILE_IDX]) {
    			// get the new state for this event
    			objectState = new AnalyzerObjectState(
    					event.getSelfGeneratedEventID(),
    					TraceLogger.logFileName[EVENT_DETAIL_LOG_FILE_IDX],
    					AnalyzerObjectState.START_BRANCH_STR,
    					null);
    			
    			// write the event as an log entry
    			LogEntry logentry = new LogEntry(event);
    			logentry.subIndex = numOfEntryWrittenInCurrentLogFilePart[EVENT_DETAIL_LOG_FILE_IDX];
    			logentry.print(logFilePW[EVENT_DETAIL_LOG_FILE_IDX]);
    			logFilePW[EVENT_DETAIL_LOG_FILE_IDX].flush();
    			lastAnalyzerEventLogged.put(new Long(Thread.currentThread().getId()), event);
    			
    			// increment by 1 to the total entry written
    			numOfEntryWrittenInCurrentLogFilePart[EVENT_DETAIL_LOG_FILE_IDX]++;	// subtotal
    			logFileHeader[EVENT_DETAIL_LOG_FILE_IDX].numEntryWrittenBefore++;	// total
    			
    			// write the event as an log entry
    			if (logStackTraceStatus){
    				LogEntry stackentry = new LogEntry(
    						new StackTraceWrapper(event.getSelfGeneratedEventID(),
    								Thread.currentThread().getStackTrace()));
    				stackentry.subIndex = numOfEntryWrittenInCurrentLogFilePart[EVENT_STACK_TRACE_LOG_FILE_IDX];
    				stackentry.print(logFilePW[EVENT_STACK_TRACE_LOG_FILE_IDX]);
    				logFilePW[EVENT_STACK_TRACE_LOG_FILE_IDX].flush();
    			
    				// increment by 1 to the total entry written
    				numOfEntryWrittenInCurrentLogFilePart[EVENT_STACK_TRACE_LOG_FILE_IDX]++;	// subtotal
    				logFileHeader[EVENT_STACK_TRACE_LOG_FILE_IDX].numEntryWrittenBefore++;	// total
    			}
    			
    			if (numOfEntryWrittenInCurrentLogFilePart[EVENT_DETAIL_LOG_FILE_IDX]>MAX_ENTRY_PER_PART) {
    				// file too long, cut to another file
    				closeLogFile(EVENT_DETAIL_LOG_FILE_IDX);
    				File parentDir = FileUtils.prepareDirToWrite(outputDir);
    				if (parentDir==null) System.exit(1);
    				
    				logFileHeader[EVENT_DETAIL_LOG_FILE_IDX].partIndex++;
    				numOfEntryWrittenInCurrentLogFilePart[EVENT_DETAIL_LOG_FILE_IDX]= 0;
    				try {
        				createLogFile (EVENT_DETAIL_LOG_FILE_IDX, parentDir, outputFileNamePrefix);
    				} catch (IOException e) {
    					if (Debug.on) Debug.print(ModuleName,Debug.WARNING, "Cannot open file to write traces " + e);
    					logFilePW[EVENT_DETAIL_LOG_FILE_IDX] = null;
    				}	

    				if (logStackTraceStatus){
	    				closeLogFile(EVENT_STACK_TRACE_LOG_FILE_IDX);
	    				
	    				logFileHeader[EVENT_STACK_TRACE_LOG_FILE_IDX].partIndex++;
	    				numOfEntryWrittenInCurrentLogFilePart[EVENT_STACK_TRACE_LOG_FILE_IDX]= 0;
	    				try {
	        				createLogFile (EVENT_STACK_TRACE_LOG_FILE_IDX, parentDir, outputFileNamePrefix);
	    				} catch (IOException e) {
	    					if (Debug.on) Debug.print(ModuleName,Debug.WARNING, "Cannot open file to write traces " + e);
	    					logFilePW[EVENT_STACK_TRACE_LOG_FILE_IDX] = null;
	    				}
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
     * Log an analyzer event
     * Thread-safe
     * 
     * @param protocolID				the id of the matched protocol event
     * @param analyzerEventInterface	the event to be logged
     * @param creator					the creator of the event
     * @param sender					the sender of the event
     * @param receiver					the next-hop receiver of the event
     * @param finalreceiver				the final receiver of the event
     * @param eventstatus				status defined in AnalyzerEvent.EVENTSTATUS_????
     * @param condEvent					the event condEvent that cause/trigger the analyzerEventInterface
     */
    static public AnalyzerEvent logEvent(
    		String protocolID,
    		AnalyzerEventInterface analyzerEventInterface, 
    		Object creator, 
    		Object sender, 
    		Object receiver, 
    		Object finalreceiver, 
    		int eventstatus, 
    		AnalyzerObject condEvent,
    		AnalyzerEventParameter extraParameter) {
    	if (!TraceLogger.isActive()) return null;
    	
    	if ((condEvent!=null)
    		&& (condEvent instanceof AnalyzerEventInterface)
    		&& condEvent.isObjectStateAllowed()
    		&& (condEvent.getAnalyzerObjectState()==null)){
    		// the condition is an analyzer interface that has no state yet
   			// which mean it hasn't been logged yet, so logged it now
    		TraceLogger.logEvent(null, (AnalyzerEventInterface)condEvent, 
    				null, null, null, null, AnalyzerEvent.EVENTSTATUS_AUTO_DETECT, 
    				(AnalyzerObject) null,
    				null						// no param
    				);
    		if (condEvent.getAnalyzerObjectState()==null){
    			System.out.println("WARNING: Impossible for state to be null for "+condEvent.getClass());
    		}
    	}
    	
    	if (analyzerEventInterface==null){
    		System.out.println("ERROR: analyzerEventInterface is null, please contact Nam");
    		Thread.dumpStack();
    		return null;
    	}
    	
    	AnalyzerEvent e = analyzerEventInterface.createAnalyzerEvent(
						    			creator, 
						    			sender, 
						    			receiver, 
						    			finalreceiver, 
						    			eventstatus);
    	if (e==null) return null;    	
    	e.setProtocolID(protocolID);
    	
    	if (condEvent!= null){
    		e.addDirectPreCondEvent(condEvent);
    	}
		if (extraParameter!=null){
			if (extraParameter.getName()==null){
				for (int i=0; i<extraParameter.getSubParameterCount(); i++)
					e.addEventParameter(extraParameter.getSubParameter(i));
			} else{
				e.addEventParameter(extraParameter);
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
   					e.addDirectPreCondEvent(anaobj);
   				}
   			}
    	}
    	
    	AnalyzerObjectState newState = TraceLogger.logEvent(e);
    	
    	if (e.isObjectStateAllowed()) e.setAnalyzerObjectState(newState);
    	else{
    		// e is an AnalyzerEvent so e should have state
    		System.out.println("Detecting analyzer event without state. ABORT!!!");
    		Thread.dumpStack();
    		System.exit(1);
    	}
    	return e;
    }

    /**
     * An action is done on an event due to receipt of another event (condEvent)
     * Thread-safe
     * 
     * @param protocolID				the id of the matched protocol event
     * @param analyzerEventInterface	the event to be logged
     * @param creator					the creator of the event
     * @param sender					the sender of the event
     * @param receiver					the next-hop receiver of the event
     * @param finalreceiver				the final receiver of the event
     * @param eventstatus				status defined in AnalyzerEvent.EVENTSTATUS_????
     * @param condEvents				array of the event that cause/trigger the analyzerEventInterface
     */
    static public AnalyzerEvent logEvent(
    		String protocolID, 
    		AnalyzerEventInterface analyzerEventInterface, 
    		Object creator, 
    		Object sender, 
    		Object receiver, 
    		Object finalreceiver, 
    		int eventstatus, 
    		Vector<AnalyzerObject> condEventList,
    		AnalyzerEventParameter extraParameter) {
    	if (!TraceLogger.isActive()) return null;

    	if ((condEventList!=null) && (condEventList.size()>0)){
	    	for (int i=0; i<condEventList.size(); i++) {
	    		AnalyzerObject condEvent = condEventList.get(i);
	    		if ((condEvent!=null)
		    		&& (condEvent instanceof AnalyzerEventInterface)
		    		&& condEvent.isObjectStateAllowed()
		    		&& (condEvent.getAnalyzerObjectState()==null)){
		    		// the condition is an analyzer interface that has no state yet
		   			// which mean it hasn't been logged yet, so logged it now
		    		TraceLogger.logEvent(null, (AnalyzerEventInterface)condEvent, 
		    				null, null, null, null, AnalyzerEvent.EVENTSTATUS_AUTO_DETECT, 
		    				(AnalyzerObject) null,		// no condition
		    				null						// no parameter
		    				);		    		
	    		}
	    	}
    	}
    	
    	if (analyzerEventInterface==null){
    		System.out.println("ERROR: analyzerEventInterface is null, please contact Nam");
    		Thread.dumpStack();
    		return null;
    	}
    	
    	AnalyzerEvent e = analyzerEventInterface.createAnalyzerEvent(
    			creator, 
    			sender, 
    			receiver, 
    			finalreceiver, 
    			eventstatus);
    	if (e==null) return null;
    	e.setProtocolID(protocolID);
    	
    	if ((condEventList!=null) && (condEventList.size()>0)){
	    	for (int i=0; i<condEventList.size(); i++) {
	    		if (condEventList.get(i)!=null){
		    		e.addDirectPreCondEvent(condEventList.get(i));
	    		}
	    	}
    	} 

		if (extraParameter!=null){
			if (extraParameter.getName()==null){
				for (int i=0; i<extraParameter.getSubParameterCount(); i++)
					e.addEventParameter(extraParameter.getSubParameter(i));
			} else{
				e.addEventParameter(extraParameter);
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
   					e.addDirectPreCondEvent(anaobj);
   				}
   			}
    	}
    	AnalyzerObjectState newState = TraceLogger.logEvent(e);
    	if (e.isObjectStateAllowed()) e.setAnalyzerObjectState(newState);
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
    		synchronized (logFileSynchObj[EVENT_RELATION_LOG_FILE_IDX]) {
    			LogEntry logentry = new LogEntry(new RelationObject(vmidstr));
    			logentry.subIndex = numOfEntryWrittenInCurrentLogFilePart[EVENT_RELATION_LOG_FILE_IDX];
    			logentry.print(logFilePW[EVENT_RELATION_LOG_FILE_IDX]);
    			logFilePW[EVENT_RELATION_LOG_FILE_IDX].flush();
    			
    			numOfEntryWrittenInCurrentLogFilePart[EVENT_RELATION_LOG_FILE_IDX]++;	// subtotal
    			logFileHeader[EVENT_RELATION_LOG_FILE_IDX].numEntryWrittenBefore++;	// total
    			if (numOfEntryWrittenInCurrentLogFilePart[EVENT_RELATION_LOG_FILE_IDX]>MAX_ENTRY_PER_PART) {
    				// file too long
    				closeLogFile(EVENT_RELATION_LOG_FILE_IDX);
    				File parentDir = FileUtils.prepareDirToWrite(outputDir);
    				if (parentDir==null) System.exit(1);
    				
    				logFileHeader[EVENT_RELATION_LOG_FILE_IDX].partIndex++;
    				numOfEntryWrittenInCurrentLogFilePart[EVENT_RELATION_LOG_FILE_IDX] = 0;
    				try {
	    				createLogFile(EVENT_RELATION_LOG_FILE_IDX, parentDir, outputFileNamePrefix);
    				} catch (IOException e) {
    					if (Debug.on) Debug.print(ModuleName,Debug.WARNING, "Cannot open file to write traces " + e);
    					logFilePW[EVENT_RELATION_LOG_FILE_IDX] = null;
    				}	
    			}	// if
        	}	// sync
    	}	// if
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
    
	//**************************************************************************
    //************************** READ ******************************************
	//**************************************************************************

	
	/**
	 * Verify a file is readable
	 * 
	 * @param pathDir:					the directory to the file
	 * @param filename:					the filename
	 * @param createDirIfNotExisted:	if true: create the file if file doesn't exist
	 * @return:							the File structure representing the file
	 */
	static public File verifyFileToRead(String pathDir, String filename, boolean createDirIfNotExisted){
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
	 * @param pathDir
	 *            must be valid and not null
	 * @return Called by LogViewerFrame
	 */
	static public boolean loadAllLogDescriptorInDirectory(
			LogDescriptorList ldl, 
			File pathDir,
			boolean isParseFirstLastTraceObject,
			boolean includesubdir) {
		if ((pathDir == null) || !pathDir.isDirectory() || !pathDir.canRead())
			return false;
		getAllLogDescriptor(ldl, pathDir, isParseFirstLastTraceObject, includesubdir);
		if (ldl.getLogCount() <= 0)
			return false;
		return true;
	}
	
	static public void getAllLogDescriptor(
			LogDescriptorList lds,
			File pathDir,
			boolean isParseFirstLastTraceObject,
			boolean includesubdir) {
		
		if ((pathDir == null) || !pathDir.isDirectory() || !pathDir.canRead())	return;
		for (File f : pathDir.listFiles()) {
			if (f.isDirectory()) {
				// if check sub dir, recursively called
				if (includesubdir) getAllLogDescriptor(lds, f, isParseFirstLastTraceObject, includesubdir);
			} else {
				if (f.getName().endsWith(TraceLogger.logFileExtension[TraceLogger.EVENT_DETAIL_LOG_FILE_IDX])) {
					LogFragmentDescriptor lfd = lds.createNewLogFragmentDescriptor();
					if (loadLogFileStatus(lfd, f, isParseFirstLastTraceObject))	lds.addFragment(lfd);
				}	// if trace file
			} // else (not directory)
		} // for
		
	}
	
    
	/**
	 * Load the log file (trace/rel file) status and store in the fragment descriptor
	 * 
	 * @param lfd:			the log file status will be store in here
	 * @param logFile:		the log file
	 * @param isParseFirstLastTraceObject
	 * @return
	 */
	static public boolean loadLogFileStatus(
			LogFragmentDescriptor lfd,
			File logFile,
			boolean isParseFirstLastTraceObject) {
		if (logFile==null) return false;
		BufferedReader inputLogFile = lfd.getHeaderFile(logFile);
		
		if (inputLogFile == null) {
			return false;
		}
		LogEntry logEntry = lfd.createDefaultLogEntry();
		if (logEntry == null) {
			if (Debug.on)
				Debug.print(Debug.WARNING, "Invalid log file "
						+ logFile.getPath());
			return false;
		}
		// get info of the first entry
		if (!TraceLogger.getNextLogEntry(inputLogFile, logEntry,
				isParseFirstLastTraceObject))
			return false;
		lfd.startEntryIndex = logEntry.subIndex;
		if (lfd.startEntryIndex < 0) return false;
		if (isParseFirstLastTraceObject)
			lfd.setFirstEntry(logEntry.getLogEntryObject());
		
		// get info of the last entry
		logEntry = lfd.createDefaultLogEntry();
		if (!TraceLogger.getLastLogEntry(logFile, logEntry,
				isParseFirstLastTraceObject))
			return false;
		lfd.endEntryIndex = logEntry.subIndex;
		if (lfd.endEntryIndex < 0) return false;
		if (isParseFirstLastTraceObject)
			lfd.setLastEntry(logEntry.getLogEntryObject());
		lfd.setDescriptorID(getVMIDFromFileName(lfd.fileName));
		return true;
	}

	/**
	 * Parse entries from a log file starting from a certain index
	 * and stored the processed entries in myLog
	 * 
	 * @param logFile:
	 *            MUST be a valid log file
	 * @param startEntry:
	 *            starting entry to read
	 * @param myLog:
	 *            contain all the processed entries
	 * @param lfd:
	 *            contain the processed entries
	 * @param maxNumEntryToRead:
	 *            maximum number of entry to read (-1: no limit)
	 * 
	 * If no entry is found/satisfied, return false
	 * Otherwise return the entries in lfd
	 */
	public static boolean parseFile(File logFile, long startEntry,
			LogProcessor myLog, LogFragmentDescriptor lfd, long maxNumEntryToRead) {
		try {
			lfd.endEntryIndex = -1;
			lfd.startEntryIndex = -1;
			BufferedReader inputLogFile = lfd.getHeaderFile(logFile);
			if (startEntry == 0) {
				if (lfd.headerFile == null) {
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING,
								"Error when parsing header file "
										+ logFile.getName());
					inputLogFile.close();
					return false;
				}
			}
			EnhancedAnalyzerEventList enhancedEventList = new EnhancedAnalyzerEventList();
			String line;
			for (line = inputLogFile.readLine(); line != null; line = inputLogFile.readLine()) {
				// get the entry info
				// LogEntry logEntry = new LogEntry(new PanoplyAnalyzerEvent());
				LogEntry logEntry = lfd.createDefaultLogEntry();
				// if (!getLogEntry(line, logEntry, true, myLog.getAnalyzerObjectMap())) {
				if (!logEntry.parse(line, true, myLog.getAnalyzerObjectMap())){
					if (Debug.on){
						Debug.print(ModuleName, Debug.WARNING,
								"Error at readfile in " + line);
						System.out.println(ModuleName + "Error at readfile in " + line);
					}
					inputLogFile.close();
					return false;
				}
				// only process entry starting from startEntry
				if (logEntry.subIndex >= startEntry) {
					if (lfd.startEntryIndex == -1)
						lfd.startEntryIndex = logEntry.subIndex;
					myLog.addLogEntry(logEntry, enhancedEventList);
					lfd.endEntryIndex = logEntry.subIndex;
					if ((maxNumEntryToRead >= 0)
							&& (lfd.endEntryIndex - lfd.startEntryIndex > maxNumEntryToRead))
						break;
				}
			}
			lfd.setUserContent(enhancedEventList);
			inputLogFile.close();
			return true;
		} catch (IOException e) {
			return false;
		}
	}

	
	/**
	 * Get next trace entry in the file
	 * Trace entry includes all info about that trace (trace entry index) and the real traceObject
	 * @param inputLogFile
	 * 		PRE: inputLogFile only contains trace entry (no header file)
	 * 		(must call getHeaderFile method to skip header if Header existed prior to calling this method)
	 * @param traceEntry:		its content will be loaded
	 * @param parseLogObject: 	whether to parse the real log object
	 * @return:
	 * 		true: no error; false otherwise
	 * 		traceEntry.subIndex == -1 if no entry (blank file)
	 */
	public static boolean getNextLogEntry(BufferedReader inputLogFile, LogEntry logEntry, boolean parseLogObject){
		try {
			String line;
			logEntry.index = -1;
			logEntry.subIndex = -1;
			line = inputLogFile.readLine();
			// return getLogEntry(line, logEntry, parseTraceObject, null);
			return logEntry.parse(line, parseLogObject, null);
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
	 * @param traceEntry:			its content will be loaded
	 * @param parseLogObject: 		whether to parse the traceObject
	 * @return:
	 * 		true: no error; false otherwise
	 * 		traceEntry.subIndex == -1 if no entry (blank file)
	 */
	public static boolean getLastLogEntry(BufferedReader inputLogFile, LogEntry logEntry, 
			boolean parseLogObject){
		try {
			String line;
			String lastline = null;
			logEntry.index = -1;
			logEntry.subIndex = -1;
			for (line = inputLogFile.readLine(); line != null; line = inputLogFile.readLine()) {
				lastline = line;
			}
			// return getLogEntry(lastline, logEntry, parseTraceObject, null);
			return logEntry.parse(lastline, parseLogObject, null);
		} catch (IOException e) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "Error when reading last trace entry "+ e);
			return false;
		}
	}


	/**
	 * Find the stack trace corresponds to an event SID from the StackTraceLog file
	 * 
	 * @param logFile:		the stack trace log file containing all the stack traces
	 * @param sid:			Self generated ID of the event to look for
	 * @return:				the stack trace wrapper if found.  Null otherwise
	 */
	protected static StackTraceWrapper findStackTraceBySID(File logFile, String sid) {
		try {
			LogFragmentDescriptor lfd = new LogFragmentDescriptor();			
				
			// get the file header
			BufferedReader inputLogFile = lfd.getHeaderFile(logFile);			
			if (lfd.headerFile == null) {
				if (Debug.on)
					Debug.print(ModuleName, Debug.WARNING,
								"Error when parsing header file "
										+ logFile.getName());
				if (inputLogFile!=null) inputLogFile.close();
				return null;
			}
			
			String line = null;
			LogEntry logEntry = LogEntry.createStackTraceLogEntry();
			StackTraceWrapper stacktracewrap =  (StackTraceWrapper) logEntry.getLogEntryObject();
			for (line = inputLogFile.readLine(); line != null; line = inputLogFile.readLine()) {
				stacktracewrap.reset();
				// get the entry info
				if (!logEntry.parse(line, true, null)){
					if (Debug.on)
						Debug.print(ModuleName, Debug.WARNING,
								"Error at readfile in " + line);
					inputLogFile.close();
					return null;
				} else{
					if (stacktracewrap.isSIDMatched(sid)) return stacktracewrap;
				}
			}
			inputLogFile.close();
			return null;
		} catch (IOException e) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING,
						"Error when parsing stack trace file " + logFile + " " + e);
			return null;
		}
	}
	

	/**
	 * Find the stack trace corresponds to an event from the StackTraceLog file
	 * 
	 * @param anaevent:		the event
	 * @return:				the stack trace, or null if not found
	 */
	public static StackTraceWrapper findStackTraceForEvent(AnalyzerEvent anaevent){
		if (anaevent==null){
			return null;
		}
		LogFragmentDescriptor lfd = anaevent.getLogFragmentDescriptor();
		// fix the filename
		String oldfilename = lfd.fileName;
		int i = oldfilename.lastIndexOf(logFileExtension[EVENT_DETAIL_LOG_FILE_IDX]);
		String newfilename = oldfilename.substring(0, i) + logFileExtension[EVENT_STACK_TRACE_LOG_FILE_IDX];
		
		File stacklogfile = new File(lfd.dirName, newfilename);
		System.out.println("Look for " + stacklogfile);
		return findStackTraceBySID(stacklogfile, anaevent.getSelfGeneratedEventID());
	}
    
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
	
	public static void removeFile(String path, String filename, String markerFileName){
		if (path==null) return;
		
		if (TraceLogger.isLogFileOwner(EVENT_DETAIL_LOG_FILE_IDX, filename) 
				|| TraceLogger.isLogFileOwner(EVENT_RELATION_LOG_FILE_IDX, filename)
				|| TraceLogger.isLogFileOwner(EVENT_STACK_TRACE_LOG_FILE_IDX, filename)) {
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
