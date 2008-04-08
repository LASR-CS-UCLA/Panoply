package analyzer.log.processor;

import java.io.File;
import java.io.PrintWriter;
import java.util.*;


import analyzer.event.*;
import analyzer.log.LogDescriptor;
import analyzer.log.LogEntry;
import analyzer.log.LogEntryObject;
import analyzer.log.LogFragmentDescriptor;
import analyzer.log.StackTraceWrapper;
import analyzer.log.io.TraceLogger;
import analyzer.object.AnalyzerConditionWrapperObject;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectState;
import analyzer.object.AnalyzerObjectType;
import analyzer.object.AnalyzerObjectTypeHashMap;
import analyzer.object.AnalyzerPostConditionWrapperObject;
import analyzer.object.AnalyzerPreConditionWrapperObject;
import analyzer.object.FlatAnalyzerConditionWrapperList;
import analyzer.object.HierachyAnalyzerConditionWrapperList;


public class LogProcessor {
	// CONSTANT
	public static int UNBOUND_DEPTH_LEVEL_SEARCH = 10000;
	
	Vector<LogEntry> logEntryList;
	
	// list of all log descriptor to be analyzed
	// each descriptor represent a VM log contains multiple fragments
	protected Vector<LogDescriptor> logDescriptorList = null;
	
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
	
	protected boolean isTraceAllDoneFlag = false;
	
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
	
