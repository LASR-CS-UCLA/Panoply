package analyzer.protocoldef;

import java.io.*;

public class UICommand implements Serializable{
	/**
	 * 
	 */
	private static final long serialVersionUID = 8191437847589715283L;
	
	public static String APP_TO_FRONT = "APP2FRONT";
	public static String SHOW_TRANSITION_EVENT = "SHOWTRANSEVT";
	public static String ARGO_OVERRIDE_EVT_TEMPLATE = "ARGOOVREVTTEMPLATE";
	String command;
	Object attachment;
	
	public UICommand(String cmd, Object attch){
		command = cmd;
		attachment = attch;
	}
	
	public String getCommand(){
		return command;
	}
	
	public Object getAttachment(){
		return attachment;
	}
	
	public boolean checkCommand(String cmd){
		if (command==null){
			if (cmd==null) return true;
			else return false;
		} else return command.equals(cmd);
	}
}
