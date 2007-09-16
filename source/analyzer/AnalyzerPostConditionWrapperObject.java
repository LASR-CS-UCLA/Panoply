package analyzer;

import java.util.*;


public class AnalyzerPostConditionWrapperObject extends AnalyzerConditionWrapperObject{

	public AnalyzerPostConditionWrapperObject (AnalyzerObject conditionobj, 
			AnalyzerObjectState conditionstate, 
			Vector<AnalyzerConditionWrapperObject> lowerlevelconditionlst){
		super(conditionobj, conditionstate, 
				lowerlevelconditionlst);
	}
	
	public AnalyzerPostConditionWrapperObject (AnalyzerObject conditionobj, 
			AnalyzerObjectState conditionstate){
		super(conditionobj, conditionstate);
	}
	
	public AnalyzerPostConditionWrapperObject (AnalyzerObject conditionobj){
		super(conditionobj, conditionobj.getAnalyzerObjectState());
	}
	
	public AnalyzerPostConditionWrapperObject (AnalyzerObject conditionobj, 
			AnalyzerConditionWrapperObject lowerlevelcondition){		
		this(conditionobj);
		lowerLevelConditionList = new Vector<AnalyzerConditionWrapperObject>();
		lowerLevelConditionList.add(lowerlevelcondition);
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerConditionWrapperObject#isMatch(analyzer.AnalyzerConditionWrapperObject)
	 */
	public boolean isMatch(AnalyzerConditionWrapperObject conditionWrapperObject){
		if (conditionWrapperObject==null) return false;
		if (conditionState==null) return false;
		if (conditionObject!=conditionWrapperObject.getConditionObject()) return false;
		
		return (conditionState.isMatch(conditionWrapperObject.getAnalyzerObjectState()));
	}
}
