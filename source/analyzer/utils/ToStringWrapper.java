package analyzer.utils;

/**
 * 
 * @author Nam Nguyen
 * 
 * String representation of an object.
 * Mainly to display multiple component of an object in a multi-column list
 *
 */

public class ToStringWrapper {
	String[] toStringResultList;
	Object actualObject;
	
	public ToStringWrapper(String tostrresult, Object actualobject){
		toStringResultList = new String[1];
		toStringResultList[0] = tostrresult;
		actualObject = actualobject;
	}
	
	public ToStringWrapper(String[] tostrresultlist, Object actualobject){
		toStringResultList = tostrresultlist;
		actualObject = actualobject;
	}
	
	public String toString(){
		return toStringResultList[0];
	}
	
	public String toString(int index){
		return toStringResultList[index];
	}
	
	public Object getActualObject(){
		return actualObject;
	}
}