	public Vector<LogDescriptor> getLogDescriptorList(){
		return logDescriptorList;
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

	// *******************************************************************************
	// ************************* BEGIN IMPORT LOG ************************************
	// *******************************************************************************
	
	/**
	 * reset and import new data from desList
	 * 
	 * @param desList: list of files
	 */
	public void importLog(Vector<LogDescriptor> logDesVector) throws ParseFragmentException {
		reset();
		
		if ((logDesVector == null) || (logDesVector.size() == 0))
			return;
		logDescriptorList = (Vector) logDesVector;
		for (int i = 0; i < logDesVector.size(); i++) {
			add(logDesVector.get(i));
		}
		reconstructMissingCasualEvent();
		reconstructImplicitCreatorEvent();
	}
	
	/**
	 * @param ld
	 * process all fragments in a log descriptor ld
	 */
	public void add(LogDescriptor ld) throws ParseFragmentException {
		if ((ld == null) || (ld.getFragmentCount() == 0))
			return;
		for (int i = 0; i < ld.getFragmentCount(); i++) {
			add(ld.getFragmentAt(i));
		}
	}

	/**
	 * @param lfd
	 * process the fragment lfd by reading the file
	 */
	public void add(LogFragmentDescriptor lfd) throws ParseFragmentException{
		if (lfd == null) return;
		// get the coressponding fragment file
		File logFile = TraceLogger.verifyFileToRead(lfd.dirName, lfd.fileName, false);
		if (logFile == null){
			throw new ParseFragmentException("Parse error at " + lfd.dirName + "  " + lfd.fileName);
		}
	
		// parse the fragment files
		if (!TraceLogger.parseFile(logFile, 0, this, lfd, -1)) {
			throw new ParseFragmentException("Parse error at " + lfd.dirName + "  " + lfd.fileName);
		}
	}

	
	/**
	 * Reconstruct some missing causual events
	 * 1) e1 created o1
	 *    e2 sent or processed by o1
	 *    --> e1 cause e2
	 *    
	 * 2) e1 is caused by o1, then we subtitute o1 by the creation event of o1
	 *    
	 * Can be called right after the log is imported and before any trace command
	 */
	public void reconstructMissingCasualEvent(){
		Vector<AnalyzerEvent> evtlst = getAnalyzerEventList().getEventVector(); 
		for (int i=0; i<evtlst.size(); i++){
			AnalyzerEvent anaevt = evtlst.get(i);
			FlatAnalyzerConditionWrapperList precondwrapperlst = anaevt.getDirectPreCondEventWrapperList();
			// case 1
			if (precondwrapperlst.size()<=0){
				AnalyzerEvent creationevt = null;
				// found an event without precondition
				// try to create precondition by linking the creation of the object that cause the event
				switch(anaevt.getEventStatus()){
				case AnalyzerEvent.EVENTSTATUS_SENDING:
					// find the creation event for the sender of the anaevt
					creationevt = getAnalyzerObjectCreationMap().get(anaevt.getSender());
					if (creationevt!=null){
						anaevt.addDirectPreCondEvent(creationevt);
					} // if
					break;
				case AnalyzerEvent.EVENTSTATUS_PROCESSING:
				case AnalyzerEvent.EVENTSTATUS_PROCESSED:
					// find the creation event for the receiver(processor) of the anaevt
					creationevt = getAnalyzerObjectCreationMap().get(anaevt.getReceiver());
					if (creationevt!=null){
						anaevt.addDirectPreCondEvent(creationevt);
					} // if
					break;					
				} // switch
			} // if
			
			// case 2:
			for (int j=0; j<precondwrapperlst.size(); j++){
				AnalyzerConditionWrapperObject condwrapper = precondwrapperlst.get(j);
				AnalyzerObject condobj = condwrapper.getConditionObject();
				if (condobj==null) continue;
				if (!(condobj instanceof AnalyzerEvent)){
					// found a condition object which is not an analyzerevent
					// find if we can substitute it with a creation event
					AnalyzerEvent creationevt = getAnalyzerObjectCreationMap().get(condobj);
					if (creationevt!=null){
						condwrapper.setConditionObject(creationevt);
					}					
				} // if					
			} // for j
		} // for i
	}
	
	/**
	 * Reconstruct implicit creator of event
	 * For example:
	 * 		e1 created o1
	 * 		e2 created o2
	 * 		o1 sent e3 to o2
	 * 		(e1 & e2) --> e3
	 * 		    
	 * MUST be called after reconstructMissingCasualEvent to avoid duplicate
	 * Can be called right after the log is imported and before any trace command
	 */
	public void reconstructImplicitCreatorEvent(){
		Vector<AnalyzerEvent> evtlst = getAnalyzerEventList().getEventVector(); 
		for (int i=0; i<evtlst.size(); i++){
			AnalyzerEvent anaevt = evtlst.get(i);
			FlatAnalyzerConditionWrapperList directprecondwrapperlst = anaevt.getDirectPreCondEventWrapperList();
			FlatAnalyzerConditionWrapperList implicitprelst = new FlatAnalyzerConditionWrapperList();
			AnalyzerEvent creationevt = null;
			
			switch (anaevt.getEventStatus()){
			case AnalyzerEvent.EVENTSTATUS_SENDING:
				creationevt = getAnalyzerObjectCreationMap().get(anaevt.getSender());
				// only add if it's new
				if ((creationevt!=null)
						&& (directprecondwrapperlst.findCondition(creationevt)==null)){
					implicitprelst.addAsPreCond(creationevt);
				} // if
				break;
			case AnalyzerEvent.EVENTSTATUS_RECVED:
			case AnalyzerEvent.EVENTSTATUS_PROCESSED:
			case AnalyzerEvent.EVENTSTATUS_PROCESSING:
				creationevt = getAnalyzerObjectCreationMap().get(anaevt.getReceiver());
				// only add if it's new
				if ((creationevt!=null)
						&& (directprecondwrapperlst.findCondition(creationevt)==null)){
					implicitprelst.addAsPreCond(creationevt);
				} // if
				break;
			}	// switch
			anaevt.setImplicitCreatorPreCondEventWrapperLis(implicitprelst);
			if (creationevt!=null){
				AnalyzerObjectState postcondobjstate = new AnalyzerObjectState(
						anaevt.getSelfGeneratedEventID(),		// selfgeneventid
						"to-be-filled-later",					// logfilelocation
						"special-branch"						// branchversion
						);
				AnalyzerPostConditionWrapperObject postcondobj = new AnalyzerPostConditionWrapperObject(
						anaevt, postcondobjstate, null);
				FlatAnalyzerConditionWrapperList implicitpostlst = creationevt.getImplicitCreatorPostCondEventWrapperList();
				if (implicitpostlst==null){
					implicitpostlst = new FlatAnalyzerConditionWrapperList();
					creationevt.setImplicitCreatorPostCondEventWrapperLis(implicitpostlst);
				}
				implicitpostlst.addWithoutCheck(postcondobj);		
			}	// if
		} // for i
	}

	// *******************************************************************************
	// ************************* END IMPORT LOG **************************************
	// *******************************************************************************

	
	// *******************************************************************************
	// ************************* BEGIN SEARCH LOG ************************************
	// *******************************************************************************
	
	public LogFragmentDescriptor findLogFragmentDescriptor(String logfilelocation){
		String vmid = TraceLogger.getVMIDFromFileName(logfilelocation);
		LogDescriptor ld = findLogDescriptorByVMID(vmid);
		if (ld==null) {
			return null;
		}
		LogFragmentDescriptor lfd = ld.findFragmentByFileName(logfilelocation);
		return lfd;
	}
	
	public LogDescriptor findLogDescriptorByVMID(String vmid){
		if ((vmid==null) || (logDescriptorList==null) || (logDescriptorList.size()==0)) return null;
		for (int i=0; i<logDescriptorList.size();i++){
			LogDescriptor ld = logDescriptorList.get(i);
			if (vmid.equals(ld.getID())) return ld;
		}
		return null;
	}
	
	/**
	 * Find all events that matched the mask
	 * 
	 * @param mask		:			the mask
	 * @param sortOption:			the sort option
	 * @return	: 	vector of all found events
	 */
	public Vector<AnalyzerEvent> findEvent(AnalyzerEventMask mask, int sortOption){
		return findEvent(getLogDescriptorList(), mask, sortOption);
	}
	
	/**
	 * Find all events that matched the mask
	 * 
	 * @param logDescriptorList:	the list contains all events
	 * @param mask				:	the mask
	 * @return					: 	vector of all found events
	 */
	public static Vector<AnalyzerEvent> findEvent(
			Vector<LogDescriptor> logDescriptorList,
			AnalyzerEventMask mask,
			int sortOption){
		if (logDescriptorList == null) return null;
		
		// mask.getMaskDataComponent().print();
		
		Vector<AnalyzerEvent> matchedEventList = new Vector<AnalyzerEvent>();
		
		for (int i = 0; i < logDescriptorList.size(); i++) {
			LogDescriptor ld = logDescriptorList.get(i);
			for (int j = 0; j < ld.getFragmentCount(); j++){
				LogFragmentDescriptor lfd = ld.getFragmentAt(j);
				EnhancedAnalyzerEventList enhancedeventlist = (EnhancedAnalyzerEventList) lfd.getUserContent();
				Vector<AnalyzerEvent> allEventList = enhancedeventlist.getEventVector();
				for (int k=0; k<allEventList.size(); k++){
					AnalyzerEvent event = allEventList.get(k);
					if (mask.isMatched(event)) {
						AnalyzerEventMask.addEventToASortedList(
								matchedEventList, event, sortOption);
					}
				}	// eventList
			}	// ld: PanoplyLogDescriptor
		}	// logDescriptorList
		
		if (matchedEventList.size()==0) return null;
		return matchedEventList;
	}
	
	/**
	 * Find the event in logDescriptorList that matches the 
	 * objectstate (should be unqiue) specifed in the preconditionobject
	 * 
	 * @param preconditionobject	: contained the objectstate
	 * @param blacklist				: ignore event if it is already in blacklist 
	 * @return the event that matches
	 */
	public AnalyzerEvent findEvent(AnalyzerPreConditionWrapperObject preconditionobject, 
			Vector<AnalyzerEvent> blacklist){
		if (preconditionobject==null) return null;
		AnalyzerEvent anaevt = findEvent(preconditionobject.getAnalyzerObjectState(), blacklist, 
					preconditionobject);
		if (anaevt!=null) return anaevt;
		return getCreationAnalyzerEventForObjectByUID(preconditionobject.getAnalyzerObjectID());
	}
	
	
	/**
	 * Find the event in logDescriptorList that matches the objectstate (should be unqiue)
	 * 
	 * @param objectstate				: the state to look for
	 * @param blacklist					: ignore event if it is already in blacklist
	 * @param preconditionobject		: the condition object contained the state (optional)
	 * @param missingConditionObject	: add condition object if can't find the corresponding
	 * 										 event and not in the blacklist 
	 * @return the event that matches
	 */
	public AnalyzerEvent findEvent(AnalyzerObjectState objectstate, 
			Vector<AnalyzerEvent> blacklist,
			AnalyzerPreConditionWrapperObject preconditionobject){
		if (objectstate==null) {
			return null;
		}
		String logfilelocation = objectstate.getLogFileLocation();
		LogFragmentDescriptor lfd = findLogFragmentDescriptor(logfilelocation);
		if (lfd==null) {
			return null;
		}
		String selfgenID = objectstate.getSelfGenEventID(); 
		if (isinBlackList(selfgenID, blacklist)) return null;
		EnhancedAnalyzerEventList enhancedeventlist = (EnhancedAnalyzerEventList) lfd.getUserContent();
		return enhancedeventlist.findEventBySelfGenEventID(selfgenID);
	}
	
	/**
	 * Check if an event is in a blacklist
	 * 
	 * @param selfgenID:	self-generated event ID
	 * @param blacklist:	the blacklist
	 * @return
	 */
	public boolean isinBlackList(String selfgenID, Vector<AnalyzerEvent> blacklist){
		if ((selfgenID==null) || (blacklist==null) || (blacklist.size()<=0)) return false;
		for (int i=0; i<blacklist.size(); i++){
			if (selfgenID.equals(blacklist.get(i).getSelfGeneratedEventID())) return true;
		}
		return false;
	}


	/**
	 * Find all source events (events that do not contain any precondition objects)
	 * 
	 * @return the list contains all source events (null if no events)
	 */
	public EnhancedAnalyzerEventList findSourceEvents(){
		if (logDescriptorList==null) return null;
		EnhancedAnalyzerEventList sourceEventList = new EnhancedAnalyzerEventList();
		for (int i=0; i<logDescriptorList.size(); i++){
			findSourceEvents(logDescriptorList.get(i), sourceEventList);
		}
		if (sourceEventList.size()==0) return null;
		return sourceEventList;
	}
	
	/**
	 * Find all source events (events that do not contain any precondition objects)
	 * from PanoplyLogDescriptor
	 * 
	 * @param ld				: log descriptor
	 * @param sourceEventList	: found events will be added to this list
	 */
	protected void findSourceEvents(LogDescriptor ld, 
			EnhancedAnalyzerEventList sourceEventList){
		for (int i=0; i<ld.getFragmentCount(); i++){
			LogFragmentDescriptor lfd = ld.getFragmentAt(i);
			findSourceEvents(lfd, sourceEventList);
		}
	}
	
	/**
	 * Find all source events (events that do not contain any precondition objects)
	 * from PanoplyLogFragmentDescriptor
	 * 
	 * @param lfd				: log fragment descriptor
	 * @param sourceEventList	: found events will be added to this list
	 */
	protected void findSourceEvents(LogFragmentDescriptor lfd, 
			EnhancedAnalyzerEventList sourceEventList){
		EnhancedAnalyzerEventList enhancedeventlist = (EnhancedAnalyzerEventList) lfd.getUserContent();
		
		Vector<AnalyzerEvent> eventlst = enhancedeventlist.getEventVector();
		for (int i=0; i<eventlst.size(); i++){
			AnalyzerEvent event = eventlst.get(i);
			if (!event.isContainedAnyDirectPreCondEvent()) sourceEventList.add(event);
		}		
	}

	// *******************************************************************************
	// ************************* END SEARCH LOG **************************************
	// *******************************************************************************
	
	
	
	// **********************************************************************************
	// ************************* BEGIN TRACE ALL LOG ************************************
	// **********************************************************************************
	
	public boolean isTraceAllDone(){
		return isTraceAllDoneFlag;
	}
	
	/**
	 * Trace and establish all link for pre/post conditions for all events
	 * 
	 */
	public Vector<AnalyzerPreConditionWrapperObject> traceAllEvent(){
		Vector<AnalyzerPreConditionWrapperObject> missingconditionobject = 
			new Vector<AnalyzerPreConditionWrapperObject>();
		
		traceImmPreCondEvent(missingconditionobject);
		updatePreCondEventCausalLength();		
		updatePostCondEventCausalLength();	
		buildHierachyCondition();
		createAutoLayerForSameEventFlow();
		return missingconditionobject;
	}
	
	/**
	 * Trace 1 level (setup link to the immediate) precondition objects for all
	 * events contained in logDescriptorList (since all objects
	 * are traced --> effectively all links with all level are setup as well)
	 * 
	 * @param missingconditionobject: events cannot be found due to missing log
	 */
	public void traceImmPreCondEvent(Vector<AnalyzerPreConditionWrapperObject> missingconditionobject){
		if (logDescriptorList==null) return;
		for (int i=0; i<logDescriptorList.size(); i++){
			traceImmPreCondEvent(logDescriptorList.get(i), missingconditionobject);			
		}
		isTraceAllDoneFlag = true;
	}
	
	/**
	 * Trace 1 level (setup link to the immediate) precondition objects for all
	 * events contained in a log ld
	 * 
	 * @param ld					: log descriptor contained all events to be traced
	 * @param missingconditionobject: events cannot be found due to missing log
	 */
	protected void traceImmPreCondEvent(LogDescriptor ld,
			Vector<AnalyzerPreConditionWrapperObject> missingconditionobject){
		for (int i=0; i<ld.getFragmentCount(); i++){
			LogFragmentDescriptor lfd = ld.getFragmentAt(i);
			traceImmPreCondEvent(lfd, missingconditionobject);
		}
	}

	/**
	 * Trace 1 level (setup link to the immediate) precondition objects for all
	 * events contained in a log fragment lfd
	 * 
	 * @param lfd						: log fragment contained all events to be traced
	 * @param missingconditionobject	: events cannot be found due to missing log
	 */
	protected void traceImmPreCondEvent(LogFragmentDescriptor lfd,
			Vector<AnalyzerPreConditionWrapperObject> missingconditionobject){
		EnhancedAnalyzerEventList enhancedeventlist = (EnhancedAnalyzerEventList) lfd.getUserContent();
		
		Vector<AnalyzerEvent> eventlst = enhancedeventlist.getEventVector();
		for (int i=0; i<eventlst.size(); i++){
			AnalyzerEvent pananaevt = eventlst.get(i); 
			traceImmediatePreCondEvent(pananaevt,null, missingconditionobject);
		}		
	}
	
	/**
	 * Find and trace all preconditional events of an event A up to a depth level (multi-level)
	 * Using breadth first search
	 * 
	 * @param event			: the event A to be traced
	 * @param depthlevel	: how deep to do the search, (1=immediate neighbor)
	 * @return				: the list of all preconditional events that cause it
	 */
	public Vector<AnalyzerEvent> tracePreCondEvent(
			AnalyzerEvent event, 
			int depthlevel,
			Vector<AnalyzerPreConditionWrapperObject> missingconditionobject){
		if (depthlevel<=0) return null;
		
		Vector<AnalyzerEvent> scannedlst = new Vector<AnalyzerEvent>();
		Vector<AnalyzerEvent> immprecondeventlst = null;
		
		Vector<AnalyzerEvent> lastroundeventlst = new Vector<AnalyzerEvent>();
		lastroundeventlst.add(event);
		Vector<AnalyzerEvent> thisroundeventlst = null;
		
		// find all events at increasing depth level
		for (int i=1; i<=depthlevel; i++){
			thisroundeventlst = new Vector<AnalyzerEvent>();
			for (int j=0; j<lastroundeventlst.size(); j++){
				AnalyzerEvent curevent = lastroundeventlst.get(j);
				immprecondeventlst = traceImmediatePreCondEvent(curevent, scannedlst, missingconditionobject);
				if (immprecondeventlst!=null) {
					scannedlst.addAll(immprecondeventlst);
					thisroundeventlst.addAll(immprecondeventlst);
				}
			}
			lastroundeventlst = thisroundeventlst;	// move to the next depth
		}
		return scannedlst;
	}
	
	/**
	 * Find and trace 1 level (immediate event) and setup 2 way links for preconditional events 
	 * of an event A
	 *  
	 * @param event					: the event A
	 * @param blacklist				: events to be ignored
	 * @param missingconditionobject: events cannot be found due to missing log
	 * @return:						: the list of events that immediately caused "event"
	 */
	public Vector<AnalyzerEvent> traceImmediatePreCondEvent(AnalyzerEvent event, 
			Vector<AnalyzerEvent> blacklist,
			Vector<AnalyzerPreConditionWrapperObject> missingconditionobject
			){
		if ((event==null) || (!event.isContainedAnyDirectPreCondEvent())) return null;
		FlatAnalyzerConditionWrapperList precondobjlst = event.getDirectPreCondEventWrapperList();
		Vector<AnalyzerEvent> eventlist = new Vector<AnalyzerEvent>();
		// go through the precondition object list and trace
		// them (set up link) if haven't 
		for (int i=0; i<precondobjlst.size();i++){
			AnalyzerPreConditionWrapperObject anaprecondobj = (AnalyzerPreConditionWrapperObject) precondobjlst.get(i);
			AnalyzerObject anaobj = anaprecondobj.getConditionObject(); 
			if ((anaobj==null) || !(anaobj instanceof AnalyzerEvent)){
				// haven't trace this condition yet, so
				// trace it now using the object state in the anaprecondobj
				anaobj = findEvent(anaprecondobj, blacklist);
				
				if (anaobj==null) missingconditionobject.add(anaprecondobj);
				else {
					// set the link to the precondition object we just found
					anaprecondobj.setConditionObject(anaobj);
				} 
			}
			if (anaobj==null){
				// TODO: Do something if can't find the precondobj ??? Possibly
				// resided in some files that not loaded yet.
				System.out.println("Can't find condition " + anaprecondobj.toLogString());
				System.out.println("for event " + event.toLogString());
			} else {
				if (anaobj instanceof AnalyzerEvent){
					AnalyzerEvent precondobj = (AnalyzerEvent) anaobj;
					eventlist.add(precondobj);
					// add the postcond link 
					AnalyzerObjectState postcondobjstate = null;
					if (anaprecondobj.getAnalyzerObjectState()!=null){
						postcondobjstate = anaprecondobj.getAnalyzerObjectState();
					} else{
						// for auto setup causal link, the precondition object
						// may not have state, so we have to create a similar state
						if (anaprecondobj.getConditionObject() instanceof AnalyzerEvent){
							AnalyzerEvent anaevt = (AnalyzerEvent) anaprecondobj.getConditionObject();
							postcondobjstate = new AnalyzerObjectState(
									anaevt.getSelfGeneratedEventID(),		// selfgeneventid
									"to-be-filled-later",					// logfilelocation
									"special-branch"						// branchversion
									);
						}
					}
					AnalyzerPostConditionWrapperObject postcondobj = new AnalyzerPostConditionWrapperObject(
							event, postcondobjstate, 
							null);
					precondobj.addDirectPostCondEvent(postcondobj);
					// precondobj.addDirectPostCondEvent(event);
				}
			}
		}
		if (eventlist.size()>0) return eventlist;
		else return null;
	}
	
	public void updatePreCondEventCausalLength(){
		AnalyzerEventMask mask = new AnalyzerEventMask();
		// find all the source nodes (no pre condition)
		mask.setIncludePreCond(AnalyzerEventMask.OPTION_NO);	
		Vector<AnalyzerEvent> sourceEventList = findEvent(mask, AnalyzerEventMask.SORT_OPTION_DES);
		if (sourceEventList==null) return;
		for (int i=0; i<sourceEventList.size(); i++){
			AnalyzerEvent event = sourceEventList.get(i);
			event.setPreCondLength(0);
		}
		
		// kind of breadth-first-search
		for (;sourceEventList.size()>0;){
			for (int i=0; i<sourceEventList.size(); i++){
				AnalyzerEvent event = sourceEventList.get(i);
				FlatAnalyzerConditionWrapperList postCondObjList = event.getDirectPostCondEventWrapperList();
				testAndSetPreCondLength(postCondObjList, sourceEventList);
			}	// for		

			// remove done event in the endEventList
			for (int i=0; i<sourceEventList.size(); ){
				AnalyzerEvent event = sourceEventList.get(i);
				if (isAllPostCondUpdatedPreCondEventLength(event)){
					sourceEventList.remove(i);
				} else i++;
			}	// for
		}
	} // public
	
	public void updatePostCondEventCausalLength(){
		AnalyzerEventMask mask = new AnalyzerEventMask();
		// find all the source nodes (no pre condition)
		mask.setIncludePostCond(AnalyzerEventMask.OPTION_NO);	
		Vector<AnalyzerEvent> endEventList = findEvent(mask, AnalyzerEventMask.SORT_OPTION_DES);
		if (endEventList==null) return;
		for (int i=0; i<endEventList.size(); i++){
			AnalyzerEvent event = endEventList.get(i);
			event.setPostCondLength(0);
		}
		
		// kind of breadth-first-search
		for (;endEventList.size()>0;){
			for (int i=0; i<endEventList.size(); i++){
				AnalyzerEvent event = endEventList.get(i);
				FlatAnalyzerConditionWrapperList preCondObjList = event.getDirectPreCondEventWrapperList();
				testAndSetPostCondLength(preCondObjList, endEventList);
			}	// for		

			// remove done event in the endEventList
			for (int i=0; i<endEventList.size(); ){
				AnalyzerEvent event = endEventList.get(i);
				if (isAllPreCondUpdatedPostCondEventLength(event)){
					endEventList.remove(i);
				} else i++;
			}	// for
		}
	} // public
	

	/**
	 * Test if the precondition length of all condObj in condEventList can be determined,
	 * if so, set it and add it to sourceEventList
	 * 
	 * @param condEventList
	 * @param sourceEventList
	 */
	public static void testAndSetPreCondLength(
			FlatAnalyzerConditionWrapperList condEventList,
			Vector<AnalyzerEvent> sourceEventList){
		if ((condEventList==null) || (condEventList.size()==0)) return;
		 
		for (int i=0; i<condEventList.size(); i++){
			// get the postcondition object
			AnalyzerPostConditionWrapperObject wrapperObject = (AnalyzerPostConditionWrapperObject) condEventList.get(i);
			AnalyzerObject realObject = wrapperObject.getConditionObject();
			// make sure it is an analyzer event
			if ((realObject!=null) && (realObject instanceof AnalyzerEvent)){
				AnalyzerEvent postAnaEvent = (AnalyzerEvent) realObject;
				if (testAndSetPreCondLength(postAnaEvent)){	
					// new event is determined for length
					// so add it in
					sourceEventList.add(postAnaEvent);
				}  // if
			}	// if
		}	// for
	}
	

	/**
	 * Test if the postcondition length of all condObj in condEventList can be determined,
	 * if so, set it and add it to endEventList
	 * 
	 * @param condEventList
	 * @param endEventList
	 */
	public static void testAndSetPostCondLength(
			FlatAnalyzerConditionWrapperList condEventList,
			Vector<AnalyzerEvent> endEventList){
		if ((condEventList==null) || (condEventList.size()==0)) return;
		 
		for (int i=0; i<condEventList.size(); i++){
			// get the precondition object
			AnalyzerPreConditionWrapperObject wrapperObject = (AnalyzerPreConditionWrapperObject) condEventList.get(i);
			AnalyzerObject realObject = wrapperObject.getConditionObject();
			// make sure it is an analyzer event
			if ((realObject!=null) && (realObject instanceof AnalyzerEvent)){
				AnalyzerEvent preAnaEvent = (AnalyzerEvent) realObject;
				if (testAndSetPostCondLength(preAnaEvent)){	
					// new event is determined for length
					// so add it in
					endEventList.add(preAnaEvent);
				}  // if
			}	// if
		}	// for
	}
	
	/**
	 * Test if the precondition length of an event can be determined,
	 * if so, set it to the found value and return true;
	 * Otherwise return false
	 * 
	 * @param event:	the event to be determined for the length
	 * @return
	 */
	public static boolean testAndSetPreCondLength(AnalyzerEvent event){
		if (event.getPreCondLength()<0){
			FlatAnalyzerConditionWrapperList preCondObjList = event.getDirectPreCondEventWrapperList();
			if (preCondObjList==null) {
				// i'm the first one in the link since i have to precondition
				// so set my length to 0
				event.setPreCondLength(0);
				return true;
			}
			int maxParentLength = 0;
			for (int i=0; i<preCondObjList.size(); i++){
				AnalyzerPreConditionWrapperObject wrapperObject = (AnalyzerPreConditionWrapperObject)preCondObjList.get(i);
				AnalyzerObject realObject = wrapperObject.getConditionObject();
				if ((realObject!=null) && (realObject instanceof AnalyzerEvent)){
					int parentLength = ((AnalyzerEvent) realObject).getPreCondLength();
					if (parentLength < 0) {
						// i have a parent with no length so i can't determine my length now
						return false;		 
					}
					if (parentLength > maxParentLength) maxParentLength = parentLength;
				}
			}
			// my length will be the max of my parent length plus 1
			event.setPreCondLength(maxParentLength+1);
			return true;
		} else return false;
	}
	
	/**
	 * Test if the postcondition length of an event can be determined,
	 * if so, set it to the found value and return true;
	 * Otherwise return false
	 * 
	 * @param event:	the event to be determined for the length
	 * @return
	 */
	public static boolean testAndSetPostCondLength(AnalyzerEvent event){
		if (event.getPostCondLength()<0){
			FlatAnalyzerConditionWrapperList postCondObjList = event.getDirectPostCondEventWrapperList();
			if (postCondObjList==null) {
				// i'm the first one in the link since i have to postcondition
				// so set my length to 0
				event.setPostCondLength(0);
				return true;
			}
			int maxParentLength = 0;
			for (int i=0; i<postCondObjList.size(); i++){
				AnalyzerPostConditionWrapperObject wrapperObject = (AnalyzerPostConditionWrapperObject) postCondObjList.get(i);
				AnalyzerObject realObject = wrapperObject.getConditionObject();
				if ((realObject!=null) && (realObject instanceof AnalyzerEvent)){
					int parentLength = ((AnalyzerEvent) realObject).getPostCondLength();
					if (parentLength < 0) {
						// i have a parent with no length so i can't determine my length now
						return false;		 
					}
					if (parentLength > maxParentLength) maxParentLength = parentLength;
				}
			}
			// my length will be the max of my parent length plus 1
			event.setPostCondLength(maxParentLength+1);
			return true;
		} else return false;
	}
	
	/**
	 * Check to see if all postcond of an event update the PreConditionLength yet 
	 * @param event
	 * @return
	 */
	public static boolean isAllPostCondUpdatedPreCondEventLength(AnalyzerEvent event){
		FlatAnalyzerConditionWrapperList postCondObjList = event.getDirectPostCondEventWrapperList();
		// if no post condition, preconditon calculation is done
		if ((postCondObjList==null) || (postCondObjList.size()==0)) return true;
		
		for (int i=0; i<postCondObjList.size(); i++){
			// get the postcondition object
			AnalyzerPostConditionWrapperObject wrapperObject = (AnalyzerPostConditionWrapperObject) postCondObjList.get(i);
			AnalyzerObject realObject = wrapperObject.getConditionObject();
			// make sure it is an analyzer event
			if ((realObject!=null) && (realObject instanceof AnalyzerEvent)){
				if (((AnalyzerEvent)realObject).getPreCondLength()<0){
					// one parent not calculated yet, still need it
					return false;
				}
			}
		}
		// every parent is calculated, no need it anymore
		return true;
	}
	
	/**
	 * Check to see if all precond of an event update the PostConditionLength yet 
	 * @param event
	 * @return
	 */
	public static boolean isAllPreCondUpdatedPostCondEventLength(AnalyzerEvent event){
		FlatAnalyzerConditionWrapperList preCondObjList = event.getDirectPreCondEventWrapperList();
		// if no pre condition, return true;
		if ((preCondObjList==null) || (preCondObjList.size()==0)) return true;
		
		for (int i=0; i<preCondObjList.size(); i++){
			// get the postcondition object
			AnalyzerPreConditionWrapperObject wrapperObject = (AnalyzerPreConditionWrapperObject) preCondObjList.get(i);
			AnalyzerObject realObject = wrapperObject.getConditionObject();
			// make sure it is an analyzer event
			if ((realObject!=null) && (realObject instanceof AnalyzerEvent)){
				if (((AnalyzerEvent)realObject).getPostCondLength()<0){
					// one precond not calculated the postlength yet, still need it
					return false;
				}
			}
		}
		// every precond is calculated, no need it anymore
		return true;
	}

	// **********************************************************************************
	// ************************* END TRACE ALL LOG **************************************
	// **********************************************************************************


	// ***********************************************************************************
	// ************************* BEGIN BUILD HIERACHY ************************************
	// ***********************************************************************************
	
	/**
	 * 1st step in creating Hierachy condition: copy all direct condition into the hierarchy conditions
	 */
	public void buildHierachyCondition(){
		if (logDescriptorList==null) return;
		for (int i=0; i<logDescriptorList.size(); i++){
			buildHierachyCondition(logDescriptorList.get(i));			
		}
	}
	
	/**
	 * 1st step in creating Hierachy condition: copy all direct condition into the hierarchy conditions
	 * @param ld
	 */
	protected void buildHierachyCondition(LogDescriptor ld){
		for (int i=0; i<ld.getFragmentCount(); i++){
			LogFragmentDescriptor lfd = ld.getFragmentAt(i);
			buildHierachyCondition(lfd);
		}
	}
	
	/**
	 * 1st step in creating Hierachy condition: copy all direct condition into the hierarchy conditions
	 * @param lfd
	 */
	protected void buildHierachyCondition(LogFragmentDescriptor lfd){
		EnhancedAnalyzerEventList enhancedeventlist = (EnhancedAnalyzerEventList) lfd.getUserContent();
		
		Vector<AnalyzerEvent> eventlst = enhancedeventlist.getEventVector();
		for (int i=0; i<eventlst.size(); i++){
			AnalyzerEvent pananaevt = eventlst.get(i); 
			
			HierachyAnalyzerConditionWrapperList preHierachyCondLst = new HierachyAnalyzerConditionWrapperList();
			preHierachyCondLst.add(pananaevt.getDirectPreCondEventWrapperList());
			pananaevt.setHierachyDirectPreCondEventWrapperList(preHierachyCondLst);			

			HierachyAnalyzerConditionWrapperList postHierachyCondLst = new HierachyAnalyzerConditionWrapperList();
			postHierachyCondLst.add(pananaevt.getDirectPostCondEventWrapperList());
			pananaevt.setHierachyDirectPostCondEventWrapperList(postHierachyCondLst);
		}		
	}
	
	/**
	 * e1 --> e2 --> e3 --> e4
	 * and all these analyzerevent contain the same PanoplyEvent 
	 * then reduce it to e1 --> e4
	 * 
	 * called after the traceall command
	 * 
	 */
	public void createAutoLayerForSameEventFlow(){
		Vector<AnalyzerEvent> evtlst = getAnalyzerEventList().getEventVector(); 
		for (int i=0; i<evtlst.size(); i++){
			AnalyzerEvent curanaevt = evtlst.get(i);
			FlatAnalyzerConditionWrapperList postcondwrapperlst = curanaevt.getDirectPostCondEventWrapperList();
			// make sure it is the last event of this type in the chain (e4, but not e2, or e3)
			boolean lastevent = false;
			if (postcondwrapperlst.size()<=0) lastevent = true;
			else {
				lastevent = false;
				for (int j=0; j<postcondwrapperlst.size(); j++){
					AnalyzerConditionWrapperObject postcondwrapper = postcondwrapperlst.get(j);
					AnalyzerObject postcond = postcondwrapper.getConditionObject();
					if ((postcond!=null) && (postcond instanceof AnalyzerEvent)){
						AnalyzerEvent postanaevent = (AnalyzerEvent) postcond;
						if (!postanaevent.getUserDefinedEventID().equals(curanaevt.getUserDefinedEventID())) {
							// there exist a postcondobj with different userDefinedID, so it is a candidate for
							// lastevent
							lastevent = true;
							break;
						}
					}
				} // for j
			}
			
			if (lastevent){
				// it is the last event, now find the first event in the chain
				AnalyzerEvent[] evtchain = new AnalyzerEvent[4];
				int chainlength = findFirstEventInChainWithSameUID(curanaevt, evtchain);
				if (chainlength<3) continue;		// only consider chain with length 3 or more
				evtchain[3]=curanaevt;
				// found the first event, establish the hierachy
				createAutoLayerForSameEventFlow(evtchain);
			}
		} // for i
	}
	
	/**
	 * Chain e1 --> e2 --> e3 --> e4, and all events has same uid
	 * Create layer for long chain of same event type
	 * 
	 * @param evtchain: [0]=firstevent=e1; [1]=secondevent=e2; [2]=beforelast=e3 (return value); [3]=lastevent
	 */
	public void createAutoLayerForSameEventFlow(AnalyzerEvent[] evtchain){
		// make sure no duplicate
		HierachyAnalyzerConditionWrapperList prehierachycondwrapperlst = evtchain[3].getHierachyDirectPreCondEventWrapperList();
		if (prehierachycondwrapperlst.findCondition(evtchain[0])!=null) return;	// duplicate entry

		// setup the precondition to link to the firstevent([0]) as parent of [2]
		AnalyzerConditionWrapperObject newprecondwrapper = new AnalyzerPreConditionWrapperObject(
				evtchain[0], 
				prehierachycondwrapperlst.findCondition(evtchain[2])
				);
		prehierachycondwrapperlst.add(newprecondwrapper);
		
		
		HierachyAnalyzerConditionWrapperList posthierachycondwrapperlst = evtchain[0].getHierachyDirectPostCondEventWrapperList();
				
		// setup the postcondition to link to the lastevent[3] as parent of [1]
		AnalyzerConditionWrapperObject newpostcondwrapper = new AnalyzerPostConditionWrapperObject(
				evtchain[3], 
				posthierachycondwrapperlst.findCondition(evtchain[1])
				);
		posthierachycondwrapperlst.add(newpostcondwrapper);
	}
	
	/**
	 * Chain e1 --> e2 --> e3 --> e4, and all events has same uid
	 * Need to find e1

	 * @param anaevt:		lastevent=e4
	 * @param results:		[0]=firstevent=e1; [1]=secondevent=e2; [2]=beforelast=e3 (return value)
	 * @return:				length of the chain (4 in this example)
	 */
	public int findFirstEventInChainWithSameUID(AnalyzerEvent anaevt, AnalyzerEvent[] results){
		AnalyzerEvent curanaevt = anaevt;
		int nummember = 1;
		results[1]=null;
		results[2]=null;
		while (true){
			boolean firstevt = true;
			FlatAnalyzerConditionWrapperList precondwrapperlst = curanaevt.getDirectPreCondEventWrapperList();
			for (int i=0; i<precondwrapperlst.size(); i++){
				AnalyzerConditionWrapperObject precondwrapper = precondwrapperlst.get(i);
				if (precondwrapper.containsChild()) continue;		// this is a parent wrapper, ignore
				AnalyzerObject precond = precondwrapper.getConditionObject();
				if ((precond!=null) && (precond instanceof AnalyzerEvent)){
					AnalyzerEvent preanaevt = (AnalyzerEvent) precond;
					if (preanaevt.getUserDefinedEventID().equals(curanaevt.getUserDefinedEventID())) {
						// there exist a precondobj with same userDefinedID, so break out and
						// keep traversing the precondition
						if (results[2]==null) results[2]=preanaevt;
						results[1]=curanaevt;
						curanaevt = preanaevt;
						firstevt = false;
						nummember++;
						break;
					}
				}
			} // for
			
			if (firstevt) {
				// can't find any more precond with same UID --> reach the firstevent in chain
				results[0] = curanaevt;
				return nummember;		
			}
		}
	}
	

	// ***********************************************************************************
	// ************************* END BUILD HIERACHY **************************************
	// ***********************************************************************************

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

