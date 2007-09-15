package analyzer;

import java.io.*;
import java.util.*;
import javax.swing.*;

import analyzer.event.AnalyzerEvent;
import analyzer.event.EventParsingException;


/**
 * @author Nam Nguyen
 * 
 * This wrapper object specify the precondition object that cause a certain event to happen
 * The state of the precondition is regarding at the time the causality occurs
 * 
 * This contain the link to the real condition object by accessing 
 * member method getConditionObject()
 *
 */
public class AnalyzerPreConditionObject implements AnalyzerObject{
	
	/*
	 * CONSTANTS
	 */
	public final static String COND_OBJ_ID_COMPONENT_NAME = "CondObjID";	
	public final static String COND_OBJ_TYPE_COMPONENT_NAME = "CondObjType";	
	
	public final static int COND_OBJ_ID_COMPONENT_IDX = 0;	
	public final static int COND_OBJ_TYPE_COMPONENT_IDX = 1;	
	public final static int COND_OBJ_STATE_COMPONENT_IDX = 2;

	/*
	 * VARIABLES
	 */
	// never get the state directly from this conditionObject 
	// since the state may vary over time, please use the variable "state" below
	AnalyzerObject conditionObject = null;		
	AnalyzerObjectState state = null;								// the state of the above conditionobject when the causality occurs
	Vector<AnalyzerPreConditionObject> lowerLevelConditionList = null;	// lower condition mean lower-level protocol

	public AnalyzerPreConditionObject (AnalyzerObject conditionobj, AnalyzerObjectState astate, 
			Vector<AnalyzerPreConditionObject> lowerlevelconditionlst){
		conditionObject = conditionobj;
		state = astate;
		lowerLevelConditionList = lowerlevelconditionlst;
	}
	
	public AnalyzerPreConditionObject (AnalyzerObject conditionobj, AnalyzerObjectState astate){
		this(conditionobj, astate, null);
	}
	
	public AnalyzerPreConditionObject (AnalyzerObject conditionobj){
		this(conditionobj, conditionobj.getAnalyzerObjectState());
	}
	
	public AnalyzerPreConditionObject (AnalyzerObject conditionobj, AnalyzerPreConditionObject alowerlevelcondition){		
		this(conditionobj);
		lowerLevelConditionList = new Vector<AnalyzerPreConditionObject>();
		lowerLevelConditionList.add(alowerlevelcondition);
	}
	
	public AnalyzerObject getConditionObject(){
		return conditionObject;
	}
	
	public void setConditionObject(AnalyzerObject obj){
		conditionObject = obj;
	}
	
	public Vector<AnalyzerPreConditionObject> getLowerLevelConditionList(){
		return lowerLevelConditionList;
	}
	
	/*
	 * (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectID()
	 * implement AnalyzerObject
	 * 
	 */
	public String getAnalyzerObjectID(){
		return conditionObject.getAnalyzerObjectID();
	}
	
	/*
	 * (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectType()
	 * implement AnalyzerObject
	 * 
	 */
	public AnalyzerObjectType getAnalyzerObjectType(){
		return conditionObject.getAnalyzerObjectType();
	}

	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#isObjectStateAllowed()
	 */
	public boolean isObjectStateAllowed() {
		// TODO Auto-generated method stub
		return true;
	}
	
