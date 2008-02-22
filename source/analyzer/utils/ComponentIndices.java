package analyzer.utils;

public class ComponentIndices {
	Object componentID;		// predefined constant in AnalyzerEvent
	Object value = null;
	
	public ComponentIndices (int idx, Object val){
		//index = idx;
		value = val;
	}
	public ComponentIndices (int idx){
		//index = idx;
	}
	
	public void setValue(Object val){
		value = val;
	}
	
	/**
	 * @return the value of this component
	 */
	public Object getValue(){
		return value;
	}
	
	
	/**
	 * @return the index of this component
	 */
	/*
	public int getIndex(){
		// return index;
	}
	*/
}
