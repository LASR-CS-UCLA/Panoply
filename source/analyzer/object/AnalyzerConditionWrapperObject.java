package analyzer.object;

import java.io.*;
import java.util.*;
import javax.swing.*;

import analyzer.LogUIComponent;
import analyzer.UIComponent;
import analyzer.event.AnalyzerEvent;
import analyzer.event.EventParsingException;
import analyzer.utils.ComponentIndices;

/**
 * @author Nam Nguyen
 * 
 * This wrapper object specify the condition object that cause a certain event to happen
 * The state of the condition is recorded at the time the causality occurs
 * 
 * This contain the link to the real condition object by accessing 
 * member method getConditionObject()
 *
 */

public abstract class AnalyzerConditionWrapperObject implements AnalyzerObject{
	
	/*
	 * CONSTANTS
	 */
	
	/*
	public final static String COND_OBJ_ID_COMPONENT_NAME = "CondObjID";	
	public final static String COND_OBJ_TYPE_COMPONENT_NAME = "CondObjType";	
	
	
	public final static int COND_OBJ_ID_COMPONENT_IDX = 0;	
	public final static int COND_OBJ_TYPE_COMPONENT_IDX = 1;	
	public final static int COND_OBJ_STATE_COMPONENT_IDX = 2;
	*/
	

	// index for GUI components
	public final static LogUIComponent UI_ID_COND_OBJ_ID = new LogUIComponent("condid", "CondObjID");
	public final static LogUIComponent UI_ID_COND_OBJ_TYPE = new LogUIComponent("condtyp", "CondObjType");
	
	public abstract LogUIComponent getComponentID();

	/*
	 * VARIABLES
	 */
	// never get the state directly from this conditionObject 
	// since the state may vary over time, please use the variable "state" below
	AnalyzerObject conditionObject = null;		
	AnalyzerObjectState conditionState = null;								// the state of the above conditionobject when the causality occurs
	Vector<AnalyzerConditionWrapperObject> lowerLevelConditionList = null;	// lower condition mean lower-level protocol

	public AnalyzerConditionWrapperObject (AnalyzerObject conditionobj, 
			AnalyzerObjectState conditionstate, 
			Vector<AnalyzerConditionWrapperObject> lowerlevelconditionlst){
		conditionObject = conditionobj;
		conditionState = conditionstate;
		lowerLevelConditionList = lowerlevelconditionlst;
		if (lowerlevelconditionlst==null) lowerLevelConditionList=new Vector();
	}
	
	public AnalyzerConditionWrapperObject (AnalyzerObject conditionobj, 
			AnalyzerObjectState conditionstate){
		this(conditionobj, conditionstate, null);
	}
	
	public AnalyzerConditionWrapperObject (AnalyzerObject conditionobj){
		this(conditionobj, conditionobj.getAnalyzerObjectState());
	}
	
