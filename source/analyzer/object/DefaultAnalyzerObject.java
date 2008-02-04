package analyzer.object;

import java.io.*;

/**
 * @author Nam Nguyen
 * 
 * A default object that implements AnalyzerObject
 * By default, it will be set to stateless 
 *
 */
public class DefaultAnalyzerObject implements AnalyzerObject, Serializable{	
	protected String uniqueIDString = null;
	protected AnalyzerObjectType objectType = null;
	
    // this analyzerObjectState helps the analyzer differentiate and establish order on
    // the state, sequence and action happened to the event
    // For example: 
    // A preparing to send event E to B: counter=1
    // B receiving E: counter = 2
    // event E with counter=2 is happended right after and caused by event E with counter=1
    // Watch out for loop
    AnalyzerObjectState analyzerObjectState = null;
    boolean allowObjectState = false;
    String analyzerObjectAttribute = null;
	
	public DefaultAnalyzerObject(){
		uniqueIDString = (new java.rmi.dgc.VMID()).toString();
		// objectType = new AnalyzerObjectType(this.getClass().getCanonicalName());
		objectType = null;
		analyzerObjectState = null;
		allowObjectState = false;
	}
	
	public DefaultAnalyzerObject(String id, AnalyzerObjectType type){
		uniqueIDString = id;
		objectType = type;
		analyzerObjectState = null;
		allowObjectState = false;
	}
	
	public DefaultAnalyzerObject(String stringObject){
		uniqueIDString = stringObject;
		if (stringObject!=null){
			objectType = new AnalyzerObjectType(stringObject.getClass().getCanonicalName());
		} else objectType = null;
		analyzerObjectState = null;
		allowObjectState = false;
	}
	
	public DefaultAnalyzerObject(Class classObject){
		if (classObject==null) {
			uniqueIDString = null;		
			objectType = null;
		} else {
			uniqueIDString = classObject.getCanonicalName();
			objectType = new AnalyzerObjectType(classObject.getCanonicalName());			
		}
		analyzerObjectState = null;
		allowObjectState = false;
	}
	
	/**
	 * @param id
	 */
	public void setAnalyzerObjectID(String id){
		uniqueIDString = id;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectID()
	 */
	public String getAnalyzerObjectID(){
		return uniqueIDString;
	}
	
	/**
	 * @param type
	 */
	public void setAnalyzerObjectType(AnalyzerObjectType type){
		objectType = type;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectType()
	 */
	public AnalyzerObjectType getAnalyzerObjectType(){
		if (objectType==null) {
			setAnalyzerObjectType(new AnalyzerObjectType(this.getClass().getCanonicalName()));
		}
		return objectType;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAttribute()
	 */
	public String getAnalyzerObjectAttribute(){
		return analyzerObjectAttribute;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAttribute(java.lang.String)
	 */
	public void setAnalyzerObjectAttribute(String newattr){
		analyzerObjectAttribute = newattr;
	}
	
	public void setObjectStateAllowed(boolean allowobjectstate){
		allowObjectState = allowobjectstate;
	}

	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#isObjectStateAllowed()
	 */
	public boolean isObjectStateAllowed(){
		// TODO Auto-generated method stub
		return allowObjectState;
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
		if (allowObjectState) return analyzerObjectState;
		else return null;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAnalyzerObjectState(analyzer.AnalyzerObjectState)
	 * 
	 * not used since this wrapper event normally used one so no need state
	 * 
	 */
	public void setAnalyzerObjectState(AnalyzerObjectState newState){
		if (allowObjectState){
			analyzerObjectState = newState;
		} else {
			System.out.println("ERROR ***: Attempting to set state on a stateless object "+this);
			new Throwable().printStackTrace();
		}
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getDisplayTitle()
	 */
	public String getDisplayTitle(){
		return uniqueIDString;
	}
	
	public static boolean subMatch(AnalyzerObject obj1, AnalyzerObject obj2){
		if (obj1==null) return true;
		if (obj2==null) return false;
		
		String id1 = obj1.getAnalyzerObjectID();
		if (id1!=null){
			//System.out.println(id1);
			//System.out.println(obj2.getAnalyzerObjectID());
			if (!id1.equals(obj2.getAnalyzerObjectID())) return false;
			//else System.out.println("MAtchhhhhhhhhh");
		}
		
		AnalyzerObjectType typ1 = obj1.getAnalyzerObjectType();
		if (typ1!=null){
			if (!typ1.equals(obj2.getAnalyzerObjectType())) return false;
		}
		
		return true;
	}
}
