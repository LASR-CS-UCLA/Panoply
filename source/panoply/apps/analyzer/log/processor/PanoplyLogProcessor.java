package panoply.apps.analyzer.log.processor;

import java.util.*;
import java.io.File;
import analyzer.*;
import analyzer.event.*;
import analyzer.log.*;
import analyzer.log.io.TraceLogger;
import analyzer.log.processor.LogProcessor;
import analyzer.log.processor.PossibleProblem;
import analyzer.protocoldef.*;
import org.omg.uml.behavioralelements.statemachines.*;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.foundation.datatypes.Expression;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.log.PanoplyLogDescriptor;
import panoply.apps.analyzer.log.PanoplyLogDescriptorList;
import panoply.apps.analyzer.log.PanoplyLogFragmentDescriptor;
import panoply.apps.analyzer.log.io.PanoplyFileLogger;

public class PanoplyLogProcessor extends LogProcessor {
	// CONSTANT
	public static int UNBOUND_DEPTH_LEVEL_SEARCH = 10000;
	public static String PROTOTYPE_ID_PARAM = "Prototype ID";
	
	// list of all log descriptor to be analyzed
	// each descriptor represent a VM log contains multiple fragments
	Vector<PanoplyLogDescriptor> logDescriptorList = null;
	boolean isTraceAllDoneFlag = false;
	
	
	public PanoplyLogProcessor() {
		super();
	}
	
	public Vector<PanoplyLogDescriptor> getLogDescriptorList(){
		return logDescriptorList;
	}
	