	public AnalyzerConditionWrapperObject (AnalyzerObject conditionobj, 
			AnalyzerConditionWrapperObject lowerlevelcondition){		
		this(conditionobj);
		lowerLevelConditionList = new Vector<AnalyzerConditionWrapperObject>();
		lowerLevelConditionList.add(lowerlevelcondition);
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAttribute()
	 */
	public String getAnalyzerObjectAttribute(){
		return null;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAttribute(java.lang.String)
	 */
	public void setAnalyzerObjectAttribute(String newattr){
	}
	
	public AnalyzerObject getConditionObject(){
		return conditionObject;
	}
	
	public void setConditionObject(AnalyzerObject obj){
		conditionObject = obj;
	}
	
	public boolean isConditionObjectMissing(){
		return (conditionObject==null);
	}
	
	public boolean containsChild(){
		return (lowerLevelConditionList.size()>0);
	}
	
	public Vector<AnalyzerConditionWrapperObject> getLowerLevelConditionList(){
		return lowerLevelConditionList;
	}
	
	/**
	 * Add a children (lower-level protocol) condition
	 * Check for duplicate
	 */
	public void addLowerLevelConditionWrapperObject(AnalyzerConditionWrapperObject wrapperobj){
		if (wrapperobj==null) return;
		if (lowerLevelConditionList.contains(wrapperobj)) return;
		else lowerLevelConditionList.add(wrapperobj);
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
		return conditionState;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAnalyzerObjectState(analyzer.AnalyzerObjectState)
	 */
	public void setAnalyzerObjectState(AnalyzerObjectState newConditionState){
		conditionState = newConditionState;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getDisplayTitle()
	 */
	public String getDisplayTitle(){
		if (conditionObject!=null) return conditionObject.getDisplayTitle();
		else return null;
	}
	
	/**
	 * Check if the values in this condition match the condition precondobj
	 * Usually this condition contains the values to be search for (from GUI)
	 * 
	 * @param conditionWrapperObject:		the condition to compared with (usually the real condition from the Log)
	 * @return
	 */
	public boolean subMatch(AnalyzerConditionWrapperObject conditionWrapperObject){
		if (conditionWrapperObject==null) return false;
		
		if (!DefaultStatelessAnalyzerObject.subMatch(conditionObject, conditionWrapperObject.getConditionObject())) return false;
		if (conditionState==null) return true;
		return conditionState.subMatch(conditionWrapperObject.getAnalyzerObjectState());
	}
	
	/**
	 * Check if this condition is an immediate children (lower-level protocol) of another condition
	 * Immediate children if it contains 1 extra layer of state and the rest of the layers are the same
	 *  
	 * @param conditionWrapperObject:	the condition to compare with
	 * @return
	 */
	public boolean isImmediateChildrenOf(AnalyzerConditionWrapperObject conditionWrapperObject){
		if (getAnalyzerObjectState()==null) return false;
		return getAnalyzerObjectState().isImmediateChildrenOf(conditionWrapperObject.getAnalyzerObjectState());
	}
	
	/**
	 * Check if this condition is the same as other condition
	 * Post and Pre handle differently
	 * 
	 * @param conditionWrapperObject:	the condition to compare with
	 * @return
	 */
	public abstract boolean isDuplicate(AnalyzerConditionWrapperObject conditionWrapperObject);
	
	/**
	 * Check if this condition is a sub condition of conditionWrapperObject 
	 * A cond 1 is a subcond of condition 2 when condition 1 is a lowerer-level protocol of condition 2
	 * (reverse of state)
	 * 
	 * @param conditionWrapperObject:	the state to compare with
	 * @return
	 */	
	// public abstract boolean isSubConditionOf(AnalyzerConditionWrapperObject conditionWrapperObject);
	
	/*
	public static AnalyzerConditionWrapperObject findConditionWrapperObjectByState(
			AnalyzerObjectState state, 
			Vector<AnalyzerConditionWrapperObject> flatCondLst){
		if ((flatCondLst==null) || (flatCondLst.size()==0)
				|| (state==null)) return null;
		for (int i=0; i<flatCondLst.size(); i++){
			AnalyzerConditionWrapperObject condwrapperobj = flatCondLst.get(i); 
			if (state.isMatch(condwrapperobj.getAnalyzerObjectState())) return condwrapperobj;
		}
		return null;
	}
	*/
	
	/**
	 * Build a hierachy condition from a flat one.
	 * Using the state to build it
	 * 
	 * @param flatCondLst
	 * @return
	 */
	/*
	public static Vector<AnalyzerConditionWrapperObject> buildHierachyCond(
			Vector<AnalyzerConditionWrapperObject> flatCondLst){
		Vector<AnalyzerConditionWrapperObject> hierachyCondLst = new Vector<AnalyzerConditionWrapperObject>();
		for (int i=0; i<flatCondLst.size(); i++){
			AnalyzerConditionWrapperObject newcond = flatCondLst.get(i);
			merge(hierachyCondLst, newcond, flatCondLst);
		}
		
		// run again to make sure all sub condition repetition are added
		for (int i=0; i<flatCondLst.size(); i++){
			AnalyzerConditionWrapperObject newcond = flatCondLst.get(i);
			merge(hierachyCondLst, newcond, flatCondLst);
		}
		return hierachyCondLst;
	}
	*/
	
	/*
	public static void merge(
			HierachyAnalyzerConditionWrapperList hierachyCondLst,
			AnalyzerConditionWrapperObject newcond,
			Vector<AnalyzerConditionWrapperObject> flatCondLst){
		if (newcond==null) return;
		if (hierachyCondLst==null){
			System.out.println("A NULL hierachyPreCondLst passed.  Please contact NAM NGUYEN");
			Thread.dumpStack();
			System.exit(0);
		}
		if (hierachyCondLst.size()==0){
			hierachyCondLst.add(newcond);
			return;
		}
		
		// check if the new condition the sub condition
		boolean added = false;
		for (int i=0; i<hierachyCondLst.size(); i++){
			AnalyzerConditionWrapperObject existingcond = hierachyCondLst.get(i);
			if (newcond.isMatch(existingcond)) return;	// added already
			
			// is it a sub condition?
			if (newcond.isSubConditionOf(existingcond)){
				// found a fake node and matched?
				if ((existingcond.getConditionObject()==null) &&
						(existingcond.getAnalyzerObjectState().isMatch(newcond.getAnalyzerObjectState()))){
					existingcond.setConditionObject(newcond.getConditionObject());
					return;
				} 
				if (!existingcond.mergeWithExclusiveSubCondition(
						newcond, 
						flatCondLst)) return;
				added = true;
				// else continue, since it can be a sub condition of mutiple nodes
			}
		}
		if (added) return;

		// check if the new condition the super condition
		boolean supercond = false;
		for (int i=0; i<hierachyCondLst.size(); i++){
			AnalyzerConditionWrapperObject existingcond = hierachyCondLst.get(i);
			if (existingcond.isSubConditionOf(newcond)){
				newcond.mergeWithExclusiveSubCondition(existingcond, flatCondLst);
				if (supercond){
					hierachyCondLst.remove(i);
					i--;
				} else{
					hierachyCondLst.set(i, newcond);
					supercond = true;
				}
			}			
		}
		
		if (supercond) return;
		// since the list is added twice in the caller method so better check for
		// repetition
		if (!hierachyCondLst.contains(newcond)) hierachyCondLst.add(newcond);		
	}
	*/
	
	/**
	 * Merge this condition with a subcondition	  
	 * 
	 * @param subcondition:		subcondition must be a true exclusive sub condition (no match with this condition)
	 * @param flatCondLst:		the flat list contains all conditions (all levels) 
	 * @return:					true if newly added, false if it existed
	 */
	/*
	public boolean mergeWithExclusiveSubCondition(
			AnalyzerConditionWrapperObject subcondition,
			Vector<AnalyzerConditionWrapperObject> flatCondLst){
		// check for duplicate
		if (isMatch(subcondition)){
			System.out.println("Should not go in here");
			Thread.dumpStack();
			return false;
		}
		AnalyzerObjectState astate = subcondition.getAnalyzerObjectState();
		AnalyzerObjectState nextstate = null;
		while (!astate.isMatch(conditionState)){
			nextstate = astate;
			astate = astate.getSubState();			
		}
		if (nextstate==null){
			System.out.println("Should not go in here");
			Thread.dumpStack();
			return false;
		}
		if (lowerLevelConditionList==null){
			lowerLevelConditionList = new Vector<AnalyzerConditionWrapperObject>();
		}

		// I'm the next immediate children?
		if (subcondition.getAnalyzerObjectState()==nextstate){
			// check if I'm already in?
			for (int i=0; i<lowerLevelConditionList.size(); i++){
				AnalyzerConditionWrapperObject existingsubcond = lowerLevelConditionList.get(i);
				if (existingsubcond.isMatch(subcondition)){
					// i'm in already, ignore
					return false;
				}
				if ((existingsubcond.getConditionObject()==null) && 
						existingsubcond.getAnalyzerObjectState().isMatch(nextstate)){	
					// found a fake node that match my state, use it
					existingsubcond.setConditionObject(subcondition.getConditionObject());
					return true;
				}
			}
			// i'm not in yet, add myself
			lowerLevelConditionList.add(subcondition);
			return true;
		}
		
		// I'm not the next immediate children (at least the grand children or more)		
		for (int i=0; i<lowerLevelConditionList.size(); i++){
			AnalyzerConditionWrapperObject existingsubcond = lowerLevelConditionList.get(i);
			if (existingsubcond.getAnalyzerObjectState().isMatch(nextstate)){	
				// found a match layer existed in the hierachy, add to that layer
				return existingsubcond.mergeWithExclusiveSubCondition(
						subcondition,
						flatCondLst);
			}
		}			
		
		// try to find the layer from the flatcondition list
		AnalyzerConditionWrapperObject newprecond = this.findConditionWrapperObjectByState(
				nextstate, flatCondLst);
		if (newprecond==null){
			// can't find (missing condition) --> create a new layer
			System.out.println("WARNING: Detecting missing condition");
			Thread.dumpStack();
			// creat a fake one
			if (subcondition instanceof AnalyzerPreConditionWrapperObject){
				newprecond = new AnalyzerPreConditionWrapperObject(null, nextstate, null);
			} else if (subcondition instanceof AnalyzerPostConditionWrapperObject){
				newprecond = new AnalyzerPostConditionWrapperObject(null, nextstate, null);
			}
		}
		newprecond.mergeWithExclusiveSubCondition(subcondition, flatCondLst);
		lowerLevelConditionList.add(newprecond);
		return true;
	}
	*/
	
	/**
	 * @param st: String Tokenizer with preset seperator
	 * @return AnalyzerPreConditionObject (never NULL)
	 * @throws EventParsingException
	 */ 
	/*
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
	*/

	/**
	 * Get data component in a brief form (don't expand the children)
	 * (Ignore low-level condition)
	 * @return
	 */
	public UIComponent getBriefDynamicDataComponent(){
		UIComponent comp = new UIComponent(getComponentID());
		
		comp.addSubComponent(new UIComponent(UI_ID_COND_OBJ_ID, getAnalyzerObjectID()));
		comp.addSubComponent(new UIComponent(UI_ID_COND_OBJ_TYPE, AnalyzerEvent.getObjectToString(getAnalyzerObjectType())));
		
		if (conditionState!=null){
			comp.addSubComponent(new UIComponent(AnalyzerObjectState.UI_ID_ANA_OBJ_STATE,
				conditionState.toLogString()));
		}		
		return comp;
	}

	/**
	 * Get Data component in a long form (extend the children)
	 * (Ignore low-level condition) 
	 * @return
	 */
	public UIComponent getLongDynamicDataComponent(){
		UIComponent comp = new UIComponent(getComponentID());
		
		comp.addSubComponent(new UIComponent(UI_ID_COND_OBJ_ID, getAnalyzerObjectID()));
		comp.addSubComponent(new UIComponent(UI_ID_COND_OBJ_TYPE, AnalyzerEvent.getObjectToString(getAnalyzerObjectType())));
		
		if (conditionState!=null){
			comp.addSubComponent(conditionState.getLongDynamicDataComponent());
		}		
		return comp;
	}

	/*
	 * 
	 * the string representation of this condition with tags name
	 * normally used to output to logfile
	 * 
	 */
	public String toLogString() {
		StringBuilder sb = new StringBuilder();
		if (conditionObject!=null){
			sb.append(UI_ID_COND_OBJ_ID.getLogOpenTag());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(conditionObject.getAnalyzerObjectID());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			
			sb.append(UI_ID_COND_OBJ_TYPE.getLogOpenTag());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(conditionObject.getAnalyzerObjectType());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		}
		
		if (conditionState!=null) {
			sb.append(AnalyzerObjectState.UI_ID_ANA_OBJ_STATE.getLogOpenTag());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(conditionState.toLogString());
		}
		
		if (lowerLevelConditionList.size()>0){
			for (int i=0; i<lowerLevelConditionList.size(); i++){
				AnalyzerConditionWrapperObject subcondobj = lowerLevelConditionList.get(i); 
				sb.append(subcondobj.getComponentID().getLogOpenTag());
				sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
				sb.append(subcondobj.toLogString());	// this thing must end with EVENT_SEPERATOR_TOKEN
			}
		}
		
		sb.append(getComponentID().getLogCloseTag());
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		return sb.toString();
	}
	
	/*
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
	*/
	
	/*
	public String toLogString() {
		StringBuilder sb = new StringBuilder(AnalyzerEvent.PRE_COND_TYPE_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		if (conditionObject==null) sb.append("unknown");
		else sb.append(conditionObject.getAnalyzerObjectType());
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		
		sb.append(AnalyzerEvent.PRE_COND_UID_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		if (conditionObject==null) sb.append("unknown");
		else sb.append(conditionObject.getAnalyzerObjectID());
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		
		if (conditionState!=null) {
			sb.append(AnalyzerEvent.STATE_OPEN_TAG);
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(conditionState.toLogString());
		}
		
		if (lowerLevelConditionList.size()>0){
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
	*/
}
