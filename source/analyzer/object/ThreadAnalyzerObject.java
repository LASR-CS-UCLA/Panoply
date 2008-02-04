package analyzer.object;

/**
 * @author Nam Nguyen
 *
 * A thread class that implements the analyzerobject
 * Stateless
 * 
 */
public class ThreadAnalyzerObject extends Thread implements AnalyzerObject{
	protected String uniqueIDString = (new java.rmi.dgc.VMID()).toString();
	protected AnalyzerObjectType objectType = new AnalyzerObjectType(this.getClass().getCanonicalName());
	
    String analyzerObjectAttribute = null;

    public ThreadAnalyzerObject(String name){
    	super(name);
    }
    
	public String getAnalyzerObjectAttribute() {
		return analyzerObjectAttribute;
	}

	public String getAnalyzerObjectID() {
		return uniqueIDString;
	}

	public AnalyzerObjectState getAnalyzerObjectState() {
		return null;
	}

	public AnalyzerObjectType getAnalyzerObjectType() {
		return objectType;
	}

	public String getDisplayTitle() {
		return uniqueIDString;
	}

	public boolean isObjectStateAllowed() {
		return false;
	}

	public void setAnalyzerObjectAttribute(String attribute) {
		analyzerObjectAttribute = attribute;		
	}

	public void setAnalyzerObjectState(AnalyzerObjectState newstate) {
	}
}
