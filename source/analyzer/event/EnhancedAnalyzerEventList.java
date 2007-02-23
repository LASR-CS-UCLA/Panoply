package analyzer.event;

import java.util.*;

public class EnhancedAnalyzerEventList {
	Vector<AnalyzerEvent> eventVector = null;
	HashMap<String, AnalyzerEvent> eventMap = null;
	
	public EnhancedAnalyzerEventList(){
		eventVector = new Vector<AnalyzerEvent>();
		eventMap = new HashMap<String, AnalyzerEvent>();
	}
	
	public Vector<AnalyzerEvent> getEventVector(){
		return eventVector;
	}
	
	public void add(AnalyzerEvent event){
		eventVector.add(event);
		eventMap.put(event.getSelfGeneratedEventID(), event);
	}
	
	public AnalyzerEvent findEventBySelfGenEventID(String sgeid){
		return eventMap.get(sgeid);
	}
}
