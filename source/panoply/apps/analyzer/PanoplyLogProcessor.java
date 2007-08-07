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
	 * @param desList: list of files
	 * process all logs in the desList
	 */
	public void update(PanoplyLogDescriptorList desList) {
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
	 * Find and trace 1 level (setup link to immediate) preconditional events 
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
				if (anaobj!=null) anaprecondobj.setConditionObject(anaobj);
			}
			if (anaobj==null){
				// TODO: Do something if can't find the precondobj ??? Possibly
				// resided in some files that not loaded yet.
				System.out.println("Can't find anything for " + anaprecondobj.toLogString());
			} else {
				if (anaobj instanceof PanoplyAnalyzerEvent){
					
					eventlist.add((PanoplyAnalyzerEvent) anaobj);
					((PanoplyAnalyzerEvent) anaobj).addPostCondEvent(event);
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
