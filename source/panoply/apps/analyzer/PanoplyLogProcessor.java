package panoply.apps.analyzer;

import java.util.*;
import java.io.File;
import analyzer.*;
import analyzer.event.*;
import analyzer.log.io.TraceLogger;
import analyzer.protocoldef.*;
import org.omg.uml.behavioralelements.statemachines.*;
import org.omg.uml.foundation.core.Parameter;

public class PanoplyLogProcessor extends LogProcessor {
	// list of all log descriptor to be analyzed
	// each descriptor represent a VM log contains multiple fragments
	Vector<PanoplyLogDescriptor> logDescriptorList = null;	
	
	public static int UNBOUND_DEPTH_LEVEL_SEARCH = 10000;
	
	public PanoplyLogProcessor() {
		super();
	}
	
	public Vector<PanoplyLogDescriptor> getLogDescriptorList(){
		return logDescriptorList;
	}

	/**
	 * reset and process new data from desList
	 * 
	 * @param desList: list of files
	 */
	public void processLog(PanoplyLogDescriptorList desList) {
		super.reset();
		
		if (desList == null)
			return;
		Vector<PanoplyLogDescriptor> logDesVector = desList.toVector();
		if ((logDesVector == null) || (logDesVector.size() == 0))
			return;
		logDescriptorList = logDesVector;
		for (int i = 0; i < logDesVector.size(); i++) {
			add(logDesVector.get(i));
		}
	}

