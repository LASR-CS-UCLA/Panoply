package analyzer.log;

import analyzer.event.*;
import analyzer.object.AnalyzerObject;

import java.io.*;
import java.util.*;
import panoply.utils.debug.Debug;
import analyzer.*;

/**
 * @author Nam Nguyen
 * 
 * Each log file (event/relation) constructed from multiple LogEntry.  Each LogEntry will be
 * on a single line
 * 
 * Each LogEntry constructed from:
 * 		index
 * 		LogEntryObject
 *
 */
public class LogEntry {
	public static String ModuleName = "LogEntry";
	public static final String LOG_ENTRY_INFO_END_TAG = "~~";
	public static final String LOG_ENTRY_SEPERATOR_TOKEN = "^";
	public static final String SUB_INDEX_TAG = "subindex";
	
	public long subIndex = -1;
	public long index = -1;
	LogEntryObject logEntryObject = null;
	
	
	public LogEntry(){
	}
	
	public LogEntry(LogEntryObject obj){
		setLogEntryObject(obj);
	}
	
	public LogEntryObject getLogEntryObject() {
		return logEntryObject;
	}
	
	public void setLogEntryObject(LogEntryObject obj){
		logEntryObject = obj;
	}
	
	public void printHeader(PrintWriter outFile){
		outFile.print(SUB_INDEX_TAG);
		outFile.print(LOG_ENTRY_SEPERATOR_TOKEN);
		outFile.print(subIndex);
		outFile.print(LOG_ENTRY_SEPERATOR_TOKEN);
		outFile.print(LOG_ENTRY_INFO_END_TAG);		
	}
	
	public void print(PrintWriter outFile){
		printHeader(outFile);
		logEntryObject.print(outFile);
		outFile.println();
	}
	
	/**
	 * Parse a log entry from a line and add new analyzer object to analyzerobjmap if
	 * detected (logentryobject is not reseted before parsing)
	 * 
	 * @param line:					the line contains the log entry
	 * @param parseLogObject:		whether to parse the real log object (event, stack trace)
	 * @param analyzerobjmap:		the map to add the new analyzer object into (can be null)
	 * @return:						true if parse successful
	 */
	public boolean parse(String line, boolean parseLogObject,
			HashMap<String,AnalyzerObject> analyzerobjmap){
		index = -1;
		subIndex = -1;
		if (line==null) return true;
		int index = line.indexOf(LOG_ENTRY_INFO_END_TAG);
		if (index<=0) return false;
		String infostr = line.substring(0, index);
		String objstr = line.substring(index+LOG_ENTRY_INFO_END_TAG.length());
		if (!parseInfo(infostr)) { 
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING, "parseInfo error");
			return false;
		}
		
		// get real object
		if (parseLogObject) {
			if (logEntryObject==null) {
				if (Debug.on)
					Debug.print(ModuleName, Debug.WARNING, "logEntryObject is null");
				return false;					
			}
			return logEntryObject.parse(objstr, analyzerobjmap);
		}
		return true;
	}
	
	public boolean parseInfo(String info){
		if (info==null) return false;
		StringTokenizer st = new StringTokenizer(info, LOG_ENTRY_SEPERATOR_TOKEN);
		while (st.hasMoreTokens()) {
			String entry = st.nextToken();
			try {
				if (SUB_INDEX_TAG.equals(entry)){
					subIndex = AnalyzerEvent.parseLong(st);
				}
			} catch (Exception e){
				if (Debug.on) 
					Debug.print(ModuleName, Debug.WARNING, "Parse log entry info error "+e+" for "+info);
				return false;			
			}
		}	// while
		return true;
	}

	/**
	 * Create a default LogEntry object contain an empty StackTraceWrapper 
	 * object as the LogEntryObject
	 * 
	 * @return:		the newly created log entry
	 */
	public static LogEntry createStackTraceLogEntry() {
		StackTraceWrapper stacktrace = new StackTraceWrapper(null, null);
		return new LogEntry(stacktrace);
	}
}
