package analyzer.log;

import java.util.HashMap;
import java.util.StringTokenizer;
import java.util.Vector;
import analyzer.event.AnalyzerEvent;
import analyzer.event.EventParsingException;
import analyzer.gui.UIComponent;
import analyzer.gui.UIComponentType;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectHelper;
import analyzer.object.DefaultStatelessAnalyzerObject;

public class AnalyzerEventParameter {
	public final static UIComponentType UI_ID_EVENT_PARAM = new UIComponentType("xp", "/xp", "Param");
	public final static UIComponentType UI_ID_EVENT_PARAM_NAME = new UIComponentType("n", "Name");
	public final static UIComponentType UI_ID_EVENT_PARAM_VALUE = new UIComponentType("v", "Value");
		
	String name = null;
	AnalyzerObject value = null;
	Vector<AnalyzerEventParameter> subParameterList = new Vector<AnalyzerEventParameter>();
	
	public AnalyzerEventParameter(){
	}
	
	public AnalyzerEventParameter(String aname, Object avalue){
		name = aname;
		if (!(avalue instanceof AnalyzerObject)){
			value = DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(avalue);
		} else	value = (AnalyzerObject) avalue;
	}

	/**
	 * Get data component in a brief form (don't expand the children)
	 * @return
	 */
	public UIComponent getBriefDynamicDataComponent(){
		UIComponent comp = new UIComponent(UI_ID_EVENT_PARAM);
		if (name!=null) comp.addSubComponent(new UIComponent(UI_ID_EVENT_PARAM_NAME, name));
		if (value!=null){
			UIComponent valuecomp = new UIComponent(UI_ID_EVENT_PARAM_VALUE);
			valuecomp.addSubComponent(AnalyzerObjectHelper.getBriefDynamicDataComponent(value));
			comp.addSubComponent(valuecomp);
		}
		
		for (int i=0; i<subParameterList.size(); i++){
			comp.addSubComponent(subParameterList.get(i).getBriefDynamicDataComponent());
		}
		
		return comp;
	}
	
	public void parse(StringTokenizer st,
			HashMap<String,AnalyzerObject> analyzerobjmap)
				throws EventParsingException{
		while (st.hasMoreTokens()){
			String tagName = st.nextToken();
			if (UI_ID_EVENT_PARAM_NAME.getLogOpenTag().equals(tagName)){
				name = AnalyzerEvent.parseString(st);
			} else if (UI_ID_EVENT_PARAM_VALUE.getLogOpenTag().equals(tagName)){
				value = AnalyzerObjectHelper.parse(st);
				if ((analyzerobjmap!=null) && (value!=null)){
					AnalyzerObject anaobj = analyzerobjmap.get(value.getAnalyzerObjectID());
					if (anaobj!=null) value = anaobj;
					else analyzerobjmap.put(value.getAnalyzerObjectID(), value);
				}
			} else if (UI_ID_EVENT_PARAM.getLogOpenTag().equals(tagName)){
				AnalyzerEventParameter subparam = parseStatic(st, analyzerobjmap);
				if (subparam!=null) subParameterList.add(subparam);
			} else if (UI_ID_EVENT_PARAM.getLogCloseTag().equals(tagName)) return;
			else throw new EventParsingException(EventParsingException.INVALID_TAG);	
		}
		throw new EventParsingException(EventParsingException.CLOSE_TAG_EXPECT);  
	}
	
	public static AnalyzerEventParameter parseStatic(StringTokenizer st,
			HashMap<String,AnalyzerObject> analyzerobjmap)
				throws EventParsingException{
		AnalyzerEventParameter param = new AnalyzerEventParameter();
		param.parse(st, analyzerobjmap);
		return param;
	}
	
	/*
	 * 
	 * Output the description of this event to file
	 * Should be called from TraceLogger
	 * 
	 */
	public String toLogString(){
		StringBuilder sb = new StringBuilder();
		if (name!=null){
			sb.append(UI_ID_EVENT_PARAM_NAME.getLogOpenTag());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(name);
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		}
		if (value!=null){
			sb.append(UI_ID_EVENT_PARAM_VALUE.getLogOpenTag());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(AnalyzerObjectHelper.toLogString(value));			
		}
		
		for (int i=0; i<subParameterList.size(); i++){
			sb.append(UI_ID_EVENT_PARAM.getLogOpenTag());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(subParameterList.get(i).toLogString());
		}
		sb.append(UI_ID_EVENT_PARAM.getLogCloseTag());
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		return sb.toString();
	}
	
	public String getName(){
		return name;
	}
	
	public AnalyzerObject getValue(){
		return value;
	}
	
	public void addSubParameter(String subpname, AnalyzerObject subpvalue){
		subParameterList.add(new AnalyzerEventParameter(subpname, subpvalue));
	}
	
	public void addSubParameter(AnalyzerEventParameter subparam){
		if (subparam!=null) subParameterList.add(subparam);
	}
	
	public void mergeSubParameter(AnalyzerEventParameter param){
		if (param==null) return;
		for (int i=0; i<param.getSubParameterCount(); i++){
			subParameterList.add(param.getSubParameter(i));
		}
	}
	
	public int getSubParameterCount(){
		return subParameterList.size();
	}
	
	public AnalyzerEventParameter getSubParameter(int index){
		return subParameterList.get(index);
	}
}
