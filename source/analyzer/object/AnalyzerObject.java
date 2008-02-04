package analyzer.object;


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
	
	/**
	 * Whether this object have state property.  
	 * If an object state is not allowed, getAnalyzerObjectState() and 
	 * setAnalyzerObjectState(AnalyzerObjectState newstate) should not be called
	 * 
	 * Note that an object can have containObjectState=true and objectstate=null
	 * 
	 * @return
	 */
	public boolean isObjectStateAllowed();
	
	public AnalyzerObjectState getAnalyzerObjectState();
	public void setAnalyzerObjectState(AnalyzerObjectState newstate);
	public String getDisplayTitle();
	
	public String getAnalyzerObjectAttribute();
	public void setAnalyzerObjectAttribute(String attribute);
}
