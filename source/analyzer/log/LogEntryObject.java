package analyzer.log;

import java.io.PrintWriter;
import java.util.HashMap;
import analyzer.object.AnalyzerObject;

/**
 * @author Nam Nguyen
 * 
 * LogEntryObject is inside a LogEntry of a log file
 * All log object (event/relation) should implements this interface
 * Sub-class: AnalyzerEvent, RelationObject
 *
 */
public interface LogEntryObject {
	/**
	 * Reset all attributes.  Should use it before calling the parse method
	 */
	public void reset();
	
	/** 
	 * Parse a LogEntryObject from a line and store the info to this class, 
	 * also add new analyzer object to analyzerobjmap if detected
	 * (NOTE: the content may not be reseted automatically before parsing
	 * so make sure to call reset() before calling parse() )
	 * 
	 * @param line:				String contain the object
	 * @param analyzerobjmap:	Map of all analyzer object, new object will be added to this map (can be null)
	 * @return:					true if no error
	 */
	public boolean parse(String line, HashMap<String,AnalyzerObject> analyzerobjmap);
	
	
	/**
	 * Output content of the object into a writer
	 * @param writer
	 */
	public void print (PrintWriter writer); 
	public long getTimestamps();
}