	/**
	 * @param ld
	 * process all fragments in a log descriptor ld
	 */
	public void add(PanoplyLogDescriptor ld) {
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
	public void add(PanoplyLogFragmentDescriptor lfd) {
		if (lfd == null)
			return;
		// get the coressponding fragment file
		File logFile = TraceLogger.getFile2Read(lfd.dirName, lfd.fileName,
				false);
		if (logFile == null)
			return; 
		
		// parse the fragment files
		
		if (!PanoplyFileLogger.parseFile(logFile, 0, this, lfd, -1)) {
			System.out.println("Parsing error " + logFile);
		}
	}
	
	public PanoplyLogDescriptor findLogDescriptorByVMID(String vmid){
		if ((vmid==null) || (logDescriptorList==null) || (logDescriptorList.size()==0)) return null;
		for (int i=0; i<logDescriptorList.size();i++){
			PanoplyLogDescriptor ld = logDescriptorList.get(i);
			if (vmid.equals(ld.getVMID())) return ld;
		}
		return null;
	}
	
	/**
	 * Check if an event is in a blacklist
	 * 
	 * @param selfgenID:	self-generated event ID
	 * @param blacklist:	the blacklist
	 * @return
	 */
	public boolean isinBlackList(String selfgenID, Vector<PanoplyAnalyzerEvent> blacklist){
		if ((selfgenID==null) || (blacklist==null) || (blacklist.size()<=0)) return false;
		for (int i=0; i<blacklist.size(); i++){
			if (selfgenID.equals(blacklist.get(i).getSelfGeneratedEventID())) return true;
		}
		return false;
	}
	
	/**
	 * Find all events that matched the mask
	 * 
	 * @param mask		:			the mask
	 * @param sortOption:			the sort option
	 * @return	: 	vector of all found events
	 */
	public Vector<AnalyzerEvent> findEvent(AnalyzerEventMask mask, int sortOption){
		return findEvent(this.getLogDescriptorList(), mask, sortOption);
	}
	
	/**
	 * Find all events that matched the mask
	 * 
	 * @param logDescriptorList:	the list contains all events
	 * @param mask				:	the mask
	 * @return					: 	vector of all found events
	 */
	public static Vector<AnalyzerEvent> findEvent(
			Vector<PanoplyLogDescriptor> logDescriptorList,
			AnalyzerEventMask mask,
			int sortOption){
		if (logDescriptorList == null) return null;
		
		Vector<AnalyzerEvent> matchedEventList = new Vector<AnalyzerEvent>();
		
		for (int i = 0; i < logDescriptorList.size(); i++) {
			PanoplyLogDescriptor ld = logDescriptorList.get(i);
			for (int j = 0; j < ld.getFragmentCount(); j++){
				PanoplyLogFragmentDescriptor lfd = ld.getFragmentAt(j);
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
	 * @param missingconditionobject: add condition object if can't find the 
	 * 									corresponding event and not in the blacklist 
	 * @return the event that matches
	 */
	public PanoplyAnalyzerEvent findEvent(AnalyzerPreConditionObject preconditionobject, 
			Vector<PanoplyAnalyzerEvent> blacklist,
			Vector<AnalyzerPreConditionObject> missingconditionobject){
		if (preconditionobject==null) return null;
		return findEvent(preconditionobject.getAnalyzerObjectState(), blacklist, 
					preconditionobject, missingconditionobject);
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
	public PanoplyAnalyzerEvent findEvent(AnalyzerObjectState objectstate, 
			Vector<PanoplyAnalyzerEvent> blacklist,
			AnalyzerPreConditionObject preconditionobject,
			Vector<AnalyzerPreConditionObject> missingconditionobject){
		if (objectstate==null) {
			if (preconditionobject!=null) missingconditionobject.add(preconditionobject);
			return null;
		}
		String logfilelocation = objectstate.getLogFileLocation();
		String vmid = PanoplyFileLogger.getVMIDFromFileName(logfilelocation);
		PanoplyLogDescriptor ld = findLogDescriptorByVMID(vmid);
		if (ld==null) {
			if (preconditionobject!=null) missingconditionobject.add(preconditionobject);
			return null;
		}
		// System.out.println (ld);
		PanoplyLogFragmentDescriptor lfd = ld.findFragmentByFileName(logfilelocation);
		if (lfd==null) {
			if (preconditionobject!=null) missingconditionobject.add(preconditionobject);
			return null;
		}
		// System.out.println (lfd);
		String selfgenID = objectstate.getSelfGenEventID(); 
		if (isinBlackList(selfgenID, blacklist)) return null;
		EnhancedAnalyzerEventList enhancedeventlist = (EnhancedAnalyzerEventList) lfd.getUserContent();
		return (PanoplyAnalyzerEvent) enhancedeventlist.findEventBySelfGenEventID(selfgenID);
	}
	
	/**
	 * Find and trace all preconditional events of an event A up to a depth level (multi-level)
	 * Using breadth first search
	 * 
	 * @param event			: the event A to be traced
	 * @param depthlevel	: how deep to do the search, (1=immediate neighbor)
	 * @return				: the list of all preconditional events that cause it
	 */
	public Vector<PanoplyAnalyzerEvent> tracePreCondEvent(
			PanoplyAnalyzerEvent event, 
			int depthlevel,
			Vector<AnalyzerPreConditionObject> missingconditionobject){
		if (depthlevel<=0) return null;
		// Vector<PanoplyAnalyzerEvent> immprecondeventlst = traceImmediatePreCondEvent(event);
		// if (depthlevel==1) return immprecondeventlst;
		
		Vector<PanoplyAnalyzerEvent> scannedlst = new Vector<PanoplyAnalyzerEvent>();
		Vector<PanoplyAnalyzerEvent> immprecondeventlst = null;
		
		Vector<PanoplyAnalyzerEvent> lastroundeventlst = new Vector<PanoplyAnalyzerEvent>();
		lastroundeventlst.add(event);
		Vector<PanoplyAnalyzerEvent> thisroundeventlst = null;
		
		// find all events at increasing depth level
		for (int i=1; i<=depthlevel; i++){
			thisroundeventlst = new Vector<PanoplyAnalyzerEvent>();
			for (int j=0; j<lastroundeventlst.size(); j++){
				PanoplyAnalyzerEvent curevent = lastroundeventlst.get(j);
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
	public Vector<PanoplyAnalyzerEvent> traceImmediatePreCondEvent(PanoplyAnalyzerEvent event, 
			Vector<PanoplyAnalyzerEvent> blacklist,
			Vector<AnalyzerPreConditionObject> missingconditionobject
			){
		if ((event==null) || (!event.isContainedPreCond())) return null;
		Vector<AnalyzerPreConditionObject> precondobjlst = event.getPreCondEventList();
		Vector<PanoplyAnalyzerEvent> eventlist = new Vector<PanoplyAnalyzerEvent>();
		// go through the precondition object list and trace
		// them (set up link) if haven't 
		for (int i=0; i<precondobjlst.size();i++){
			AnalyzerPreConditionObject anaprecondobj = precondobjlst.get(i);
			AnalyzerObject anaobj = anaprecondobj.getConditionObject(); 
			if ((anaobj==null) || !(anaobj instanceof PanoplyAnalyzerEvent)){
				// haven't trace this condition yet, so
				// trace it now using the object state in the anaprecondobj
				anaobj = findEvent(anaprecondobj, blacklist, missingconditionobject);
				
				if (anaobj!=null) {
					// set the link to the precondition object we just found
					anaprecondobj.setConditionObject(anaobj);
				}
			}
			if (anaobj==null){
				// TODO: Do something if can't find the precondobj ??? Possibly
				// resided in some files that not loaded yet.
				System.out.println("Can't find anything for " + anaprecondobj.toLogString());
			} else {
				if (anaobj instanceof PanoplyAnalyzerEvent){
					PanoplyAnalyzerEvent precondobj = (PanoplyAnalyzerEvent) anaobj;
					eventlist.add(precondobj);
					// check if the precondobj has the postcond link to this event
					if (precondobj.getPostCondWrapperFor(event)==null){
						// not yet, so added in
						precondobj.addPostCondEvent(event);
					}
				}
			}
		}
		if (eventlist.size()>0) return eventlist;
		else return null;
	}
	
	/**
	 * Trace 1 level (setup link to the immediate) precondition objects for all
	 * events contained in logDescriptorList (since all objects
	 * are traced --> effectively all links with all level are setup as well)
	 * 
	 * @param missingconditionobject: events cannot be found due to missing log
	 */
	public void traceImmPreCondEvent(Vector<AnalyzerPreConditionObject> missingconditionobject){
		if (logDescriptorList==null) return;
		for (int i=0; i<logDescriptorList.size(); i++){
			traceImmPreCondEvent(logDescriptorList.get(i), missingconditionobject);
		}
	}
	
	/**
	 * Trace 1 level (setup link to the immediate) precondition objects for all
	 * events contained in a log ld
	 * 
	 * @param ld					: log descriptor contained all events to be traced
	 * @param missingconditionobject: events cannot be found due to missing log
	 */
	protected void traceImmPreCondEvent(PanoplyLogDescriptor ld,
			Vector<AnalyzerPreConditionObject> missingconditionobject){
		for (int i=0; i<ld.getFragmentCount(); i++){
			PanoplyLogFragmentDescriptor lfd = ld.getFragmentAt(i);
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
	protected void traceImmPreCondEvent(PanoplyLogFragmentDescriptor lfd,
			Vector<AnalyzerPreConditionObject> missingconditionobject){
		EnhancedAnalyzerEventList enhancedeventlist = (EnhancedAnalyzerEventList) lfd.getUserContent();
		
		Vector<AnalyzerEvent> eventlst = enhancedeventlist.getEventVector();
		for (int i=0; i<eventlst.size(); i++){
			traceImmediatePreCondEvent((PanoplyAnalyzerEvent) eventlst.get(i), 
					null, missingconditionobject);
		}		
	}
	
	public void updatePreCondCausalLength(){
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
				Vector<AnalyzerPreConditionObject> postCondObjList = event.getPostCondEventList();
				testAndSetPreCondLength(postCondObjList, sourceEventList);
			}	// for		

			// remove done event in the endEventList
			for (int i=0; i<sourceEventList.size(); ){
				AnalyzerEvent event = sourceEventList.get(i);
				if (isAllParentUpdatedPreCondLength(event)){
					sourceEventList.remove(i);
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
			Vector<AnalyzerPreConditionObject> condEventList,
			Vector<AnalyzerEvent> sourceEventList){
		if ((condEventList==null) || (condEventList.size()==0)) return;
		 
		for (int i=0; i<condEventList.size(); i++){
			// get the postcondition object
			AnalyzerPreConditionObject wrapperObject = condEventList.get(i);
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
	 * Test if the precondition length of an event can be determined,
	 * if so, set it to the found value and return true;
	 * Otherwise return false
	 * 
	 * @param event:	the event to be determined for the length
	 * @return
	 */
	public static boolean testAndSetPreCondLength(AnalyzerEvent event){
		if (event.getPreCondLength()<0){
			Vector<AnalyzerPreConditionObject> preCondObjList = event.getPreCondEventList();
			if (preCondObjList==null) {
				// i'm the first one in the link since i have to precondition
				// so set my length to 0
				event.setPreCondLength(0);
				return true;
			}
			int maxParentLength = 0;
			for (int i=0; i<preCondObjList.size(); i++){
				AnalyzerPreConditionObject wrapperObject = preCondObjList.get(i);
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
	 * Check to see if all parents of an event update the PreConditionLength yet 
	 * @param event
	 * @return
	 */
	public static boolean isAllParentUpdatedPreCondLength(AnalyzerEvent event){
		Vector<AnalyzerPreConditionObject> postCondObjList = event.getPostCondEventList();
		// if no post condition, preconditon calculation is done
		if ((postCondObjList==null) || (postCondObjList.size()==0)) return true;
		
		for (int i=0; i<postCondObjList.size(); i++){
			// get the postcondition object
			AnalyzerPreConditionObject wrapperObject = postCondObjList.get(i);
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
	protected void findSourceEvents(PanoplyLogDescriptor ld, 
			EnhancedAnalyzerEventList sourceEventList){
		for (int i=0; i<ld.getFragmentCount(); i++){
			PanoplyLogFragmentDescriptor lfd = ld.getFragmentAt(i);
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
	protected void findSourceEvents(PanoplyLogFragmentDescriptor lfd, 
			EnhancedAnalyzerEventList sourceEventList){
		EnhancedAnalyzerEventList enhancedeventlist = (EnhancedAnalyzerEventList) lfd.getUserContent();
		
		Vector<AnalyzerEvent> eventlst = enhancedeventlist.getEventVector();
		for (int i=0; i<eventlst.size(); i++){
			PanoplyAnalyzerEvent event = (PanoplyAnalyzerEvent) eventlst.get(i);
			if (!event.isContainedPreCond()) sourceEventList.add(event);
		}		
	}
	
	/**
	 * Check if the events (between execution & definition) are of the same type
	 * 
	 * @param anaevent	:		event from execution history
	 * @param transition:		event from definition
	 * @return			: 		true if same type
	 */
	public static boolean isSameTypeEvent(AnalyzerEvent anaevent, Transition transition){
		if ((anaevent == null) || (transition==null)) return false;
		
		AnalyzerEventType anaeventype = anaevent.getEventType();
		if (anaeventype == null) return false;
		String eventtypestr = anaeventype.toString();
		

		DefAnalyzerEvent defanaevent = XMIImporter.getDefAnalyzerEvent(transition);
		if (defanaevent==null) return false;
		Parameter eventtypeparam = XMIImporter.getParameter(defanaevent, 
				AnalyzerEvent.ANA_EVT_TYPE_COMPONENT_NAME);
		// eventypeparam should be not null since defanaevent is a DefAnalyzerEvent
		assert(eventtypeparam!=null);
		return eventtypestr.equals(eventtypeparam.getDefaultValue());
	}
	
	public static boolean isFullyMatchedEvent(AnalyzerEvent anaevent, Transition transition){
		return isSameTypeEvent(anaevent, transition);
	}
	
	/**
	 * Scan state machines (protocol definitions) and match with execution history
	 * 
	 * @param stateMachineList:		collection of StateMachine
	 */
	public void scanProtocolModel(Collection<StateMachine> stateMachineList){
		
		// find the source transitions from the protocol
		Collection<Transition> transitionLst = XMIImporter.getAllTransitions(stateMachineList);
		Collection<Transition> sourceTransitionLst = XMIImporter.findSourceEvents(transitionLst);
		if (sourceTransitionLst==null) return;
		
		// find the source events from the execution history
		EnhancedAnalyzerEventList sourceEventLst = findSourceEvents();
		if (sourceEventLst==null) return;
		
		// simple matching algorithm
		// match each source event in the protocol with the souce event in the execution
		// need to improve later
		for (int i=0; i<sourceEventLst.size(); i++){
			AnalyzerEvent anaevent = sourceEventLst.get(i);
			Iterator iter = sourceTransitionLst.iterator();
			while (iter.hasNext()){
				Transition transition = (Transition) iter.next();
				if (isFullyMatchedEvent(anaevent, transition)){
					
				}
			}
		}
	}
}
