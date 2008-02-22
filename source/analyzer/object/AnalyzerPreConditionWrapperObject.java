package analyzer.object;

import java.util.*;

import javax.swing.JTextField;

import analyzer.LogUIComponent;
import analyzer.UIComponent;
import analyzer.event.AnalyzerEvent;
import analyzer.event.EventParsingException;
import analyzer.utils.ComponentIndices;

/**
 * @author Nam Nguyen
 * 
 * The condition object is the pre
 *
 */
public class AnalyzerPreConditionWrapperObject extends AnalyzerConditionWrapperObject{
	
	public final static LogUIComponent UI_ID_PRECONDITIONOBJ = new LogUIComponent("pre", "/pre", "PreConditionObj");

	public LogUIComponent getComponentID(){
		return UI_ID_PRECONDITIONOBJ;
	}
	

	public AnalyzerPreConditionWrapperObject (AnalyzerObject conditionobj, 
			AnalyzerObjectState conditionstate, 
			Vector<AnalyzerConditionWrapperObject> lowerlevelconditionlst){
		super(conditionobj, conditionstate, 
				lowerlevelconditionlst);
	}
	
	public AnalyzerPreConditionWrapperObject (AnalyzerObject conditionobj, 
			AnalyzerObjectState conditionstate){
		super(conditionobj, conditionstate);
	}
	
	public AnalyzerPreConditionWrapperObject (AnalyzerObject conditionobj){
		super(conditionobj, conditionobj.getAnalyzerObjectState());
	}
	
