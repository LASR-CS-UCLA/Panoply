package analyzer.log;

import java.io.PrintWriter;
import java.util.HashMap;
import analyzer.AnalyzerObject;

/**
 * @author Nam Nguyen
 * 
 * LogEntryObject is inside a LogEntry of a log file
 * All log object (event/relation) should implements this interface
 * Sub-class: AnalyzerEvent, RelationObject
 *
 */
public interface LogEntryObject {
	public boolean parse(String line, HashMap<String,AnalyzerObject> analyzerobjmap);
	public void print (PrintWriter writer); 
	public long getTimestamps();
}
