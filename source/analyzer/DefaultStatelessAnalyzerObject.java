package analyzer;

/**
 * @author Nam Nguyen
 * 
 * Stateless default analyzer object.  No state is recorded/stored so
 * don't attempt to get a state on object of this type
 *
 */
public class DefaultStatelessAnalyzerObject implements AnalyzerObject {
	
	protected String uniqueIDString = null;
	protected AnalyzerObjectType objectType = null;
	
	public DefaultStatelessAnalyzerObject(){
		uniqueIDString = (new java.rmi.dgc.VMID()).toString();
		// objectType = new AnalyzerObjectType(this.getClass().getCanonicalName());
		objectType = null;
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
		if (objectType==null) {
			setAnalyzerObjectType(new AnalyzerObjectType(this.getClass().getCanonicalName()));
		}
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