	public boolean isTraceAllDone(){
		return isTraceAllDoneFlag;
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
	 * Scan state machines (protocol definitions) and match with execution history
	 * 
	 * @param stateMachineList:		collection of StateMachine
	 */	
	public Vector<Transition> findTransition(
			Collection<Transition> transList,
			AnalyzerEventMask mask){
		
		if (transList==null) return null;
		
		Vector<Transition> matchedTransitionList = new Vector();
		
		Iterator iter = transList.iterator();
		while (iter.hasNext()){
			Transition transition = (Transition) iter.next();
			DefAnalyzerEvent defanaevent = XMIImporter.getDefAnalyzerEvent(transition);
			if (mask.isMatched(defanaevent)) matchedTransitionList.add(transition);
		}		
		
		return matchedTransitionList;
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
	public PanoplyAnalyzerEvent findEvent(AnalyzerPreConditionWrapperObject preconditionobject, 
			Vector<PanoplyAnalyzerEvent> blacklist,
			Vector<AnalyzerPreConditionWrapperObject> missingconditionobject){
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
			AnalyzerPreConditionWrapperObject preconditionobject,
			Vector<AnalyzerPreConditionWrapperObject> missingconditionobject){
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
			Vector<AnalyzerPreConditionWrapperObject> missingconditionobject){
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
			Vector<AnalyzerPreConditionWrapperObject> missingconditionobject
			){
		if ((event==null) || (!event.isContainedAnyDirectPreCondEvent())) return null;
		Vector<AnalyzerConditionWrapperObject> precondobjlst = event.getDirectPreCondEventWrapperList();
		Vector<PanoplyAnalyzerEvent> eventlist = new Vector<PanoplyAnalyzerEvent>();
		// go through the precondition object list and trace
		// them (set up link) if haven't 
		for (int i=0; i<precondobjlst.size();i++){
			AnalyzerPreConditionWrapperObject anaprecondobj = (AnalyzerPreConditionWrapperObject) precondobjlst.get(i);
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
				System.out.println("Can't find condition " + anaprecondobj.toLogString());
				System.out.println("for event " + event.toLogString());
			} else {
				if (anaobj instanceof PanoplyAnalyzerEvent){
					PanoplyAnalyzerEvent precondobj = (PanoplyAnalyzerEvent) anaobj;
					eventlist.add(precondobj);
					// add the postcond link 
					AnalyzerPostConditionWrapperObject postcondobj = new AnalyzerPostConditionWrapperObject(
							event, anaprecondobj.getAnalyzerObjectState(), 
							null);
					precondobj.addDirectPostCondEvent(postcondobj);
					// precondobj.addDirectPostCondEvent(event);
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
	protected void traceImmPreCondEvent(PanoplyLogDescriptor ld,
			Vector<AnalyzerPreConditionWrapperObject> missingconditionobject){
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
			Vector<AnalyzerPreConditionWrapperObject> missingconditionobject){
		EnhancedAnalyzerEventList enhancedeventlist = (EnhancedAnalyzerEventList) lfd.getUserContent();
		
		Vector<AnalyzerEvent> eventlst = enhancedeventlist.getEventVector();
		for (int i=0; i<eventlst.size(); i++){
			PanoplyAnalyzerEvent pananaevt = (PanoplyAnalyzerEvent) eventlst.get(i); 
			traceImmediatePreCondEvent(pananaevt,null, missingconditionobject);
			/*
			pananaevt.setHierachyDirectPreCondEventWrapperList(
					AnalyzerPreConditionObject.buildHierachyCond(pananaevt.getDirectPreCondEventWrapperList()));
					*/
		}		
	}
	
	public void buildHierachyCondition(){
		if (logDescriptorList==null) return;
		for (int i=0; i<logDescriptorList.size(); i++){
			buildHierachyCondition(logDescriptorList.get(i));			
		}
	}
	
	protected void buildHierachyCondition(PanoplyLogDescriptor ld){
		for (int i=0; i<ld.getFragmentCount(); i++){
			PanoplyLogFragmentDescriptor lfd = ld.getFragmentAt(i);
			buildHierachyCondition(lfd);
		}
	}
	
	protected void buildHierachyCondition(PanoplyLogFragmentDescriptor lfd){
		EnhancedAnalyzerEventList enhancedeventlist = (EnhancedAnalyzerEventList) lfd.getUserContent();
		
		Vector<AnalyzerEvent> eventlst = enhancedeventlist.getEventVector();
		for (int i=0; i<eventlst.size(); i++){
			PanoplyAnalyzerEvent pananaevt = (PanoplyAnalyzerEvent) eventlst.get(i); 
			AnalyzerPreConditionWrapperObject.buildHierachyCond(pananaevt); 
			AnalyzerPostConditionWrapperObject.buildHierachyCond(pananaevt);
		}		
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
				Vector<AnalyzerConditionWrapperObject> postCondObjList = event.getDirectPostCondEventWrapperList();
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
				Vector<AnalyzerConditionWrapperObject> preCondObjList = event.getDirectPreCondEventWrapperList();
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
			Vector<AnalyzerConditionWrapperObject> condEventList,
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
			Vector<AnalyzerConditionWrapperObject> condEventList,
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
			Vector<AnalyzerConditionWrapperObject> preCondObjList = event.getDirectPreCondEventWrapperList();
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
			Vector<AnalyzerConditionWrapperObject> postCondObjList = event.getDirectPostCondEventWrapperList();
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
		Vector<AnalyzerConditionWrapperObject> postCondObjList = event.getDirectPostCondEventWrapperList();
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
		Vector<AnalyzerConditionWrapperObject> preCondObjList = event.getDirectPreCondEventWrapperList();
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
			if (!event.isContainedAnyDirectPreCondEvent()) sourceEventList.add(event);
		}		
	}
	
	/**
	 * Check if the events (between execution & definition) are of the same type
	 * 
	 * @param anaevent	:		event from execution history
	 * @param transition:		event from definition
	 * @return			: 		true if same type
	 */
	/*
	public static boolean isSameTypeEvent(AnalyzerEvent anaevent, Transition transition){
		if ((anaevent == null) || (transition==null)) return false;
		
		// get event type from the execution event log
		AnalyzerEventType anaeventype = anaevent.getEventType();
		if (anaeventype == null) return false;
		String eventtypestr = anaeventype.toString();
		
		// get event type from the prototype
		DefAnalyzerEvent defanaevent = XMIImporter.getDefAnalyzerEvent(transition);
		if (defanaevent==null) return false;
		Parameter eventtypeparam = XMIImporter.getParameter(defanaevent, 
				AnalyzerEvent.ANA_EVT_TYPE_COMPONENT_NAME);
		// eventypeparam should be not null since defanaevent is a DefAnalyzerEvent
		if (eventtypeparam==null){
			System.out.println("Eventtypeparam==null. ABORT");
			System.exit(-1);
		}
		return eventtypestr.equals(eventtypeparam.getDefaultValue());
	}
	*/
	
	public static Vector<AnalyzerEvent> getSameLevelDirectPostCondEvent(AnalyzerEvent anaevent){
		Vector<AnalyzerEvent> sameleveldirectpostcondevent = new Vector<AnalyzerEvent>();
		Vector<AnalyzerConditionWrapperObject> directpostcondwrapperlst =
			anaevent.getHierachyDirectPostCondEventWrapperList();
		if ((directpostcondwrapperlst==null) || (directpostcondwrapperlst.size()==0)) return null;
		for (int i=0; i<directpostcondwrapperlst.size(); i++){
			AnalyzerConditionWrapperObject postcondwrapper = directpostcondwrapperlst.get(i);
			AnalyzerObject postcondobj = postcondwrapper.getConditionObject();
			if ((postcondobj==null) || !(postcondobj instanceof AnalyzerEvent)) continue;
			if (!sameleveldirectpostcondevent.contains(postcondobj)) 
				sameleveldirectpostcondevent.add((AnalyzerEvent)postcondobj);			
		}
		return sameleveldirectpostcondevent;
	}
 	
	public static Vector<AnalyzerEvent> getAllIndirectPostCondEvent(AnalyzerEvent anaevent){
		Vector<AnalyzerEvent> indirectpostcondeventlst = new Vector<AnalyzerEvent>();
		getAllIndirectPostCondEvent(anaevent, indirectpostcondeventlst);
		return indirectpostcondeventlst;
	}
	
	
	/**
	 * Depth first search
	 * 
	 * @param anaevent
	 * @param indirectpostcondeventlst
	 */
	public static void getAllIndirectPostCondEvent(AnalyzerEvent anaevent, 
			Vector<AnalyzerEvent> indirectpostcondeventlst){
		Vector<AnalyzerConditionWrapperObject> directpostcondeventlst = anaevent.getDirectPostCondEventWrapperList();
		if ((directpostcondeventlst==null) || (directpostcondeventlst.size()==0)) return;
		
		for (int i=0; i<directpostcondeventlst.size(); i++){
			AnalyzerPostConditionWrapperObject postcondwrapper = (AnalyzerPostConditionWrapperObject)directpostcondeventlst.get(i);
			AnalyzerObject postcondobj = postcondwrapper.getConditionObject();
			if ((postcondobj==null) || !(postcondobj instanceof AnalyzerEvent)) continue;
			if (indirectpostcondeventlst.contains(postcondobj)) continue;
			indirectpostcondeventlst.add((AnalyzerEvent)postcondobj);
			getAllIndirectPostCondEvent((AnalyzerEvent)postcondobj, indirectpostcondeventlst);
		}
	}
	
	/**
	 * Compare if the parameters of the exec and def event are the same 
	 * (by comparing the values of the attributes) - Partial Match
	 * 
	 * @param anaevent	:		event from execution history
	 * @param transition:		event from definition
	 * @return			: 		true if the same 
	 */
	public static boolean compareEventParamsBetweenExecAndDef(
			AnalyzerEvent anaevent, Transition transition){
		if ((anaevent == null) || (transition==null)) return false;
		
		// extract the defAnalyzerEvent from the transition
		DefAnalyzerEvent defanaevent = XMIImporter.getDefAnalyzerEvent(transition);
		if (defanaevent==null) return false;
		// extract all the parameters
		List<Parameter> paramList = defanaevent.getParameter();
		
		Iterator iterator = paramList.iterator();
    	while (iterator.hasNext()) {
    		Parameter param = (Parameter) iterator.next();
    		String paramname = param.getName();
    		
    		// ignore param PROTOTYPE_ID_PARAM, used for GUI purpose only
    		if (paramname.equals(PROTOTYPE_ID_PARAM)) continue;	
    		
    		Expression paramvalueexp = param.getDefaultValue(); 
    		if (paramvalueexp!=null){
    			String paramvaluestr = paramvalueexp.getBody();
    			if (paramvaluestr!=null){
    				paramvaluestr = paramvaluestr.trim();
    				if (paramvaluestr.length()==0) continue;
    				String componentvalue = anaevent.getComponentValueByName(paramname);
    				if (!paramvaluestr.equals(componentvalue)) return false;
    			}
    		}
    	}
    	return true;
	}
	
	/**
	 * Find a match in transition list (protocol definition) for an anaevent (execution history)
	 * 
	 * @param anaevent
	 * @param transitionlst
	 * @return
	 */
	public static Transition findMatchedTransitionForEvent(
			AnalyzerEvent anaevent, Collection<Transition> transitionlst){
		if ((anaevent == null) || (transitionlst==null) || (transitionlst.size()<=0)) return null;

		Iterator iter = transitionlst.iterator();
		while (iter.hasNext()){
			Transition transition = (Transition) iter.next();
			if (compareEventParamsBetweenExecAndDef(anaevent, transition)) return transition;
		}
		
		return null;
	}
	
	/**
	 * This check if an anaevent is fully matched with the protocol by recursively
	 * check matched for all post conditions (execution vs. protocol)
	 * Support AND only
	 * 
	 * @param anaevent
	 * @param transition
	 * @return
	 */	
	/*
	public static boolean isFullyMatchedEventAND(AnalyzerEvent anaevent, Transition transition){
		// make sure all event attributes are similar
		if (!isSameEvent(anaevent, transition)) return false;
		
		
		// System.out.println("Find partial match for " + anaevent.getDisplayTitle());
		// XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) transition.getTrigger());
		
		
		// check if any post condition for the prototype
		StateVertex outvertex = transition.getTarget();
		if (outvertex==null) return true;
		Collection<Transition> outtransitionlst = outvertex.getOutgoing();
		if ((outtransitionlst==null) || (outtransitionlst.size()<=0)) return true;
		
		// get all post cond event of anaevent
		Vector<AnalyzerEvent> allindirectpostcondevent = getAllIndirectPostCondEvent(anaevent);
		if (allindirectpostcondevent==null) return false;
				
		Iterator iter = outtransitionlst.iterator();
		while (iter.hasNext()){
			Transition outtransition = (Transition) iter.next();
			boolean matchnexttrans = false;
			for (int i=0; i<allindirectpostcondevent.size(); i++){
				if (isFullyMatchedEvent(allindirectpostcondevent.get(i), outtransition)){
					matchnexttrans = true;
					break;
				}
			}
			
			if (!matchnexttrans){
				System.out.println("Failed to match for ");
				XMIImporter.printCollection(outtransition.getTrigger().getParameter());
				return false; // can't find any exec match that trans				
			}
		}
		return true;
	}
	*/
	
	/**
	 * This check if an anaevent is fully matched with the protocol by recursively
	 * check matched for all post conditions (execution vs. protocol)
	 * Support AND and OR
	 * 
	 * @param anaevent
	 * @param transition
	 * @return
	 */
	/*
	public static boolean isFullyMatchedEvent(AnalyzerEvent anaevent, Transition transition){
		// make sure all event attributes are similar
		if (!isSameEvent(anaevent, transition)) return false;
		
		
		// System.out.println("Find partial match for " + anaevent.getDisplayTitle());
		// XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) transition.getTrigger());
		
		
		// check if any post condition for the prototype
		StateVertex outvertex = transition.getTarget();
		if (outvertex==null) return true;
		Collection<Transition> outtransitionlst = outvertex.getOutgoing();
		if ((outtransitionlst==null) || (outtransitionlst.size()<=0)) return true;
		
		
		// get all post cond event of anaevent
		Vector<AnalyzerEvent> allindirectpostcondevent = getAllIndirectPostCondEvent(anaevent);
		if (allindirectpostcondevent==null) return false;
				
		Iterator iter = outtransitionlst.iterator();
		while (iter.hasNext()){
			Transition outtransition = (Transition) iter.next();
			boolean matchnexttrans = false;
			for (int i=0; i<allindirectpostcondevent.size(); i++){
				if (isFullyMatchedEvent(allindirectpostcondevent.get(i), outtransition)){
					matchnexttrans = true;
					break;
				}
			}
			
			if (!matchnexttrans){
				System.out.println("Failed to match for ");
				XMIImporter.printCollection(outtransition.getTrigger().getParameter());
				return false; // can't find any exec match that trans				
			}
		}
		return true;
	}
	*/
	
	/*
	public static boolean doMatch(AnalyzerEvent anaevent, Transition transition){		
		// make sure the 2 not matched before
		if (transition==anaevent.getMatchedDefinitionEvent()) return true;
		
		// make sure all event attributes are similar
		if (!isSameEvent(anaevent, transition)) return false;
		
		// so the 2 matched now, check if is there any duplicate match
		if (anaevent.getMatchedDefinitionEvent()==null){
			// link between event exec and the event definition		
			anaevent.setMatchedDefinitionEvent(transition);				
		} else{
			// ambiguous match since there was a previous match
			System.out.println("----- Ambiguous: Event " + anaevent.getDisplayTitle() + " matched both ");
			XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) ((Transition)anaevent.getMatchedDefinitionEvent()).getTrigger());
			XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) transition.getTrigger());
			System.out.println("----- End Ambiguous");			
		}
		
		// System.out.println("Find partial match for " + anaevent.getDisplayTitle());
		// XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) transition.getTrigger());
		
		// check if any post condition for the prototype
		StateVertex outvertex = transition.getTarget();
		if (outvertex==null) return true;
		Collection<Transition> outtransitionlst = outvertex.getOutgoing();
		if ((outtransitionlst==null) || (outtransitionlst.size()<=0)) return true;
		
		// get all post cond event of anaevent
		// Vector<AnalyzerEvent> allindirectpostcondevent = getAllIndirectPostCondEvent(anaevent);
		Vector<AnalyzerEvent> alldirectpostcondevent = getSameLevelDirectPostCondEvent(anaevent);
		if (alldirectpostcondevent==null){
			System.out.println("**** Found a disconnected event " + anaevent.toLogString());
			StackTraceWrapper stackwrapper = TraceLogger.findStackTraceForEvent(anaevent);
			if (stackwrapper==null){
				System.out.println("Can't find stack trace");
			} else{
				System.out.println("** Stack trace start *** ");
				Vector<String> stacktracestring = stackwrapper.getStackTraceString();
				for (int i=0; i<stacktracestring.size(); i++){
					System.out.println(stacktracestring.get(i));
				}
				System.out.println("** Stack trace end *** \n");
			}
			return true;
		}
				
		Iterator iter = outtransitionlst.iterator();
		while (iter.hasNext()){
			Transition outtransition = (Transition) iter.next();
			boolean matchnexttrans = false;
			for (int i=0; i<alldirectpostcondevent.size(); i++){
				if (doMatch(alldirectpostcondevent.get(i), outtransition)){
					matchnexttrans = true;
					// break;
				}
			}
			
			if (!matchnexttrans){
				System.out.println("--- Failed to exact-match for protocol ");
				XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) outtransition.getTrigger());
				System.out.println("--- " + anaevent.toLogString());
			}
		}		

		for (int i=0; i<alldirectpostcondevent.size(); i++){
			AnalyzerEvent postcondevent = alldirectpostcondevent.get(i);
			if (postcondevent.getMatchedDefinitionEvent()==null){
				System.out.println("--- Failed to exact-match for execution " + 
						getSameLevelDirectPostCondEvent(postcondevent) + " " +
						postcondevent.toLogString());	
				System.out.println("---");
				Iterator iter2 = outtransitionlst.iterator();
				while (iter2.hasNext()){
					Transition outtransition = (Transition) iter2.next();	
					XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) outtransition.getTrigger());
				}		
			}
		}
		
		return true;
	}
	*/
	
	/**
	 * This check if an anaevent is fully matched with the protocol by recursively
	 * check matched for all post conditions (execution vs. protocol)
	 * Support AND and OR
	 * 
	 * @param anaevent
	 * @param transition
	 * @return
	 */
	/*
	public static boolean isEventExecAndDefMatchedRecursivily(AnalyzerEvent anaevent, Transition transition){
		// make sure all event parameters are the same
		if (!compareEventParamsBetweenExecAndDef(anaevent, transition)) return false;
		
		// System.out.println("Find partial match for " + anaevent.getDisplayTitle());
		// XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) transition.getTrigger());
		
		// check if any post condition for the prototype
		StateVertex outvertex = transition.getTarget();
		if (outvertex==null) return true;
		Collection<Transition> outtransitionlst = outvertex.getOutgoing();
		if ((outtransitionlst==null) || (outtransitionlst.size()<=0)) return true;
		
		
		// get all post cond event of anaevent
		Vector<AnalyzerEvent> allindirectpostcondevent = getAllIndirectPostCondEvent(anaevent);
		if (allindirectpostcondevent==null) return false;
				
		Iterator iter = outtransitionlst.iterator();
		while (iter.hasNext()){
			Transition outtransition = (Transition) iter.next();
			boolean matchnexttrans = false;
			for (int i=0; i<allindirectpostcondevent.size(); i++){
				if (isFullyMatchedEvent(allindirectpostcondevent.get(i), outtransition)){
					matchnexttrans = true;
					break;
				}
			}
			
			if (!matchnexttrans){
				System.out.println("Failed to match for ");
				XMIImporter.printCollection(outtransition.getTrigger().getParameter());
				return false; // can't find any exec match that trans				
			}
		}
		return true;
	}
	*/
	
	/**
	 * Find the match score (number of match) between a list of anaevent and list of transition
	 * @param anaeventlst
	 * @param outtransitionlst
	 * @return
	 */
	public static int getMatchScoreBetweenExecAndDefForPostCondition(
			Vector<AnalyzerEvent> anaeventlst, Collection<Transition> outtransitionlst){
		if ((anaeventlst==null) || (anaeventlst.size()<=0)) return 0;
		int score = 0;
		Iterator iter=anaeventlst.iterator();
		while (iter.hasNext()){
			AnalyzerEvent anaevent = (AnalyzerEvent) iter.next();
			if (findMatchedTransitionForEvent(anaevent, outtransitionlst)!=null) score++;
		}
		return score;
	}
	
	/**
	 * Find a best match between a list of anaevent and different possibilities of list of transition
	 * @param anaeventlst
	 * @param transitionpossibilitylst
	 * @return
	 */
	public static Collection<Transition> findBestMatchBetweenExecAndDefForPostCondition(
			Vector<AnalyzerEvent> anaeventlst, Collection<Collection> transitionpossibilitylst){		
		int bestscore = -1;
		Collection<Transition> bestpossibility = null;
		// try each possibility to find best score
		Iterator iter = transitionpossibilitylst.iterator();
		while (iter.hasNext()){
			Collection<Transition> apossibility = (Collection<Transition>) iter.next();
			int score = getMatchScoreBetweenExecAndDefForPostCondition(anaeventlst, apossibility);
			if (score>bestscore) {
				bestscore = score;
				bestpossibility = apossibility;
			}
		}
		return bestpossibility;
	}
	
	public static void doRecursiveMatchingBetweenExecAndDef(
			Vector<AnalyzerEvent> anaeventlst, Collection<Transition> outtransitionlst){
		
		// if protocol has no requirement --> no need to match
		if ((outtransitionlst==null) || (outtransitionlst.size()<=0)) return;
		
		/*
		Iterator iter = outtransitionlst.iterator();
		while (iter.hasNext()){
			Transition outtransition = (Transition) iter.next();
			boolean matchnexttrans = false;
			for (int i=0; i<alldirectpostcondevent.size(); i++){
				if (doMatch(alldirectpostcondevent.get(i), outtransition)){
					matchnexttrans = true;
					// break;
				}
			}
			
			if (!matchnexttrans){
				System.out.println("--- Failed to exact-match for protocol ");
				XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) outtransition.getTrigger());
				System.out.println("--- " + anaevent.toLogString());
			}
		}		

		for (int i=0; i<alldirectpostcondevent.size(); i++){
			AnalyzerEvent postcondevent = alldirectpostcondevent.get(i);
			if (postcondevent.getMatchedDefinitionEvent()==null){
				System.out.println("--- Failed to exact-match for execution " + 
						getSameLevelDirectPostCondEvent(postcondevent) + " " +
						postcondevent.toLogString());	
				System.out.println("---");
				Iterator iter2 = outtransitionlst.iterator();
				while (iter2.hasNext()){
					Transition outtransition = (Transition) iter2.next();	
					XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) outtransition.getTrigger());
				}		
			}
		}
		
		if ((anaeventlst==null) || (anaeventlst.size()<=0)) return 0;
		int score = 0;
		Iterator iter=anaeventlst.iterator();
		while (iter.hasNext()){
			AnalyzerEvent anaevent = (AnalyzerEvent) iter.next();
			if (findMatchedTransitionForEvent(anaevent, outtransitionlst)!=null) score++;
		}
		return score;
		*/
	}
	
	public static boolean doRecursiveMatchingBetweenExecAndDef(
			AnalyzerEvent anaevent, Transition transition){		
		// make sure the 2 not matched before
		if (transition==anaevent.getMatchedDefinitionEvent()) return true;
		
		// if event parameters do not match --> events not matched either
		if (!compareEventParamsBetweenExecAndDef(anaevent, transition)) return false;
		
		// so the 2 events have parameters matched, check if this exec-event has
		// previous match with other event def?
		if (anaevent.getMatchedDefinitionEvent()==null){
			// not yet, so match between this exec-event and the def-event		
			anaevent.setMatchedDefinitionEvent(transition);				
		} else{
			// there was a previous match --> found duplicate match
			// TO DO
			System.out.println("----- Ambiguous: Event " + anaevent.getDisplayTitle() + " matched both ");
			XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) ((Transition)anaevent.getMatchedDefinitionEvent()).getTrigger());
			XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) transition.getTrigger());
			System.out.println("----- End Ambiguous");			
		}
		
		// now continue to check match for post conditions and out-transitions
		// get all possibilities of out-transitions
		Collection<Collection> outtransitionpossibilitylst = 
				XMIImporter.getHierachyOutTransitionListOf(transition);
		if (outtransitionpossibilitylst==null) return true;

		// get all direct post condition on same level (TODO: get all direct post condition from all layers)
		Vector<AnalyzerEvent> allpostcondevent = getSameLevelDirectPostCondEvent(anaevent);
		Collection<Transition> besttransitionlst = 
			findBestMatchBetweenExecAndDefForPostCondition(allpostcondevent, outtransitionpossibilitylst);
		
		
		
		
		/*
        TransitionRelation outrelation = Model.getFacade().getOutTransitionRelation(outvertex);
				
		// Find all post condition for the prototype
		Collection<Transition> outtransitionlst = outvertex.getOutgoing();
		// if no post condition found for prototype --> done checking
		if ((outtransitionlst==null) || (outtransitionlst.size()<=0)) return true;
		
		// get all post cond event of exec-event
		// Vector<AnalyzerEvent> allindirectpostcondevent = getAllIndirectPostCondEvent(anaevent);
		// Vector<AnalyzerEvent> alldirectpostcondevent = getSameLevelDirectPostCondEvent(anaevent);
		Vector<AnalyzerEvent> allpostcondevent = getAllIndirectPostCondEvent(anaevent);
		if (allpostcondevent==null){
			System.out.println("**** Found a disconnected event (missing required post conditions)" +
					" possibly due to bug or early termination of program:");
			System.out.println(anaevent.toLogString());
			StackTraceWrapper stackwrapper = TraceLogger.findStackTraceForEvent(anaevent);
			if (stackwrapper==null){
				System.out.println("Can't find stack trace");
			} else{
				System.out.println("** Stack trace start *** ");
				Vector<String> stacktracestring = stackwrapper.getStackTraceString();
				for (int i=0; i<stacktracestring.size(); i++){
					System.out.println(stacktracestring.get(i));
				}
				System.out.println("** Stack trace end *** \n");
			}
			return true;
		}
				
		Model.getTransitionRelationDefinedValues().isANDTransitionRelation(arg0);
		Iterator iter = outtransitionlst.iterator();
		while (iter.hasNext()){
			Transition outtransition = (Transition) iter.next();
			boolean matchnexttrans = false;
			for (int i=0; i<alldirectpostcondevent.size(); i++){
				if (doMatch(alldirectpostcondevent.get(i), outtransition)){
					matchnexttrans = true;
					// break;
				}
			}
			
			if (!matchnexttrans){
				System.out.println("--- Failed to exact-match for protocol ");
				XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) outtransition.getTrigger());
				System.out.println("--- " + anaevent.toLogString());
			}
		}		

		for (int i=0; i<alldirectpostcondevent.size(); i++){
			AnalyzerEvent postcondevent = alldirectpostcondevent.get(i);
			if (postcondevent.getMatchedDefinitionEvent()==null){
				System.out.println("--- Failed to exact-match for execution " + 
						getSameLevelDirectPostCondEvent(postcondevent) + " " +
						postcondevent.toLogString());	
				System.out.println("---");
				Iterator iter2 = outtransitionlst.iterator();
				while (iter2.hasNext()){
					Transition outtransition = (Transition) iter2.next();	
					XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) outtransition.getTrigger());
				}		
			}
		}
		
		*/
		return true;
	}
	
