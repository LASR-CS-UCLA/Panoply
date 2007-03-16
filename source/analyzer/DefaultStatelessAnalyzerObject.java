package analyzer;

/**
 * @author Nam Nguyen
 * 
 * Stateless default analyzer object.  No state is recorded/stored so
 * don't attempt to get a state on object of this type
 *
 */
public class DefaultStatelessAnalyzerObject implements AnalyzerObject {
	
	String uniqueIDString = null;
	AnalyzerObjectType objectType = null;
	
	public DefaultStatelessAnalyzerObject(){
		uniqueIDString = (new java.rmi.dgc.VMID()).toString();
		objectType = new AnalyzerObjectType(this.getClass().getCanonicalName());
	}
	
	public DefaultStatelessAnalyzerObject(String id, AnalyzerObjectType type){
		uniqueIDString = id;
		objectType = type;
	}
	
	public DefaultStatelessAnalyzerObject(String stringObject){
		uniqueIDString = stringObject;
		if (stringObject!=null){
			objectType = new AnalyzerObjectType(stringObject.getClass().getCanonicalName());
		} else objectType = null;
	}
	
	public DefaultStatelessAnalyzerObject(Class classObject){
		if (classObject==null) {
			uniqueIDString = null;		
			objectType = null;
		} else {
			uniqueIDString = classObject.getCanonicalName();
			objectType = new AnalyzerObjectType(classObject.getCanonicalName());			
		}
	}
	
	public void setAnalyzerObjectID(String id){
		uniqueIDString = id;
	}
	
	public String getAnalyzerObjectID(){
		return uniqueIDString;
	}
	
	public void setAnalyzerObjectType(AnalyzerObjectType type){
		objectType = type;
	}
	
	public AnalyzerObjectType getAnalyzerObjectType(){
		return objectType;
	}
	
	/*
	 * (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectState()
	 * implement AnalyzerObject
	 * 
	 * not used since this wrapper event normally used one so no need state
	 * 
	 */
	public AnalyzerObjectState getAnalyzerObjectState(){
		return null;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAnalyzerObjectState(analyzer.AnalyzerObjectState)
	 * 
	 * not used since this wrapper event normally used one so no need state
	 * 
	 */
	public void setAnalyzerObjectState(AnalyzerObjectState newState){
		return;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getDisplayTitle()
	 */
	public String getDisplayTitle(){
		return uniqueIDString;
	}
	
	public final static AnalyzerObject createAnalyzerObject(Object obj){
		if (obj==null) return null;
		if (obj instanceof AnalyzerObject) return (AnalyzerObject) obj;
		return new DefaultStatelessAnalyzerObject(obj.toString(), new AnalyzerObjectType(obj.getClass().getCanonicalName()));
	}
}
