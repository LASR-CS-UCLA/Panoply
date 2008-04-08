package analyzer.object;

import java.util.*;

import analyzer.event.*;
import analyzer.gui.UIComponentType;


/**
 * @author Nam Nguyen 
 * 
 * The condition object is the post
 *
 */
public class AnalyzerPostConditionWrapperObject extends AnalyzerConditionWrapperObject{
	
	public final static UIComponentType UI_ID_POSTCONDITIONOBJ = new UIComponentType(null, "PostConditionObj");

	public UIComponentType getComponentID(){
		return UI_ID_POSTCONDITIONOBJ;
	}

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
		super(conditionobj, lowerlevelcondition);
	}
	
	/* 
	 * (non-Javadoc)
	 * @see analyzer.AnalyzerConditionWrapperObject#isMatch(analyzer.AnalyzerConditionWrapperObject)
	 * 
	 * For a full match, both the condition state and the condition Object must match:
	 * For ex:
	 * 		Event A ---> (event B & C)
	 * 			The state will be the same since it will be the state of event A
	 * 			Condition objects are different (B and C respectively in this case)
	 */
	public boolean isDuplicate(AnalyzerConditionWrapperObject conditionWrapperObject){
		if (conditionWrapperObject==null) return false;
		if (conditionState==null) return false;
		if (conditionObject!=conditionWrapperObject.getConditionObject()) return false;
		
		return (conditionState.isMatch(conditionWrapperObject.getAnalyzerObjectState()));  // last check is just to be safe
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerConditionWrapperObject#isSubConditionOf(analyzer.AnalyzerConditionWrapperObject)
	 */
	/*
	public boolean isSubConditionOf(AnalyzerConditionWrapperObject conditionWrapperObject){
		if ((conditionWrapperObject==null) || (conditionWrapperObject.getAnalyzerObjectState()==null)) return false;
		
		if (!conditionWrapperObject.getAnalyzerObjectState().isSubStateOf(getAnalyzerObjectState())) return false;
		
		// now this one has a parent state
		// check if the states match, if not, then definitely an exclusive parent state
		// (exclusive sub condition)
		if (!conditionWrapperObject.getAnalyzerObjectState().isMatch(getAnalyzerObjectState())) return true;
		
		// when the state is match, need to check the condition object
		// if one of them is a fake node (no condition object)
		if ((this.getConditionObject()==null) ||
					(conditionWrapperObject.getConditionObject()==null)) return true;
		
		// if condition objects are the same --> same precondition
		if (this.getConditionObject()==conditionWrapperObject.getConditionObject()) return true;
		else return false;	// sibling
	}
	*/
	
	/*
	public static void buildHierachyCond(AnalyzerEvent anaevent){
		Vector<AnalyzerConditionWrapperObject> flatCondLst =
			anaevent.getDirectPostCondEventWrapperList();		

		HierachyAnalyzerConditionWrapperList hierachyCondLst = new HierachyAnalyzerConditionWrapperList();
		anaevent.setHierachyDirectPostCondEventWrapperList(hierachyCondLst);		
		if (flatCondLst.size()==0) return;
		hierachyCondLst.add(flatCondLst);
	*/	
		/*
		AnalyzerConditionWrapperObject firstcond = flatCondLst.get(0);
		AnalyzerObjectState state = firstcond.getAnalyzerObjectState();
		
		while (state.getSubState()!=null){
			if (state.getSelfGenEventID().equals(state.getSubState().getSelfGenEventID())){
				state = state.getSubState();
			} else break;	
		}

		AnalyzerPostConditionWrapperObject newprecond = 
			new AnalyzerPostConditionWrapperObject(null, state, null);
		
		hierachyCondLst.add(newprecond);
		
		
		for (int i=0; i<flatCondLst.size(); i++){
			AnalyzerConditionWrapperObject newcond = flatCondLst.get(i);
			merge(hierachyCondLst, newcond, flatCondLst);
		}
		
		// run again to make sure all sub condition repetition are added
		for (int i=0; i<flatCondLst.size(); i++){
			AnalyzerConditionWrapperObject newcond = flatCondLst.get(i);
			merge(hierachyCondLst, newcond, flatCondLst);
		}
		*/
	// }
}
