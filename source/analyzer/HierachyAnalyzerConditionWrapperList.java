package analyzer;

import java.util.Vector;

import analyzer.event.AnalyzerEvent;
import analyzer.object.AnalyzerConditionWrapperObject;
import analyzer.object.AnalyzerObject;

public class HierachyAnalyzerConditionWrapperList{
	Vector<AnalyzerConditionWrapperObject> conditionWrapperObjectVector = new Vector();
	public HierachyAnalyzerConditionWrapperList(){
		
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
	public void add(AnalyzerConditionWrapperObject condwrapperobj){
		if (condwrapperobj==null) return;
		if (conditionWrapperObjectVector.contains(condwrapperobj)) return;
		
		for (int i=0; i<conditionWrapperObjectVector.size();i++){
			AnalyzerConditionWrapperObject wrapperobj = conditionWrapperObjectVector.get(i);
			if (wrapperobj.isImmediateChildrenOf(condwrapperobj)){
				condwrapperobj.addLowerLevelConditionWrapperObject(wrapperobj);
			} else if (condwrapperobj.isImmediateChildrenOf(wrapperobj)){
				wrapperobj.addLowerLevelConditionWrapperObject(condwrapperobj);
			}		
		}
		conditionWrapperObjectVector.add(condwrapperobj);
	}
	
	/**
	 * Add all condition wrapper objects and put them in correct hierarchy using the state
	 * in each condition object
	 * 
	 */
	public void add(Vector<AnalyzerConditionWrapperObject> directcondwrapperlst){		
		for (int i=0; i<directcondwrapperlst.size(); i++){
			AnalyzerConditionWrapperObject directcondwrapper = directcondwrapperlst.get(i);
			add(directcondwrapper);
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
	 * Check if a wrappercondition is in the highest level of the protocol
	 * (noone contains it)
	 * 
	 * @param wrapper:		the condition wrapper to check
	 * @return:				true if it is the highest level
	 */
	public boolean isHighestLevelWrapperCondition(AnalyzerConditionWrapperObject wrapper){
		for (int i=0; i<conditionWrapperObjectVector.size();i++){
			AnalyzerConditionWrapperObject condwrapper = conditionWrapperObjectVector.get(i);
			if (condwrapper.getLowerLevelConditionList().contains(wrapper)) return false;	// found a parent of it --> not highest level			
		}
		return true;
	}
	
	/**
	 * return all highest level condition event
	 * @return:		the list
	 */
	public Vector<AnalyzerEvent> getHighestLevelConditionAnalyzerEvent(){
		Vector<AnalyzerEvent> highestlevelcondition = new Vector<AnalyzerEvent>();

		for (int i=0; i<conditionWrapperObjectVector.size(); i++){
			AnalyzerConditionWrapperObject condwrapper = conditionWrapperObjectVector.get(i);
			if (isHighestLevelWrapperCondition(condwrapper)){
				AnalyzerObject condobj = condwrapper.getConditionObject();
				if ((condobj==null) || !(condobj instanceof AnalyzerEvent)) continue;
				highestlevelcondition.add((AnalyzerEvent) condobj);
			}
		}
		return highestlevelcondition;
	}
	
	/**
	 * return all highest level condition event
	 * @return:		the list
	 */
	public Vector<AnalyzerConditionWrapperObject> getHighestLevelConditionWrapper(){
		Vector<AnalyzerConditionWrapperObject> highestlevelconditionwrapper = new Vector();

		for (int i=0; i<conditionWrapperObjectVector.size(); i++){
			AnalyzerConditionWrapperObject condwrapper = conditionWrapperObjectVector.get(i);
			if (isHighestLevelWrapperCondition(condwrapper)){
				highestlevelconditionwrapper.add(condwrapper);
			}
		}
		return highestlevelconditionwrapper;
	}
}