	/*
	 * (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectState()
	 * implement AnalyzerObject
	 * 
	 * 
	 */
	public AnalyzerObjectState getAnalyzerObjectState(){
		return state;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAnalyzerObjectState(analyzer.AnalyzerObjectState)
	 */
	public void setAnalyzerObjectState(AnalyzerObjectState newState){
		state = newState;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getDisplayTitle()
	 */
	public String getDisplayTitle(){
		if (conditionObject!=null) return conditionObject.getDisplayTitle();
		else return null;
	}
		
	public Vector<ComponentIndices> getComponentIndices(){
		Vector<ComponentIndices> comps = new Vector<ComponentIndices>(3);
		ComponentIndices comp = new ComponentIndices(COND_OBJ_ID_COMPONENT_IDX);
		comp.setValue(new String[]{COND_OBJ_ID_COMPONENT_NAME, getAnalyzerObjectID()});
		comps.add(comp);
		
		comp = new ComponentIndices(COND_OBJ_TYPE_COMPONENT_IDX);
		comp.setValue(new String[]{COND_OBJ_TYPE_COMPONENT_NAME, getAnalyzerObjectType().toString()});
		comps.add(comp);
		
		if (getAnalyzerObjectState()!=null){
			comp = new ComponentIndices(COND_OBJ_STATE_COMPONENT_IDX);
			comp.setValue(getAnalyzerObjectState().getComponentIndices());
			comps.add(comp);
		}
		
		return comps;
	}
	
	public static AnalyzerPreConditionObject getConditionObjectFromComponentIndices(
			Vector<ComponentIndices> compindices){
		String objid = null;
		String objtyp = null;
		AnalyzerObjectState objstate = null;
		for (int i=0; i<compindices.size(); i++){
			ComponentIndices comp = compindices.get(i);
			switch (comp.getIndex()){
			case COND_OBJ_ID_COMPONENT_IDX:
				Object[] pairvalues = (Object[]) comp.getValue(); 
				if (pairvalues[1] instanceof JTextField){
					objid = ((JTextField) pairvalues[1]).getText();
					if ((objid!=null) && objid.isEmpty()) objid = null;
				}
				break;
			case COND_OBJ_TYPE_COMPONENT_IDX:
				pairvalues = (Object[]) comp.getValue(); 
				if (pairvalues[1] instanceof JTextField){
					objtyp = ((JTextField) pairvalues[1]).getText();
					if ((objtyp!=null) && objtyp.isEmpty()) objtyp = null;
				}
				break;
			case COND_OBJ_STATE_COMPONENT_IDX: 
				objstate = AnalyzerObjectState.createObjectStateFromComponentIndices(
						(Vector<ComponentIndices>) comp.getValue());
				break;
			}
		}	// for
		
		if ((objid==null) && (objtyp==null) && (objstate==null)) return null;		
		return  new AnalyzerPreConditionObject(
				new DefaultStatelessAnalyzerObject(objid, AnalyzerObjectType.parseObjectType(objtyp)), objstate);		
	}
	
	public static Vector<ComponentIndices> getComponentIndices(Class guiclass) 
			throws InstantiationException, IllegalAccessException{
		Vector<ComponentIndices> comps = new Vector<ComponentIndices>(3);
		ComponentIndices comp = new ComponentIndices(COND_OBJ_ID_COMPONENT_IDX);
		comp.setValue(new Object[]{COND_OBJ_ID_COMPONENT_NAME, guiclass.newInstance()});
		comps.add(comp);
		
		comp = new ComponentIndices(COND_OBJ_TYPE_COMPONENT_IDX);
		comp.setValue(new Object[]{COND_OBJ_TYPE_COMPONENT_NAME, guiclass.newInstance()});
		comps.add(comp);
		
		comp = new ComponentIndices(COND_OBJ_STATE_COMPONENT_IDX);
		comp.setValue(AnalyzerObjectState.getComponentIndices(guiclass));
		comps.add(comp);
		
		return comps;
	}
	
	/**
	 * Check if the values in this condition match the condition precondobj
	 * Usually this condition contains the values to be search for (from GUI)
	 * 
	 * @param precondobj:		the condition to compared with (usually the real condition from the Log)
	 * @return
	 */
	public boolean subMatch(AnalyzerPreConditionObject precondobj){
		if (precondobj==null) return false;
		
		if (!DefaultStatelessAnalyzerObject.subMatch(conditionObject, precondobj.getConditionObject())) return false;
		if (state==null) return true;
		return state.subMatch(precondobj.getAnalyzerObjectState());	
	}
	
	/**
	 * Check if this condition match value of condition 2(more restricted version of subMatch)
	 * All value must be the same (except the subcondition)
	 * 
	 * @param condition2:	the condition to compare with
	 * @return
	 */
	public boolean isMatch(AnalyzerPreConditionObject condition2){
		if (condition2==null) return false;
		if (state==null) return false;
		return (state.isMatch(condition2.getAnalyzerObjectState()));
	}
	
	/**
	 * Check if this condition is a sub condition of condition2 
	 * A cond 1 is a subcond of condition 2 when condition 1 is a lowerer-level protocol of condition 2
	 * (reverse of state)
	 * 
	 * @param state2:	the state to compare with
	 * @return
	 */
	public boolean isSubConditionOf(AnalyzerPreConditionObject condition2){
		if ((condition2==null) || (condition2.getAnalyzerObjectState()==null)) return false; 
		return condition2.getAnalyzerObjectState().isSubStateOf(getAnalyzerObjectState());
	} 
	
	/**
	 * Build a hierachy condition from a flat one.
	 * Using the state to build it
	 * 
	 * @param flatCondLst
	 * @return
	 */
	public static Vector<AnalyzerPreConditionObject> buildHierachyCond(
			Vector<AnalyzerPreConditionObject> flatCondLst){
		Vector<AnalyzerPreConditionObject> hierachyPreCondLst = new Vector<AnalyzerPreConditionObject>();
		for (int i=0; i<flatCondLst.size(); i++){
			AnalyzerPreConditionObject newcond = flatCondLst.get(i);
			merge(hierachyPreCondLst, newcond);
		}
		return hierachyPreCondLst;
	}
	
	public static void merge(Vector<AnalyzerPreConditionObject> hierachyPreCondLst,
			AnalyzerPreConditionObject newcond){
		if (newcond==null) return;
		if (hierachyPreCondLst==null){
			System.out.println("A NULL hierachyPreCondLst passed.  Please contact NAM NGUYEN");
			Thread.dumpStack();
			System.exit(0);
		}
		if (hierachyPreCondLst.size()==0){
			hierachyPreCondLst.add(newcond);
			return;
		}
		
		// check if the new condition the sub condition
		for (int i=0; i<hierachyPreCondLst.size(); i++){
			AnalyzerPreConditionObject existingcond = hierachyPreCondLst.get(i);
			if (newcond.isSubConditionOf(existingcond)){
				existingcond.mergeWithSubCondition(hierachyPreCondLst, newcond);
				return;
			}
		}

		// check if the new condition the super condition
		boolean supercond = false;
		for (int i=0; i<hierachyPreCondLst.size(); i++){
			AnalyzerPreConditionObject existingcond = hierachyPreCondLst.get(i);
			if (existingcond.isSubConditionOf(newcond)){
				newcond.mergeWithSubCondition(null, existingcond);
				if (supercond){
					hierachyPreCondLst.remove(i);
					i--;
				} else{
					hierachyPreCondLst.set(i, newcond);
					supercond = true;
				}
			}			
		}
		
		if (supercond) return;
		hierachyPreCondLst.add(newcond);		
	}
	
	public void mergeWithSubCondition(
			Vector<AnalyzerPreConditionObject> condlst,
			AnalyzerPreConditionObject subcondition){
		// check for duplicate
		if (isMatch(subcondition)){
			// this is is an empty precondition, update it with the new subcondition
			if (conditionObject==null) conditionObject=subcondition.getConditionObject();
			else{
				System.out.println("WARNING: duplicate condition add");
				Thread.dumpStack();
				if (conditionObject!=subcondition.getConditionObject()){
					condlst.add(subcondition);
				}
			}
			return;
		}
		AnalyzerObjectState astate = subcondition.getAnalyzerObjectState();
		AnalyzerObjectState nextstate = null;
		while (!astate.isMatch(state)){
			nextstate = astate;
			astate = astate.getSubState();			
		}
		if (nextstate==null){
			Thread.dumpStack();
			System.exit(0);
		}
		if (lowerLevelConditionList==null){
			lowerLevelConditionList = new Vector<AnalyzerPreConditionObject>();
		}
		for (int i=0; i<lowerLevelConditionList.size(); i++){
			AnalyzerPreConditionObject existingsubcond = lowerLevelConditionList.get(i);
			if (existingsubcond.getAnalyzerObjectState().isMatch(nextstate)){				
				existingsubcond.mergeWithSubCondition(lowerLevelConditionList, subcondition);
				return;
			}
		}
		AnalyzerPreConditionObject newprecond = new AnalyzerPreConditionObject(null, nextstate, null);
		newprecond.mergeWithSubCondition(lowerLevelConditionList, subcondition);
		lowerLevelConditionList.add(newprecond);
	}
	
	/*
	public static Vector<AnalyzerPreConditionObject> mergePreConditionObject(
			Vector<AnalyzerPreConditionObject> currentlist, AnalyzerPreConditionObject newcondobj){
		if (newcondobj==null) return null;
		if (currentlist==null){
			currentlist=new Vector<AnalyzerPreConditionObject>();			
		}
		if (currentlist.size()==0){
			currentlist.add(newcondobj);
			return currentlist;
		}
		
		// check if the new condition is the super condition
		if (currentlist.get(0).isSubConditionOf(newcondobj)){
			// already added yet?
			if (currentlist.get(0).isMatch(newcondobj)) return currentlist;
			

			System.out.println("Should not go in here");
			Thread.dumpStack();
			System.exit(1);			
		} else{
			// check if the new condition is the sub condition
			for (int i=0; i<directPreCondEventWrapperList.size(); i++){
				AnalyzerPreConditionObject existingCond = directPreCondEventWrapperList.get(i); 
				// already added yet?
				if (existingCond.isMatch(precondwrapper)) return;
				if (precondwrapper.isSubConditionOf(existingCond)){

					System.out.println("Should not go in here");
					Thread.dumpStack();
					System.exit(1);
					
					return;
				}
			}
			directPreCondEventWrapperList.add(precondwrapper);
		}
	}
	*/
	
	/**
	 * @param st: String Tokenizer with preset seperator
	 * @return AnalyzerPreConditionObject (never NULL)
	 * @throws EventParsingException
	 */
	public static AnalyzerPreConditionObject parse(StringTokenizer st,
			HashMap<String,AnalyzerObject> analyzerobjmap)
				throws EventParsingException{
		AnalyzerObjectType atype = null;
		String aid = null;
		AnalyzerObjectState astate = null;
		Vector<AnalyzerPreConditionObject> lowerlevelcondlst = new Vector<AnalyzerPreConditionObject>();
		while (st.hasMoreTokens()){
			String tagName = st.nextToken();
			if (AnalyzerEvent.PRE_COND_TYPE_TAG.equals(tagName)){
				atype = AnalyzerObjectType.parseObjectType(st);				
			} else if (AnalyzerEvent.PRE_COND_UID_TAG.equals(tagName)){
				aid = AnalyzerEvent.parseString(st);		
			} else if (AnalyzerEvent.STATE_OPEN_TAG.equals(tagName)){
				astate = AnalyzerObjectState.parse(st);
			} else if (AnalyzerEvent.PRE_COND_TAG.equals(tagName)){
				// recursively parse
				AnalyzerPreConditionObject subcondobj = AnalyzerPreConditionObject.parse(st, analyzerobjmap);
				lowerlevelcondlst.add(subcondobj);
			} else if (AnalyzerEvent.PRE_COND_CLOSE_TAG.equals(tagName)){
				AnalyzerObject anaobj = null;
				if (analyzerobjmap!=null) anaobj = analyzerobjmap.get(aid);
				if (anaobj==null) anaobj = new DefaultStatelessAnalyzerObject(aid, atype);
				return new AnalyzerPreConditionObject(anaobj, astate, lowerlevelcondlst);
			} else throw new EventParsingException(EventParsingException.INVALID_TAG);
		}
		throw new EventParsingException(EventParsingException.CLOSE_TAG_EXPECT); 
	}

	/*
	 * 
	 * the string representation of this condition with tags name
	 * normally used to output to logfile
	 * 
	 */
	public String toLogString() {
		StringBuilder sb = new StringBuilder(AnalyzerEvent.PRE_COND_TYPE_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(conditionObject.getAnalyzerObjectType());
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		
		sb.append(AnalyzerEvent.PRE_COND_UID_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		sb.append(conditionObject.getAnalyzerObjectID());
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		
		if (state!=null) {
			sb.append(AnalyzerEvent.STATE_OPEN_TAG);
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(state.toLogString());
		}
		
		if ((lowerLevelConditionList!=null) && (lowerLevelConditionList.size()>0)){
			for (int i=0; i<lowerLevelConditionList.size(); i++){
				sb.append(AnalyzerEvent.PRE_COND_TAG);
				sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
				sb.append(lowerLevelConditionList.get(i).toLogString());	// this thing must end with EVENT_SEPERATOR_TOKEN
			}
		}
		
		sb.append(AnalyzerEvent.PRE_COND_CLOSE_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		return sb.toString();
	}
}
