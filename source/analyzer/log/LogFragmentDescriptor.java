package analyzer.log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.Serializable;
import java.util.Date;

import analyzer.event.AnalyzerEvent;
import analyzer.log.io.HeaderFile;
import analyzer.log.io.TraceLogger;
import analyzer.utils.AttributeList;

/**
 * @author Nam Nguyen
 * 
 * Simple descriptor of a fragment log file used for Log Collector/Provider
 * Can be used for both relation/event
 *
 */
public class LogFragmentDescriptor implements Serializable{

	/**
	 * 
	 */
	private static final long serialVersionUID = 6296605051123082316L;
	Object userContent = null;		// content of this fragment, optional, can be raw or processed events
	
	
	public String dirName = null;
	public String fileName = null;
	
	public long startEntryIndex = 0;
	public long endEntryIndex = 0;
	
	
	public long timestampsOfLastCheck = 0;	// used by log collector/provider
	public long maxNumEntryToTransfer = 0;	// set by log collector to inform provider how much it can send back the content
	public HeaderFile headerFile = null;
	protected String fileTag = null;
	private LogEntryObject firstEntry = null;
	private LogEntryObject lastEntry = null;
	private String descriptorID = null;		// the ID of the descriptor containing this fragment


	/**
	 * Get the descriptor ID that this fragment belongs to
	 * @return
	 */
	public String getDescriptorID() {
		return descriptorID;
	}

	/**
	 * Set the descriptor ID that this fragment belongs to
	 * @param theid
	 */
	public void setDescriptorID(String theid) {
		descriptorID = theid;
	}

	public String getFileTag(){
		return fileTag;
	}
	
	public boolean isTraceFile() {
		return isTraceFile(fileName);
	}
	
	public boolean isRelFile() {
		return isRelFile(fileName);
	}
	
	public static boolean isTraceFile(String filename){
		return ((filename!=null) && 
				(filename.lastIndexOf(TraceLogger.logFileExtension[TraceLogger.EVENT_DETAIL_LOG_FILE_IDX])>=0));
	}
	
	public static boolean isRelFile(String filename) {
		return ((filename!=null) &&
				(filename.lastIndexOf(TraceLogger.logFileExtension[TraceLogger.EVENT_RELATION_LOG_FILE_IDX])>=0));
	}
	
	public void setUserContent(Object usercontent){
		userContent = usercontent;
	}
	
	public Object getUserContent(){
		return userContent;
	}

	public BufferedReader getHeaderFile(File logFile) {
		try {		
			BufferedReader inputLogFileReader = new BufferedReader(new FileReader(
					logFile));
			headerFile = HeaderFile.getHeaderFile(inputLogFileReader);
			if (headerFile == null) {
				return null;
			}
			dirName = logFile.getParent();
			fileName = logFile.getName();
			AttributeList attrlst = headerFile.findAttribute(TraceLogger.HEADER_TAG_NAME);
			if ((attrlst!=null) && (attrlst.size()>1)) fileTag = attrlst.get(1);
			return inputLogFileReader;
		} catch (Exception e) {
			System.out.println(e);
			return null;
		}
	}

	public long getEntryCount() {
		if ((startEntryIndex == -1) || (endEntryIndex == -1))
			return 0;
		return endEntryIndex - startEntryIndex + 1;
	}

	public void setFirstEntry(LogEntryObject entry) {
		firstEntry = entry;
	}

	public void setLastEntry(LogEntryObject entry) {
		lastEntry = entry;
	}

	public LogEntryObject getFirstEntry() {
		return firstEntry;
	}

	public LogEntryObject getLastEntry() {
		return lastEntry;
	}

	public long getFirstEntryTimestamp() {
		if (firstEntry == null)
			return -1;
		else
			return firstEntry.getTimestamps();
	}

	public long getLastEntryTimestamp() {
		if (lastEntry == null)
			return -1;
		else
			return lastEntry.getTimestamps();
	}

	public String getFirstEntryTimestampString() {
		long ts = getFirstEntryTimestamp();
		if (ts <= 0)
			return null;
		else
			return (new Date(ts)).toString();
	}

	public String getLastEntryTimestampString() {
		long ts = getLastEntryTimestamp();
		if (ts <= 0)
			return null;
		else
			return (new Date(ts)).toString();
	}
	
	/**
	 * Create a new instance of AnalyzerEvent.  Should be
	 * overidden by subclass to create specific instance (such as PanoplyAnalyzerEvent) 
	 * @return
	 */
	public AnalyzerEvent createAnalyzerEvent(){
		return new AnalyzerEvent();
	}
	
	/**
	 * Create a default LogEntry object contain an empty LogEntryObject (use to parse file)
	 * The type of LogEntryObject in the newly created LogEntry is the same as
	 * the type of LogEntryObject contains in this logfragmentdescriptor
	 * 
	 * @return:		the newly created log entry
	 */
	public LogEntry createDefaultLogEntry() {
		if (isTraceFile()){
			AnalyzerEvent event = createAnalyzerEvent();
			event.setLogFragmentDescriptor(this);
			return new LogEntry(event);
		} else if (isRelFile()) return new LogEntry(new RelationObject());
		else return null;
	}
}
