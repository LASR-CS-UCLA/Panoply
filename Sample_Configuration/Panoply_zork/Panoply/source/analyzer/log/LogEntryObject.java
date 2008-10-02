package analyzer.log;

import java.io.PrintWriter;

/**
 * @author Nam Nguyen
 * 
 * LogEntryObject is inside a LogEntry of a log file
 * All log object (event/relation) should implements this interface
 * Sub-class: AnalyzerEvent, RelationObject
 *
 */
public interface LogEntryObject {
	public boolean parse(String line);
	public void print (PrintWriter writer); 
	public long getTimestamps();
}