	/**
	 * Scan state machines (protocol definitions) and match with execution history
	 * 
	 * @param stateMachineList:		collection of StateMachine
	 */
	public Vector<AnalyzerEvent> scanProtocolModel(Collection<StateMachine> stateMachineList){
		System.out.println("------- Start scanning protocol model");
		
		Vector<AnalyzerEvent> matchedEventList = new Vector<AnalyzerEvent>();
		
		// find the source transitions from the protocol
		Collection<Transition> transitionLst = XMIImporter.getAllTransitions(stateMachineList);
		Collection<Transition> sourceTransitionLst = XMIImporter.findSourceEvents(transitionLst);
		if (sourceTransitionLst==null) return null;
		
		// find the source events from the execution history
		EnhancedAnalyzerEventList sourceEventLst = findSourceEvents();
		if (sourceEventLst==null) return null;
		
		// simple matching algorithm
		// match each source event in the protocol with the souce event in the execution
		// need to improve later
		for (int i=0; i<sourceEventLst.size(); i++){
			AnalyzerEvent anaevent = sourceEventLst.get(i);
			Iterator iter = sourceTransitionLst.iterator();
			while (iter.hasNext()){
				Transition transition = (Transition) iter.next();	
				if (doRecursiveMatchingBetweenExecAndDef(anaevent, transition)){
					// System.out.println("Find matching between " + anaevent + " and " + transition);
					matchedEventList.add(anaevent);
				}
			}
		}
		
		/*
		Iterator iter = sourceTransitionLst.iterator();
		while (iter.hasNext()){
			Transition transition = (Transition) iter.next();
			XMIImporter.printAnalyzerEvent((DefAnalyzerEvent)transition.getTrigger());
		}
		*/
		
		System.out.println("------- End scanning protocol model");
		return matchedEventList;
	}
	
