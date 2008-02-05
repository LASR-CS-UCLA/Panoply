package analyzer;

import java.util.Vector;

import analyzer.event.AnalyzerEvent;
import analyzer.object.AnalyzerConditionWrapperObject;
import analyzer.object.AnalyzerObject;

public class HierachyAnalyzerConditionWrapperList extends AnalyzerConditionWrapperList{
	public HierachyAnalyzerConditionWrapperList(){
		super();
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerConditionWrapperList#add(analyzer.object.AnalyzerConditionWrapperObject)
	 * This method will override the super class
	 */
	public boolean add(AnalyzerConditionWrapperObject condwrapperobj){
		if (condwrapperobj==null) return false;
		if (conditionWrapperObjectVector.contains(condwrapperobj)) return false;
		
		for (int i=0; i<conditionWrapperObjectVector.size();i++){
			AnalyzerConditionWrapperObject wrapperobj = conditionWrapperObjectVector.get(i);
			if (wrapperobj.isImmediateChildrenOf(condwrapperobj)){
				condwrapperobj.addLowerLevelConditionWrapperObject(wrapperobj);
			} else if (condwrapperobj.isImmediateChildrenOf(wrapperobj)){
				wrapperobj.addLowerLevelConditionWrapperObject(condwrapperobj);
			}		
		}
		conditionWrapperObjectVector.add(condwrapperobj);
		return true;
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
