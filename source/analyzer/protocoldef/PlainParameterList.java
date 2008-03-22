package analyzer.protocoldef;

import java.io.Serializable;
import java.util.Vector;

import analyzer.event.AnalyzerEvent;

public class PlainParameterList extends Vector<PlainParameter> implements Serializable{
	/**
	 * 
	 */
	private static final long serialVersionUID = -2465615893568257135L;

	public PlainParameterList(){
		
	}
	
	public PlainParameter getParameter(String paramname){
		if (paramname==null) return null;
		for (int i=0; i<size(); i++){
			PlainParameter p = get(i);
			if (paramname.equals(p.name)) return p;
		}
		return null;		
	}
	
	public String getCodeID(){
		PlainParameter p = getParameter(AnalyzerEvent.UI_ID_CODE_ID.getUIDisplayName());
		if (p==null) return null;
		else return p.value;
	}
	
	public String getEventTemplateID(){
		PlainParameter p = getParameter(EventTemplateHelper.UI_ID_EVENT_TEMPLATE_ID.getUIDisplayName());
		if (p==null) return null;
		else return p.value;
	}
}
