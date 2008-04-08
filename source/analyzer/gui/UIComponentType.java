package analyzer.gui;

public class UIComponentType {	
	String logOpenTag = null;
	String logCloseTag = null;
	String UIDisplayName = null;
	
	public UIComponentType(String logopentag, String uidisplayname){
		logOpenTag = logopentag;
		UIDisplayName = uidisplayname;
	}
	
	public UIComponentType(String logopentag, String logclosetag, String uidisplayname){
		logOpenTag = logopentag;
		logCloseTag = logclosetag;
		UIDisplayName = uidisplayname;
	}
	
	public String getLogOpenTag(){
		return logOpenTag;
	}
	
	public String getLogCloseTag(){
		return logCloseTag;
	}
	
	public String getUIDisplayName(){
		return UIDisplayName;
	}
}
