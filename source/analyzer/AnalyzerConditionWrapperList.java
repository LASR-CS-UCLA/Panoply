package analyzer;

import java.util.Vector;

import analyzer.event.AnalyzerEvent;
import analyzer.object.AnalyzerConditionWrapperObject;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerPreConditionWrapperObject;

public class AnalyzerConditionWrapperList {
	Vector<AnalyzerConditionWrapperObject> conditionWrapperObjectVector = new Vector<AnalyzerConditionWrapperObject>();
	
	public AnalyzerConditionWrapperList(){
		
	}
	
	public AnalyzerConditionWrapperObject get(int index){
		return conditionWrapperObjectVector.get(index);
	}
	
	/**
	 * This method does NOT check for duplicate
	 */
	public void addWithoutCheck(AnalyzerConditionWrapperObject condwrapperobj){
		conditionWrapperObjectVector.add(condwrapperobj);
	}
	
	/**
	 * This method does check for duplicate
	 */
	public boolean add(AnalyzerConditionWrapperObject condwrapperobj){
		if (condwrapperobj==null) return false;
		if (conditionWrapperObjectVector.contains(condwrapperobj)) return false;
		conditionWrapperObjectVector.add(condwrapperobj);
		return true;
	}
	
	/**
	 * Add an anaevent as a precondition.  This will auto-create a wrapper for anaevent
	 * and check if event is added before.
	 * 
	 * @param anaevent:		analyzerevent
	 * @return:				true = ok
	 */
	public boolean addAsPreCond(AnalyzerEvent anaevent){
		if (anaevent==null) return false;
		if (findCondition(anaevent)==null){
			// not existed yet, ok to add
			AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(anaevent);
			addWithoutCheck(precondwrapper);
			return true;
		} else return false;
	}
	
	/**
	 * Add all condition wrapper objects from another list
	 * 
	 */
	public void add(AnalyzerConditionWrapperList condwrapperlst){		
		for (int i=0; i<condwrapperlst.size(); i++){
			AnalyzerConditionWrapperObject condwrapper = condwrapperlst.get(i);
			add(condwrapper);
		}
	}
	
	/**
	 * Check if it contains a condition object (NOT a wrapper)
	 * 
	 * @param condobj:		the conditionobject to find
	 * @return:				the wrapper of it if found
	 */
	public AnalyzerConditionWrapperObject findCondition(AnalyzerObject condobj){
		if (condobj==null) return null;
		for (int i=0; i<conditionWrapperObjectVector.size(); i++){
			AnalyzerConditionWrapperObject wrapperobj = conditionWrapperObjectVector.get(i);
			if (condobj.equals(wrapperobj.getConditionObject())) return wrapperobj;
		}
		return null;
	}
	
	public int size(){
		return conditionWrapperObjectVector.size();
	}
	
	/**
	 * return all condition events
	 * @return:		the list
	 */
	public Vector<AnalyzerEvent> getAllConditionAnalyzerEvent(){
		Vector<AnalyzerEvent> conditionlst = new Vector<AnalyzerEvent>();

		for (int i=0; i<conditionWrapperObjectVector.size(); i++){
			AnalyzerConditionWrapperObject condwrapper = conditionWrapperObjectVector.get(i);
			AnalyzerObject condobj = condwrapper.getConditionObject();
			if ((condobj==null) || !(condobj instanceof AnalyzerEvent)) continue;
			conditionlst.add((AnalyzerEvent) condobj);
		}
		return conditionlst;
	}
	
	/**
	 * return all condition wrapper object
	 * @return:		the list
	 */
	public Vector<AnalyzerConditionWrapperObject> getAllConditionWrapper(){
		Vector<AnalyzerConditionWrapperObject> conditionwrapperlst = new Vector<AnalyzerConditionWrapperObject>();

		for (int i=0; i<conditionWrapperObjectVector.size(); i++){
			AnalyzerConditionWrapperObject condwrapper = conditionWrapperObjectVector.get(i);
			conditionwrapperlst.add(condwrapper);
		}
		return conditionwrapperlst;
	}
}