	public boolean isLastNodeToTarget(AnalyzerEvent anaevent){
		Vector<AnalyzerConditionWrapperObject> postcondwrapperlst = 
			anaevent.getHierachyDirectPostCondEventWrapperList();
		if ((postcondwrapperlst==null) || (postcondwrapperlst.size()==0)) return true;
		for (int i=0; i<postcondwrapperlst.size(); i++){
			AnalyzerConditionWrapperObject postcondwrapper = postcondwrapperlst.get(i);
			AnalyzerObject condobj = postcondwrapper.getConditionObject();
			if (condobj instanceof AnalyzerEvent){
				AnalyzerEvent postcondevent = (AnalyzerEvent) condobj;
				if (postcondevent.getDistanceToGoal()<anaevent.getDistanceToGoal()) return false;
			}
		}
		return true;
	}
	
	public static boolean isAnalyzerEventContainMissingPostConditionAtHighestLevel(
			AnalyzerEvent anaevent){
		Vector<AnalyzerConditionWrapperObject> hierachyPostConditionWrapperLst =
			anaevent.getHierachyDirectPostCondEventWrapperList();
		for (int i=0; i<hierachyPostConditionWrapperLst.size(); i++){
			if (hierachyPostConditionWrapperLst.get(i).isConditionObjectMissing()) return true;
		}
		return false;
	}
	
