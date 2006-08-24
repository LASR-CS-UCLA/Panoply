package analyzer;

import java.util.*;
import analyzer.event.*;
import analyzer.log.LogEntry;
import analyzer.log.LogEntryObject;


public class LogProcessor {
	Vector<LogEntry> logEntryList;
	
	// HashMap<AnalyzerEventType, HashSet<String>> analyzerObjectTypeMap;
	AnalyzerEventTypeHashMap<HashSet<String>> analyzerObjectTypeMap;
	AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>> analyzerEventTypeMap;
	
	public LogProcessor(){
		logEntryList = new Vector<LogEntry>(100);
		// analyzerObjectTypeMap = new HashMap<AnalyzerEventType, HashSet<String>>(100);
		analyzerObjectTypeMap = new AnalyzerEventTypeHashMap<HashSet<String>>(100);
		analyzerEventTypeMap = new AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>>(100); 
	}
	
	public AnalyzerEventTypeHashMap<HashSet<String>> getObjectTypeMap(){
		return analyzerObjectTypeMap;
	}
	
	public AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>> getEventTypeMap(){
		return analyzerEventTypeMap;
	}
	
	public void addLogEntry(LogEntry logEntry){
		logEntryList.add(logEntry);
		LogEntryObject logEntryObject = logEntry.getLogEntryObject();
		if (logEntryObject!=null) {
			if (logEntryObject instanceof AnalyzerEvent){
				addAnalyzerEvent((AnalyzerEvent) logEntryObject);
			}
		}
	}
	
	public void addAnalyzerEvent(AnalyzerEvent anaEvent){
		if (anaEvent.eventProducer!=null){
			addObject(anaEvent.eventProducerType, anaEvent.eventProducer);
		}
		if (anaEvent.eventSender!=null){
			addObject(anaEvent.eventSenderType, anaEvent.eventSender);
		}
		if (anaEvent.eventReceiver!=null){
			addObject(anaEvent.eventReceiverType, anaEvent.eventReceiver);
		}
		if (anaEvent.eventFinalReceiver!=null){
			addObject(anaEvent.eventFinalReceiverType, anaEvent.eventFinalReceiver);
		}
		
		if (anaEvent.analyzerEventType!=null){
			addEvent(anaEvent.analyzerEventType, anaEvent);
		}
	}
	
	public void addObject(AnalyzerEventType objectType, String obj){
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
	
	public void print(){
		System.out.println("Number of Log entry = " + logEntryList.size());

		for (AnalyzerEventType objectType : analyzerObjectTypeMap.keySet()) {
			Object[] objectList = analyzerObjectTypeMap.get(objectType).toArray();
			System.out.println("Object Type "+objectType + " "+objectList.length);
		}
			
		for (AnalyzerEventType eventType : analyzerEventTypeMap.keySet()) {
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

