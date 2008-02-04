package analyzer.log.processor;

import java.io.PrintWriter;
import java.util.*;
import analyzer.event.*;
import analyzer.log.LogEntry;
import analyzer.log.LogEntryObject;
import analyzer.log.StackTraceWrapper;
import analyzer.log.io.TraceLogger;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectType;
import analyzer.object.AnalyzerObjectTypeHashMap;


public class LogProcessor {
	Vector<LogEntry> logEntryList;
	
	// HashMap<AnalyzerEventType, HashSet<String>> analyzerObjectTypeMap;
	
	// all analyzer events
	EnhancedAnalyzerEventList analyzerEventList = null;
	
	// analyzer object map by its ID
	HashMap<String,AnalyzerObject> analyzerObjectMap = null;
	
	// map of creation event for each analyzerObject
	HashMap<AnalyzerObject, AnalyzerEvent> analyzerObjectCreationMap = null;
	
	// list of object type, each object type has all object instances' ID
	AnalyzerObjectTypeHashMap<HashSet<String>> analyzerObjectTypeMap;
	
	// list of analyzer event type, each type contains all analyzer instances
	AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>> analyzerEventTypeMap;
	
	public LogProcessor(){
		logEntryList = new Vector<LogEntry>(100);
		
		analyzerEventList = new EnhancedAnalyzerEventList();		
		analyzerObjectMap = new HashMap<String,AnalyzerObject>(1000);
		analyzerObjectCreationMap = new HashMap<AnalyzerObject, AnalyzerEvent>(1000);
		analyzerObjectTypeMap = new AnalyzerEventTypeHashMap<HashSet<String>>(100);
		analyzerEventTypeMap = new AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>>(100); 
	}
	
	public void reset(){
		logEntryList.clear();
		analyzerEventList.reset();
		analyzerObjectMap.clear();
		analyzerObjectCreationMap.clear();
		analyzerObjectTypeMap.clear();
		analyzerEventTypeMap.clear();
	}
	
	/**
	 * Get the list of all analyzer events
	 * @return
	 */
	public EnhancedAnalyzerEventList getAnalyzerEventList(){
		return analyzerEventList;
	}
	
	/**
	 * Get a map of all analyzer objects indexed by its ID
	 * @return
	 */
	public HashMap<String,AnalyzerObject> getAnalyzerObjectMap(){
		return analyzerObjectMap;
	}
	
	/**
	 * Get map of corresponding creation event for each analyzer object
	 * @return
	 */
	public HashMap<AnalyzerObject, AnalyzerEvent> getAnalyzerObjectCreationMap(){
		return analyzerObjectCreationMap;
	}
	
	/**
	 * Get the correspoding creation event of an object
	 * 
	 * @param anaobj:		the object
	 * @return:				the event that created the object
	 */
	public AnalyzerEvent getCreationAnalyzerEventForObject(AnalyzerObject anaobj){
		return getAnalyzerObjectCreationMap().get(anaobj);
	}
	
	public AnalyzerEvent getCreationAnalyzerEventForObjectByUID(String uid){
		return getAnalyzerObjectCreationMap().get(getAnalyzerObjectMap().get(uid));
	}
	
	/**
	 * Map of all object type, each element contain a hashset of all instances
	 * belong to that type.
	 * 
	 * @return
	 */
	public AnalyzerObjectTypeHashMap<HashSet<String>> getObjectTypeMap(){
		return analyzerObjectTypeMap;
	}
	
	/**
	 * Map of all event types, each element contain a vector of all event instance
	 * belonging to that event type
	 * 
	 * @return
	 */
	public AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>> getEventTypeMap(){
		return analyzerEventTypeMap;
	}

	/**
	 * Add the new entry to the AnalyzerObjectType hashmap, 
	 * AnalyzerEventType hash map, analyzerEventList and
	 * subEventList
	 * 
	 * @param logEntry:		new entry to be added
	 * @param subEventList:	extra event list (usually for each descriptor)
	 */
	public void addLogEntry(LogEntry logEntry, EnhancedAnalyzerEventList subEventList){
		logEntryList.add(logEntry);
		LogEntryObject logEntryObject = logEntry.getLogEntryObject();
		if (logEntryObject!=null) {
			if (logEntryObject instanceof AnalyzerEvent){
				analyzerEventList.add((AnalyzerEvent) logEntryObject);
				subEventList.add((AnalyzerEvent) logEntryObject);				
				addToObjectAndEventMap((AnalyzerEvent) logEntryObject);
			}
		}
	}
	