	/**
	 * Find a list of problem that caused a missing event
	 * Each problem contains the last event (in the execution history)
	 * in the missing path to the missing event
	 * 
	 * TODO: another problem is when the first event is missing. In this case
	 * there is no last event in the missing path to report
	 * 
	 * @param missingtransition
	 * @return
	 */
	public Vector<PossibleProblem> whyNotEvent(Transition missingtransition){		
		// find all event		
		AnalyzerEventMask eventmask = new AnalyzerEventMask();
		eventmask.setToMatchAll();
		Vector<AnalyzerEvent> matchedEventList = PanoplyLogProcessor.findEvent(
				logDescriptorList, eventmask, AnalyzerEventMask.SORT_OPTION_DES);
		
		Vector<AnalyzerEvent> candidateEventList = new Vector(); 
		
		// calculate distance from each event to the final event (misssing trans)
		// based on the prototype.  If distance = unreachable --> there is no
		// path from that event type to the final event in the prototype
		// For each reachable event (not including final event), 
		// add it to the candidateEventList
		for (int i=0; i<matchedEventList.size(); i++){
			AnalyzerEvent anaevent = matchedEventList.get(i);
			anaevent.setDistanceToGoal(calculateDistance(anaevent, missingtransition));
			if ((anaevent.getDistanceToGoal()!=AnalyzerEvent.UNREACHABLE_DISTANCE)
					&& (anaevent.getDistanceToGoal()!=0)){
				candidateEventList.add(anaevent);
			}
		}	
		
		// for each reachable event in the candidateEventList
		// if it is the last node in the execution history,
		// it is the last node in the missing link
		Vector<PossibleProblem> finalEventList = new Vector(); 
		for (int i=0; i<candidateEventList.size(); i++){
			AnalyzerEvent anaevent = candidateEventList.get(i);
			if (isLastNodeToTarget(anaevent)){
				PossibleProblem prob = new PossibleProblem(anaevent);
				if (isAnalyzerEventContainMissingPostConditionAtHighestLevel(anaevent)){
					prob.setProblemDetail(PossibleProblem.ERROR_AT_LOWER_LEVEL);
				}
				finalEventList.add(prob);
			}
		}
		
		return finalEventList;
	}
	
