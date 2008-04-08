package analyzer.object;

import java.util.StringTokenizer;

import analyzer.event.AnalyzerEvent;
import analyzer.event.EventParsingException;
import analyzer.gui.UIComponent;
import analyzer.gui.UIComponentType;

/**
 * @author Nam Nguyen
 *  
 */
public class AnalyzerObjectHelper {
	public final static UIComponentType UI_ID_ANA_OBJ = new UIComponentType("ao", "/ao", null);
	public final static UIComponentType UI_ID_ANA_OBJ_ID = new UIComponentType("id", null, "ID");
	public final static UIComponentType UI_ID_ANA_OBJ_TYPE = new UIComponentType("typ", null, "Type");
	public final static UIComponentType UI_ID_ANA_OBJ_ATTR = new UIComponentType("atr", null, "Atttribute");

	/**
	 * Get data component in a brief form (don't expand the children)
	 * @param anaobj
	 * @return
	 */
	public static UIComponent getBriefDynamicDataComponent(AnalyzerObject anaobj){
		UIComponent comp = new UIComponent(UI_ID_ANA_OBJ);
		
		comp.addSubComponent(new UIComponent(UI_ID_ANA_OBJ_ID, anaobj.getAnalyzerObjectID()));
		AnalyzerObjectType objtyp = anaobj.getAnalyzerObjectType();
		if (objtyp!=null) 
			comp.addSubComponent(new UIComponent(UI_ID_ANA_OBJ_TYPE, objtyp.toString()));
		if (anaobj.getAnalyzerObjectAttribute()!=null)
			comp.addSubComponent(new UIComponent(UI_ID_ANA_OBJ_ATTR, anaobj.getAnalyzerObjectAttribute()));
		return comp;
	}	
	

	/**
	 * @param labelclass
	 * @param valueclass
	 * @return
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 */
	public static UIComponent getBriefStaticUIComponent(Class labelclass, Class valueclass) 
		throws InstantiationException, IllegalAccessException{
		UIComponent comp = new UIComponent(UI_ID_ANA_OBJ);		
		comp.addSubComponent(new UIComponent(UI_ID_ANA_OBJ_ID, labelclass, valueclass));
		comp.addSubComponent(new UIComponent(UI_ID_ANA_OBJ_TYPE, labelclass, valueclass));	
		// comp.addSubComponent(new UIComponent(UI_ID_ANA_OBJ_ATTR, labelclass, valueclass));		
		return comp;
	}	

	/**
	 * @param st: String Tokenizer with preset seperator
	 * @return AnalyzerObject
	 * @throws EventParsingException
	 */
	public static AnalyzerObject parse(StringTokenizer st)
				throws EventParsingException{
		DefaultStatelessAnalyzerObject anaobj = new DefaultStatelessAnalyzerObject();
		while (st.hasMoreTokens()){
			String tagName = st.nextToken();
			if (UI_ID_ANA_OBJ_ID.getLogOpenTag().equals(tagName)){
				anaobj.setAnalyzerObjectID(AnalyzerEvent.parseString(st));
			} else if (UI_ID_ANA_OBJ_TYPE.getLogOpenTag().equals(tagName)){
				anaobj.setAnalyzerObjectType(AnalyzerObjectType.parseObjectType(st));
			} else if (UI_ID_ANA_OBJ_ATTR.getLogOpenTag().equals(tagName)){
				anaobj.setAnalyzerObjectAttribute(AnalyzerEvent.parseString(st));
			} else if (UI_ID_ANA_OBJ.getLogCloseTag().equals(tagName)){
				return anaobj;
			}
		}
		throw new EventParsingException(EventParsingException.CLOSE_TAG_EXPECT); 
	}

	/**
	 * the string representation of this analyzerobject with tags name
	 * normally used to output to logfile
	 * 
	 * @return
	 */
	public static String toLogString(AnalyzerObject anaobj) {
		StringBuilder sb = new StringBuilder();
		
		if (anaobj.getAnalyzerObjectID()!=null) {
			sb.append(UI_ID_ANA_OBJ_ID.getLogOpenTag());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(anaobj.getAnalyzerObjectID());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		}
		
		if (anaobj.getAnalyzerObjectType()!=null) {
			sb.append(UI_ID_ANA_OBJ_TYPE.getLogOpenTag());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(anaobj.getAnalyzerObjectType());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		}
		
		if (anaobj.getAnalyzerObjectAttribute()!=null){
			sb.append(UI_ID_ANA_OBJ_ATTR.getLogOpenTag());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			sb.append(anaobj.getAnalyzerObjectAttribute());
			sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
			
		}
		sb.append(UI_ID_ANA_OBJ.getLogCloseTag());
		sb.append(AnalyzerEvent.EVENT_SEPERATOR_TOKEN);
		return sb.toString();
	}	
}
