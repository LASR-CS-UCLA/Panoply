package analyzer;

public class LogUIComponent {	
	String logOpenTag = null;
	String logCloseTag = null;
	String UIDisplayName = null;
	
	public LogUIComponent(String logopentag, String uidisplayname){
		logOpenTag = logopentag;
		UIDisplayName = uidisplayname;
	}
	
	public LogUIComponent(String logopentag, String logclosetag, String uidisplayname){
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