	public AnalyzerPreConditionWrapperObject (AnalyzerObject conditionobj, 
			AnalyzerConditionWrapperObject lowerlevelcondition){		
		super(conditionobj, lowerlevelcondition);
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerConditionWrapperObject#isDuplicate(analyzer.AnalyzerConditionWrapperObject)
	 * 
	 * Only need to check if the state is the same (once the state is matched, the object must match)
	 * 		Why? The state contains the ID of the condition object so once the states matches,
	 * 		the condition object match
	 */
	public boolean isDuplicate(AnalyzerConditionWrapperObject conditionWrapperObject){
		if (conditionWrapperObject==null) return false;
		if (conditionState==null) return false;
		return (conditionState.isMatch(conditionWrapperObject.getAnalyzerObjectState()));
	}	
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerConditionWrapperObject#isSubConditionOf(analyzer.AnalyzerConditionWrapperObject)
	 */
	/*
	public boolean isSubConditionOf(AnalyzerConditionWrapperObject conditionWrapperObject){
		if ((conditionWrapperObject==null) || (conditionWrapperObject.getAnalyzerObjectState()==null)) return false; 
		return conditionWrapperObject.getAnalyzerObjectState().isSubStateOf(getAnalyzerObjectState());
	}
	*/
	
	/*
	public static void buildHierachyCond(AnalyzerEvent anaevent){
		Vector<AnalyzerConditionWrapperObject> flatCondLst =
			anaevent.getDirectPreCondEventWrapperList();		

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
		
		anaevent.setHierachyDirectPreCondEventWrapperList(hierachyCondLst);
	}
	*/
	
	/*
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
	*/
	
	/**
	 * A Brief form
	 * (Ignore low-level condition)
	 * @param guiclass
	 * @return
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 */
	public static UIComponent getBriefStaticUIComponent(Class labelclass, Class valueclass) 
		throws InstantiationException, IllegalAccessException{
		UIComponent comp = new UIComponent(UI_ID_PRECONDITIONOBJ);
		
		comp.addSubComponent(new UIComponent(UI_ID_COND_OBJ_ID, labelclass, valueclass));
		comp.addSubComponent(new UIComponent(UI_ID_COND_OBJ_TYPE, labelclass, valueclass));
		comp.addSubComponent(new UIComponent(AnalyzerObjectState.UI_ID_ANA_OBJ_STATE, 
				labelclass, valueclass));
		return comp;
	}
	
	/**
	 * A Long form
	 * (Ignore low-level condition)
	 * @param guiclass
	 * @return
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 */
	public static UIComponent getLongStaticUIComponent(Class labelclass, Class valueclass) 
		throws InstantiationException, IllegalAccessException{
		UIComponent comp = new UIComponent(UI_ID_PRECONDITIONOBJ);
		
		comp.addSubComponent(new UIComponent(UI_ID_COND_OBJ_ID, labelclass, valueclass));
		comp.addSubComponent(new UIComponent(UI_ID_COND_OBJ_TYPE, labelclass, valueclass));
		comp.addSubComponent(AnalyzerObjectState.getBriefStaticUIComponent(labelclass, valueclass));
		return comp;
	}
	
	/**
	 * Auto detect for brief/long form
	 * @param component
	 * @return
	 */
	public static AnalyzerPreConditionWrapperObject createPreConditionObjectFromUIComponent(
			UIComponent component){		
		String objid = UIComponent.getTextFromValueUIObject(component.findSubComponent(UI_ID_COND_OBJ_ID));
		String objtyp = UIComponent.getTextFromValueUIObject(component.findSubComponent(UI_ID_COND_OBJ_TYPE));
		
		UIComponent stateuicomp = component.findSubComponent(AnalyzerObjectState.UI_ID_ANA_OBJ_STATE);
		AnalyzerObjectState objstate = null;
		if (stateuicomp!=null){
			if (stateuicomp.getValueUIObject()==null){
				// long form (recursively)
				objstate = AnalyzerObjectState.createObjectStateFromUIComponent(stateuicomp);
			} else {
				// brief form
				try {
					String statestr = stateuicomp.getTextFromValueUIObject();
					objstate = AnalyzerObjectState.parse(new StringTokenizer(statestr, AnalyzerEvent.EVENT_SEPERATOR_TOKEN));
				} catch (EventParsingException e){
					System.out.println("ERROR: invalid state string" + e);
				}
			}		
		}
		
		if ((objid==null) && (objtyp==null) && (objstate==null)) return null;		
		return  new AnalyzerPreConditionWrapperObject(
				new DefaultStatelessAnalyzerObject(objid, AnalyzerObjectType.parseObjectType(objtyp)), objstate);	
	}
	
	/**
	 * @param st: String Tokenizer with preset seperator
	 * @return AnalyzerPreConditionObject (never NULL)
	 * @throws EventParsingException
	 */	
	public static AnalyzerPreConditionWrapperObject parse(StringTokenizer st,
			HashMap<String,AnalyzerObject> analyzerobjmap)
				throws EventParsingException{
		AnalyzerObjectType atype = null;
		String aid = null;
		AnalyzerObjectState astate = null;
		Vector<AnalyzerConditionWrapperObject> lowerlevelcondlst = new Vector<AnalyzerConditionWrapperObject>();
		while (st.hasMoreTokens()){
			String tagName = st.nextToken();
			if (UI_ID_COND_OBJ_TYPE.getLogOpenTag().equals(tagName)){
				atype = AnalyzerObjectType.parseObjectType(st);				
			} else if (UI_ID_COND_OBJ_ID.getLogOpenTag().equals(tagName)){
				aid = AnalyzerEvent.parseString(st);		
			} else if (AnalyzerObjectState.UI_ID_ANA_OBJ_STATE.getLogOpenTag().equals(tagName)){
				astate = AnalyzerObjectState.parse(st);
			} else if (UI_ID_PRECONDITIONOBJ.getLogOpenTag().equals(tagName)){
				// recursively parse low-level condition
				AnalyzerPreConditionWrapperObject subcondobj = AnalyzerPreConditionWrapperObject.parse(st, analyzerobjmap);
				lowerlevelcondlst.add(subcondobj);
			} else if (UI_ID_PRECONDITIONOBJ.getLogCloseTag().equals(tagName)){
				AnalyzerObject anaobj = null;
				if (analyzerobjmap!=null) anaobj = analyzerobjmap.get(aid);
				if (anaobj==null) anaobj = new DefaultStatelessAnalyzerObject(aid, atype);
				return new AnalyzerPreConditionWrapperObject(anaobj, astate, lowerlevelcondlst);
			} else throw new EventParsingException(EventParsingException.INVALID_TAG);
		}
		throw new EventParsingException(EventParsingException.CLOSE_TAG_EXPECT); 
	}
	
	/*
	public static AnalyzerPreConditionWrapperObject getPreConditionObjectFromComponentIndices(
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
		return  new AnalyzerPreConditionWrapperObject(
				new DefaultStatelessAnalyzerObject(objid, AnalyzerObjectType.parseObjectType(objtyp)), objstate);		
	}
	*/
}
