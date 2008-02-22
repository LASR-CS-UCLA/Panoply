package analyzer;

import java.util.HashMap;
import java.util.StringTokenizer;
import java.util.Vector;


import analyzer.event.AnalyzerEvent;
import analyzer.event.EventParsingException;
import analyzer.object.AnalyzerConditionWrapperObject;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerPreConditionWrapperObject;

public class FlatAnalyzerConditionWrapperList extends AnalyzerConditionWrapperList {	
	public final static LogUIComponent UI_ID_LST = new LogUIComponent("cndlst", "/cndlst", "ConditionLst");
	
	public FlatAnalyzerConditionWrapperList(){
		super();
	}

	/**
	 * Get data component in a brief form (don't expand the children)
	 * @return
	 */
	public UIComponent getBriefDynamicDataComponent(){
		UIComponent comp = new UIComponent(UI_ID_LST);
		
		for (int i=0; i<conditionWrapperObjectVector.size(); i++) {
			AnalyzerConditionWrapperObject condobj = conditionWrapperObjectVector.get(i);
			comp.addSubComponent(new UIComponent(condobj.getComponentID(), condobj.toLogString()));
		}
		return comp;
	}

	/**
	 * Get Data component in a long form (extend recursively all the children) 
	 * @return
	 */
	public UIComponent getLongDynamicDataComponent(){
		UIComponent comp = new UIComponent(UI_ID_LST);
		
		for (int i=0; i<conditionWrapperObjectVector.size(); i++) {
			AnalyzerConditionWrapperObject condobj = conditionWrapperObjectVector.get(i);
			comp.addSubComponent(condobj.getLongDynamicDataComponent());
		}
		return comp;
	}	
	
	/**
	 * Auto detect for brief/long form
	 * @param component
	 * @return
	 */
	public void setListFromUIComponent(
			UIComponent component){
		
		for (int i=0; i<component.getSubComponentCount(); i++){
			UIComponent subcomp = component.getSubComponent(i);
			if (subcomp.getComponentID()==AnalyzerPreConditionWrapperObject.UI_ID_PRECONDITIONOBJ){
				AnalyzerPreConditionWrapperObject condwrapper = null;
				if (subcomp.getValueUIObject()==null){
					// long form (recursively)
					condwrapper = AnalyzerPreConditionWrapperObject.createPreConditionObjectFromUIComponent(subcomp);
					add(condwrapper);					
				} else{
					// brief form
					try {
						String condwrapperstr = subcomp.getTextFromValueUIObject();
						condwrapper = AnalyzerPreConditionWrapperObject.parse(
								new StringTokenizer(condwrapperstr, AnalyzerEvent.EVENT_SEPERATOR_TOKEN),
								null);
					} catch (EventParsingException e){
						System.out.println("ERROR: invalid condwrapper string" + e);
					}					
				}
			} else{
				System.out.println("ERROR: Invalid UIComponent, expecting UI_ID_PRECONDITIONOBJ");
			}
		}
	}
	
	public void parse(StringTokenizer st,
			HashMap<String,AnalyzerObject> analyzerobjmap)
				throws EventParsingException{
		while (st.hasMoreTokens()){
			// long condidx = AnalyzerEvent.parseLong(st);		// this field never used, to be removed from the Log in the future
			String tagName = st.nextToken();
			if (AnalyzerPreConditionWrapperObject.UI_ID_PRECONDITIONOBJ.getLogOpenTag().equals(tagName)){
				AnalyzerPreConditionWrapperObject condobj = AnalyzerPreConditionWrapperObject.parse(st, analyzerobjmap);
				conditionWrapperObjectVector.add(condobj);
			} else if (UI_ID_LST.getLogCloseTag().equals(tagName)) return;
			else throw new EventParsingException(EventParsingException.INVALID_TAG);	
		}
		throw new EventParsingException(EventParsingException.CLOSE_TAG_EXPECT);  
	}
	
	public String toLogString(){
		// if (conditionWrapperObjectVector.size()<=0) return null;
		StringBuilder sb = new StringBuilder();
		for (int i=0; i<conditionWrapperObjectVector.size(); i++) {
			AnalyzerConditionWrapperObject condobj = conditionWrapperObjectVector.get(i);
			// sb.append(i);
			// sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(condobj.getComponentID().getLogOpenTag());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(condobj.toLogString());	// this thing must end with EVENT_SEPERATOR_TOKEN
		}
		
		sb.append(UI_ID_LST.getLogCloseTag());
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		return sb.toString();
	}
}
