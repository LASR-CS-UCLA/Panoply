package analyzer;


/**
 * @author Nam Nguyen
 * 
 * All object to be logged to the log file need to implement this
 * interface for the analyzer to get the ID, the type, the state
 *
 */
public interface AnalyzerObject {
	public String getAnalyzerObjectID();
	public AnalyzerObjectType getAnalyzerObjectType();
	public AnalyzerObjectState getAnalyzerObjectState();
	public void setAnalyzerObjectState(AnalyzerObjectState newstate);
	public String getDisplayTitle();
}
