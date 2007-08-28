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
	// AnalyzerObjectType type;
	// String ID;

	// never get the state directly from this conditionObject 
	// since the state may vary over time, please use the variable "state" below
	AnalyzerObject conditionObject = null;		
	AnalyzerObjectState state = null;		// the state of the above conditionobject when the causality occurs
	
	public final static String COND_OBJ_ID_COMPONENT_NAME = "CondObjID";	
	public final static String COND_OBJ_TYPE_COMPONENT_NAME = "CondObjType";	
	
	public final static int COND_OBJ_ID_COMPONENT_IDX = 0;	
	public final static int COND_OBJ_TYPE_COMPONENT_IDX = 1;	
	public final static int COND_OBJ_STATE_COMPONENT_IDX = 2;
	
	/*
	public AnalyzerPreConditionObject (AnalyzerObjectType atype, String aID, AnalyzerObjectState aState){
		type = atype;
		ID = aID;
		state = aState;
	}
	*/	
	
	public AnalyzerPreConditionObject (AnalyzerObject conditionobj){
		conditionObject = conditionobj;
		state = conditionobj.getAnalyzerObjectState();
	}
	
	public AnalyzerPreConditionObject (AnalyzerObject conditionobj, AnalyzerObjectState astate){
		conditionObject = conditionobj;
		state = astate;
	}
	
	public AnalyzerObject getConditionObject(){
		return conditionObject;
	}
	
	public void setConditionObject(AnalyzerObject obj){
		conditionObject = obj;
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
				objstate = AnalyzerObjectState.getConditionObjectFromComponentIndices(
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
	
	public boolean subMatch(AnalyzerPreConditionObject precondobj){
		if (precondobj==null) return false;
		
		if (!DefaultStatelessAnalyzerObject.subMatch(conditionObject, precondobj.getConditionObject())) return false;
		if (state==null) return true;
		return state.subMatch(precondobj.getAnalyzerObjectState());	
	}
	
	/**
	 * @param st: String Tokenizer with preset seperator
	 * @return AnalyzerPreConditionObject
	 * @throws EventParsingException
	 */
	public static AnalyzerPreConditionObject parse(StringTokenizer st,
			HashMap<String,AnalyzerObject> analyzerobjmap)
				throws EventParsingException{
		AnalyzerObjectType atype = null;
		String aid = null;
		AnalyzerObjectState astate = null; 
		while (st.hasMoreTokens()){
			String tagName = st.nextToken();
			if (AnalyzerEvent.PRE_COND_TYPE_TAG.equals(tagName)){
				atype = AnalyzerObjectType.parseObjectType(st);				
			} else if (AnalyzerEvent.PRE_COND_UID_TAG.equals(tagName)){
				aid = AnalyzerEvent.parseString(st);		
			} else if (AnalyzerEvent.STATE_OPEN_TAG.equals(tagName)){
				astate = AnalyzerObjectState.parse(st);
			} else if (AnalyzerEvent.PRE_COND_CLOSE_TAG.equals(tagName)){
				AnalyzerObject anaobj = null;
				if (analyzerobjmap!=null) anaobj = analyzerobjmap.get(aid);
				if (anaobj==null) anaobj = new DefaultStatelessAnalyzerObject(aid, atype);
				return new AnalyzerPreConditionObject(anaobj, astate);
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
		/*
		String preCondStr = AnalyzerEvent.PRE_COND_TYPE_TAG+AnalyzerEvent.EVENT_SEPERATOR_TOKEN
					+ panoplyEvent.getAnalyzerObjectType().toString()+AnalyzerEvent.EVENT_SEPERATOR_TOKEN
					+ AnalyzerEvent.PRE_COND_UID_TAG+AnalyzerEvent.EVENT_SEPERATOR_TOKEN
					+ panoplyEvent.getAnalyzerObjectID()+AnalyzerEvent.EVENT_SEPERATOR_TOKEN;
		
		// add the state of the event if available
		String state = panoplyEvent.getAnalyzerObjectState();
		if (state!=null) preCondStr = preCondStr + state;
		preCondEventByUserDefID.add(preCondStr);
		*/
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
		sb.append(AnalyzerEvent.PRE_COND_CLOSE_TAG);
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		return sb.toString();
	}
}
