package analyzer.log.processor;

import java.util.*;
import analyzer.AnalyzerObject;
import analyzer.AnalyzerObjectType;
import analyzer.AnalyzerObjectTypeHashMap;
import analyzer.event.*;
import analyzer.log.LogEntry;
import analyzer.log.LogEntryObject;


public class LogProcessor {
	Vector<LogEntry> logEntryList;
	
	// HashMap<AnalyzerEventType, HashSet<String>> analyzerObjectTypeMap;
	
	// analyzer object map by its ID
	HashMap<String,AnalyzerObject> analyzerObjectMap = null;
	
	// list of object type, each object type has all object instances' ID
	AnalyzerObjectTypeHashMap<HashSet<String>> analyzerObjectTypeMap;
	
	// list of analyzer event type, each type contains all analyzer instances
	AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>> analyzerEventTypeMap;
	
	public LogProcessor(){
		logEntryList = new Vector<LogEntry>(100);
		
		analyzerObjectMap = new HashMap<String,AnalyzerObject>(1000);
		analyzerObjectTypeMap = new AnalyzerEventTypeHashMap<HashSet<String>>(100);
		analyzerEventTypeMap = new AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>>(100); 
	}
	
	public void reset(){
		logEntryList.clear();
		analyzerObjectMap.clear();
		analyzerObjectTypeMap.clear();
		analyzerEventTypeMap.clear();
	}
	
	public HashMap<String,AnalyzerObject> getAnalyzerObjectMap(){
		return analyzerObjectMap;
	}
	
	public AnalyzerObjectTypeHashMap<HashSet<String>> getObjectTypeMap(){
		return analyzerObjectTypeMap;
	}
	
	public AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>> getEventTypeMap(){
		return analyzerEventTypeMap;
	}
	
	/**
	 * @param logEntry: logEntry to be added
	 * Add the logEntry, update the AnalyzerObjectType hashmap and AnalyzerEventType hash map
	 * 
	 */
	public void addLogEntry(LogEntry logEntry, EnhancedAnalyzerEventList enhancedEventList){
		logEntryList.add(logEntry);
		LogEntryObject logEntryObject = logEntry.getLogEntryObject();
		if (logEntryObject!=null) {
			if (logEntryObject instanceof AnalyzerEvent){
				enhancedEventList.add((AnalyzerEvent) logEntryObject);
				addAnalyzerEventEntry((AnalyzerEvent) logEntryObject);
			}
		}
	}
	
	/**
	 * 
	 * @param anaEvent: add a new analyzerEvent instance 
	 * by updating objecttype and analyzereventtype
	 * 
	 */
	public void addAnalyzerEventEntry(AnalyzerEvent anaEvent){
		addObject(anaEvent.getProducer());
		addObject(anaEvent.getSender());
		addObject(anaEvent.getReceiver());
		addObject(anaEvent.getFinalReceiver());
				
		if (anaEvent.getEventType()!=null){
			addEvent(anaEvent.getEventType(), anaEvent);
		}
	}
	
	public void addObject(AnalyzerObject obj){
		if (obj==null) return;
		addObject(obj.getAnalyzerObjectType(), obj.getAnalyzerObjectID());
	}
	
	public void addObject(AnalyzerObjectType objectType, String obj){
		HashSet<String> objectMap = analyzerObjectTypeMap.get(objectType);
		if (objectMap==null) {
			objectMap = new HashSet<String>();
			analyzerObjectTypeMap.put(objectType, objectMap);
		}
		if (!objectMap.contains(obj)) objectMap.add(obj);
	}
	
	public void addEvent(AnalyzerEventType objectType, AnalyzerEvent event){
		Vector<AnalyzerEvent> eventList = analyzerEventTypeMap.get(objectType);
		if (eventList==null){
			eventList = new Vector<AnalyzerEvent>();
			analyzerEventTypeMap.put(objectType, eventList);
		}
		eventList.add(event);
	}
	
	/*
	public Vector<AnalyzerEvent> findEventByUserDefinedID(String udid){
		Vector<AnalyzerEvent> resultEventList = new Vector<AnalyzerEvent>();
		for (int i=0; i<logEntryList.size();i++){
			LogEntryObject logEntryObject = logEntryList.get(i).getLogEntryObject();
			if (logEntryObject instanceof AnalyzerEvent){
				
			}
		}
		return resultEventList;
	}
	*/
	
	public void print(){
		System.out.println("Number of Log entry = " + logEntryList.size());

		for (AnalyzerObjectType objectType : analyzerObjectTypeMap.keySet()) {
			Object[] objectList = analyzerObjectTypeMap.get(objectType).toArray();
			System.out.println("Object Type "+objectType + " "+objectList.length);
		}
			
		for (AnalyzerObjectType eventType : analyzerEventTypeMap.keySet()) {
			Vector<AnalyzerEvent> eventList = analyzerEventTypeMap.get(eventType);
			System.out.println("Event Type "+eventType+" "+eventList.size());
		}
		
		/*
		for (AnalyzerEventType objectType : analyzerObjectTypeMap.keySet()) {
			String[] objectList = (String[]) analyzerObjectTypeMap.get(objectType).toArray();
			System.out.println("Object Type "+objectType);
			for (int i=0; i<objectList.length; i++)
				System.out.println("\t"+objectList[i]);
		}
			
		for (AnalyzerEventType eventType : analyzerEventTypeMap.keySet()) {
			Vector<AnalyzerEvent> eventList = analyzerEventTypeMap.get(eventType);
			System.out.println("Event Type "+eventType);
			for (int i=0; i<eventList.size(); i++)
				System.out.println("\t"+eventList.get(i));
		}
		*/
	}
}

