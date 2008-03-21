package analyzer.protocoldef;

import java.util.Iterator;

import org.omg.uml.behavioralelements.statemachines.EventTemplate;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.foundation.datatypes.Expression;

import analyzer.LogUIComponent;
import analyzer.UIComponent;

public class EventTemplateHelper {
	public final static LogUIComponent UI_ID_DEF_ANA_EVENT = new LogUIComponent(null, null);
	public static UIComponent getBriefDynamicDataComponent(EventTemplate evttmp){
		UIComponent datacomp = new UIComponent(UI_ID_DEF_ANA_EVENT);
    	Iterator<Parameter> iterator = evttmp.getParameter().iterator();
    	while (iterator.hasNext()) {
    		Parameter param = iterator.next();
    		Expression exp = param.getDefaultValue();
    		if ((exp==null) || (exp.getBody()==null)) continue;
    		String paramvalue = exp.getBody().trim();
    		if (paramvalue.isEmpty()) continue;
    		
    		LogUIComponent componentid = new LogUIComponent(null, null, param.getName());
    		datacomp.addSubComponent(new UIComponent(componentid, paramvalue));
    	}
    	return datacomp;
	}
}
