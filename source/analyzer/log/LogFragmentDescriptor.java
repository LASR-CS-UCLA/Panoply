package analyzer.log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.Serializable;
import analyzer.log.io.HeaderFile;
import analyzer.log.io.TraceLogger;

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
			return inputLogFileReader;
		} catch (Exception e) {
			System.out.println(e);
			return null;
		}
	}
}