	/**
	 * @param anaEvent: add a new analyzerEvent instance 
	 * by updating objectmap, objecttype and analyzereventtype
	 * 
	 */
	public void addToObjectAndEventMap(AnalyzerEvent anaEvent){
		addToObjectMap(anaEvent.getProducer());
		addToObjectMap(anaEvent.getSender());
		addToObjectMap(anaEvent.getReceiver());
		addToObjectMap(anaEvent.getFinalReceiver());
				
		if (anaEvent.getEventType()!=null){
			addToEventMap(anaEvent.getEventType(), anaEvent);
			if ((anaEvent.getEventStatus()==AnalyzerEvent.EVENTSTATUS_CREATED) && 
					(anaEvent.getReceiver()!=null)){
				// when the created object is an event, then the event is stored in the
				// event type, not in the receiver, that is when the receiver can be null
				// Here we only interested in the creation of a normal object (not the creation of 
				// an event)
				
				// the created object is in the receiver field
				// make sure that if it's in the map (cuz an object may have
				// several coressponding created event (from nested constructors)
				AnalyzerEvent prevevt = analyzerObjectCreationMap.get(anaEvent.getReceiver());
				if (prevevt==null){
					// first one
					analyzerObjectCreationMap.put(anaEvent.getReceiver(), anaEvent);
				} else {
					// there is one creation event for this object before
					if (prevevt.getDirectPreCondEventWrapperList().size()<=0){
						// the previous event doesn't have precondition
						if (anaEvent.getDirectPreCondEventWrapperList().size()<=0){
							// and the new one doesn't have precondition either
							if (prevevt.getProducer()!=null){
								// but the previous event has a producer (outer constructor)
								if ((anaEvent.getProducer()!=null)
										&& (!anaEvent.getProducer().equals(prevevt.getProducer()))){
									// and the new one also has a producer and both
									// producer are different (also another outer constructor)
									System.out.println("LogProccessor: Detecting 2 generation events for a single object that both important (contain producer) with SID");
									System.out.println(prevevt.getSelfGeneratedEventID());
									System.out.println(anaEvent.getSelfGeneratedEventID());
									System.out.println("receiver ID:");
									System.out.println(prevevt.getReceiverID());
								}								
							} else{
								// the previous event doesn't have a producer --> probably not important
								// so override it
								analyzerObjectCreationMap.put(anaEvent.getReceiver(), anaEvent);
							}
						} else{
							// and the new one has precondition so override it
							analyzerObjectCreationMap.put(anaEvent.getReceiver(), anaEvent);							
						}
					} else {
						// the previous one has precondition so it is important
						if (anaEvent.getDirectPreCondEventWrapperList().size()>0){
							// the new one also has precondition, so it is also important
							System.out.println("LogProccessor: Detecting 2 generation events for a single object that both important");

							System.out.println("receiver ID:");
							System.out.println(prevevt.getReceiverID());
							
							StackTraceWrapper stackwrapper = TraceLogger.findStackTraceForEvent(prevevt);
							if (stackwrapper!=null) stackwrapper.print(new PrintWriter(System.out));
							System.out.println(stackwrapper.getStackTraceString());
							stackwrapper = TraceLogger.findStackTraceForEvent(anaEvent);
							if (stackwrapper!=null) stackwrapper.print(new PrintWriter(System.out));
							System.out.println(stackwrapper.getStackTraceString());
							
							analyzerObjectCreationMap.put(anaEvent.getReceiver(), anaEvent);
						}
					} // else
				} // else
			} // if (created event)
		} // if eventype not null
	}
	
	public void addToObjectMap(AnalyzerObject obj){
		if (obj==null) return;
		addToObjectMap(obj.getAnalyzerObjectType(), obj.getAnalyzerObjectID());
	}
	
	public void addToObjectMap(AnalyzerObjectType objectType, String obj){
		HashSet<String> objectMap = analyzerObjectTypeMap.get(objectType);
		if (objectMap==null) {
			objectMap = new HashSet<String>();
			analyzerObjectTypeMap.put(objectType, objectMap);
		}
		if (!objectMap.contains(obj)) objectMap.add(obj);
	}
	
	public void addToEventMap(AnalyzerEventType eventType, AnalyzerEvent event){
		Vector<AnalyzerEvent> eventList = analyzerEventTypeMap.get(eventType);
		if (eventList==null){
			eventList = new Vector<AnalyzerEvent>();
			analyzerEventTypeMap.put(eventType, eventList);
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