	public int calculateDistance(AnalyzerEvent anaevent, Transition targettransition){
		if (anaevent==null) return AnalyzerEvent.UNREACHABLE_DISTANCE;
		return calculateDistance((Transition) anaevent.getMatchedDefinitionEvent(), targettransition) ;
	}
	
	public int calculateDistance(Transition trans1, Transition trans2){
		if ((trans1==null) || (trans2==null)) return AnalyzerEvent.UNREACHABLE_DISTANCE;
		if (trans1==trans2) return 0;

		// check if any post condition for the prototype
		StateVertex outvertex = trans1.getTarget();
		if (outvertex==null) return AnalyzerEvent.UNREACHABLE_DISTANCE;
		Collection<Transition> outtransitionlst = outvertex.getOutgoing();
		if ((outtransitionlst==null) || (outtransitionlst.size()<=0)) return AnalyzerEvent.UNREACHABLE_DISTANCE;
		
		int minDistance = AnalyzerEvent.UNREACHABLE_DISTANCE;
		Iterator iter = outtransitionlst.iterator();
		while (iter.hasNext()){
			Transition outtransition = (Transition) iter.next();
			int newdist = calculateDistance(outtransition, trans2);
			if ((minDistance==AnalyzerEvent.UNREACHABLE_DISTANCE) || 
					(minDistance>newdist)) minDistance = newdist;
		}
		if (minDistance==AnalyzerEvent.UNREACHABLE_DISTANCE) return AnalyzerEvent.UNREACHABLE_DISTANCE;
		else return minDistance+1;
	}
}
