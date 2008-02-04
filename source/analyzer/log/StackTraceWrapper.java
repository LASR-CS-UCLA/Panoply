package analyzer.log;

import java.io.PrintWriter;
import java.util.*;
import analyzer.object.AnalyzerObject;
import panoply.utils.debug.*;

public class StackTraceWrapper implements LogEntryObject{
	public static String ModuleName = "StackTraceWrapper";
	
	String eventSID = null;
	Vector<String> stackTraceString = null;
	public final static String STACK_SEPERATOR_TOKEN = "^";
	
	public StackTraceWrapper(String eventsid, StackTraceElement[] stacktraceelem){
		eventSID = eventsid;
		if (stacktraceelem==null) stackTraceString = null;
		else {
			stackTraceString = new Vector<String>();
			for (int i=0; i<stacktraceelem.length; i++){
				stackTraceString.add(stacktraceelem[i].toString());
			}
		}
	}
	
	/* (non-Javadoc)
	 * @see analyzer.log.LogEntryObject#getTimestamps()
	 */
	public long getTimestamps() {
		// TODO Auto-generated method stub
		return 0;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.log.LogEntryObject#reset()
	 */
	public void reset(){
		eventSID = null;
		stackTraceString = null;
	}

	/* (non-Javadoc)
	 * @see analyzer.log.LogEntryObject#parse(java.lang.String, java.util.HashMap)
	 */
	public boolean parse(String line, HashMap<String, AnalyzerObject> analyzerobjmap) {
		// TODO Auto-generated method stub
		if (line==null) return false;
		StringTokenizer st = new StringTokenizer(line, STACK_SEPERATOR_TOKEN);
		if (!st.hasMoreTokens()){
			if (Debug.on){
				Debug.print(ModuleName, Debug.WARNING, "Parse stack trace error for " + line);
			}
			return false;
		}
		eventSID = st.nextToken();
		stackTraceString = new Vector<String>();
		
		while (st.hasMoreTokens()){
			stackTraceString.add(st.nextToken());
		}
		return true;
	}

	/* (non-Javadoc)
	 * @see analyzer.log.LogEntryObject#print(java.io.PrintWriter)
	 */
	public void print(PrintWriter writer) {
		// TODO Auto-generated method stub
		writer.print(eventSID);
		writer.print(STACK_SEPERATOR_TOKEN);		
		for (int i=0; i<stackTraceString.size(); i++){
			writer.print(stackTraceString.get(i));
			writer.print(STACK_SEPERATOR_TOKEN);
		}
	}
	
	public boolean isSIDMatched(String sid){
		if (sid==null) return false;
		return sid.equals(eventSID);
	}
	
	public Vector<String> getStackTraceString(){
		return stackTraceString;
	}
}
