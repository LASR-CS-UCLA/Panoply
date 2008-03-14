package panoply.apps.analyzer.log.processor;

import java.util.*;
import java.io.File;
import analyzer.*;
import analyzer.event.*;
import analyzer.log.io.TraceLogger;
import analyzer.log.processor.LogProcessor;
import analyzer.log.processor.PossibleProblem;
import analyzer.object.AnalyzerConditionWrapperObject;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectState;
import analyzer.object.AnalyzerPostConditionWrapperObject;
import analyzer.object.AnalyzerPreConditionWrapperObject;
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
	 * reset and import new data from desList
	 * 
	 * @param desList: list of files
	 */
	public void importLog(PanoplyLogDescriptorList desList) throws ParseFragmentException {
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
		reconstructMissingCasualEvent();
		reconstructImplicitCreatorEvent();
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
				if (!(condobj instanceof PanoplyAnalyzerEvent)){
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
					if ((postcond!=null) && (postcond instanceof PanoplyAnalyzerEvent)){
						PanoplyAnalyzerEvent postanaevent = (PanoplyAnalyzerEvent) postcond;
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

	/**
	 * @param ld
	 * process all fragments in a log descriptor ld
	 */
	public void add(PanoplyLogDescriptor ld) throws ParseFragmentException {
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
	public void add(PanoplyLogFragmentDescriptor lfd) 
		throws ParseFragmentException{
		if (lfd == null)
			return;
		// get the coressponding fragment file
		File logFile = TraceLogger.getFile2Read(lfd.dirName, lfd.fileName,
				false);
		if (logFile == null){
			throw new ParseFragmentException("Parse error at " + lfd.dirName + "  " + lfd.fileName);
		}
		
		// parse the fragment files
		
		if (!PanoplyFileLogger.parseFile(logFile, 0, this, lfd, -1)) {
			throw new ParseFragmentException("Parse error at " + lfd.dirName + "  " + lfd.fileName);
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
		
		// mask.getMaskDataComponent().print();
		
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
			DefAnalyzerEvent defanaevent = ProtocolHelper.getTriggerDae(transition);
			if (defanaevent==null) defanaevent = ProtocolHelper.getRefDae(transition);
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
	 * @return the event that matches
	 */
	public PanoplyAnalyzerEvent findEvent(AnalyzerPreConditionWrapperObject preconditionobject, 
			Vector<PanoplyAnalyzerEvent> blacklist){
		if (preconditionobject==null) return null;
		PanoplyAnalyzerEvent anaevt = findEvent(preconditionobject.getAnalyzerObjectState(), blacklist, 
					preconditionobject);
		if (anaevt!=null) return anaevt;
		return (PanoplyAnalyzerEvent) this.getCreationAnalyzerEventForObjectByUID(preconditionobject.getAnalyzerObjectID());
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
			AnalyzerPreConditionWrapperObject preconditionobject){
		if (objectstate==null) {
			// if (preconditionobject!=null) missingconditionobject.add(preconditionobject);
			return null;
		}
		String logfilelocation = objectstate.getLogFileLocation();
		String vmid = PanoplyFileLogger.getVMIDFromFileName(logfilelocation);
		PanoplyLogDescriptor ld = findLogDescriptorByVMID(vmid);
		if (ld==null) {
			// if (preconditionobject!=null) missingconditionobject.add(preconditionobject);
			return null;
		}
		// System.out.println (ld);
		PanoplyLogFragmentDescriptor lfd = ld.findFragmentByFileName(logfilelocation);
		if (lfd==null) {
			// if (preconditionobject!=null) missingconditionobject.add(preconditionobject);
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
		FlatAnalyzerConditionWrapperList precondobjlst = event.getDirectPreCondEventWrapperList();
		Vector<PanoplyAnalyzerEvent> eventlist = new Vector<PanoplyAnalyzerEvent>();
		// go through the precondition object list and trace
		// them (set up link) if haven't 
		for (int i=0; i<precondobjlst.size();i++){
			AnalyzerPreConditionWrapperObject anaprecondobj = (AnalyzerPreConditionWrapperObject) precondobjlst.get(i);
			AnalyzerObject anaobj = anaprecondobj.getConditionObject(); 
			if ((anaobj==null) || !(anaobj instanceof PanoplyAnalyzerEvent)){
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
				if (anaobj instanceof PanoplyAnalyzerEvent){
					PanoplyAnalyzerEvent precondobj = (PanoplyAnalyzerEvent) anaobj;
					eventlist.add(precondobj);
					// add the postcond link 
					AnalyzerObjectState postcondobjstate = null;
					if (anaprecondobj.getAnalyzerObjectState()!=null){
						postcondobjstate = anaprecondobj.getAnalyzerObjectState();
					} else{
						// for auto setup causal link, the precondition object
						// may not have state, so we have to create a similar state
						if (anaprecondobj.getConditionObject() instanceof PanoplyAnalyzerEvent){
							PanoplyAnalyzerEvent anaevt = (PanoplyAnalyzerEvent) anaprecondobj.getConditionObject();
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
			
			HierachyAnalyzerConditionWrapperList preHierachyCondLst = new HierachyAnalyzerConditionWrapperList();
			preHierachyCondLst.add(pananaevt.getDirectPreCondEventWrapperList());
			pananaevt.setHierachyDirectPreCondEventWrapperList(preHierachyCondLst);			

			HierachyAnalyzerConditionWrapperList postHierachyCondLst = new HierachyAnalyzerConditionWrapperList();
			postHierachyCondLst.add(pananaevt.getDirectPostCondEventWrapperList());
			pananaevt.setHierachyDirectPostCondEventWrapperList(postHierachyCondLst);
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
		return anaevent.getHierachyDirectPostCondEventWrapperList().getHighestLevelConditionAnalyzerEvent();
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
		FlatAnalyzerConditionWrapperList directpostcondeventlst = anaevent.getDirectPostCondEventWrapperList();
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
			AnalyzerEvent anaevent, Transition masktransition){
		if ((anaevent == null) || (masktransition==null)) return false;
		UIComponent anaeventcomp = anaevent.getBriefDynamicDataComponent();
		
		// extract the defAnalyzerEvent from the transition
		DefAnalyzerEvent maskdefanaevent = ProtocolHelper.getTriggerDae(masktransition);
		if (maskdefanaevent==null) maskdefanaevent = ProtocolHelper.getRefDae(masktransition);
		if (maskdefanaevent==null) return false;
		// extract all the parameters
		List<Parameter> maskparamList = maskdefanaevent.getParameter();
		
		Iterator iterator = maskparamList.iterator();
    	while (iterator.hasNext()) {
    		Parameter maskparam = (Parameter) iterator.next();
    		String maskparamname = maskparam.getName();
    		
    		// ignore param PROTOTYPE_ID_PARAM, used for GUI purpose only
    		// if (maskparamname.equals(AnalyzerEvent.UI_ID_PROTOCOL_ID.getUIDisplayName())) continue;	
    		
    		Expression paramvalueexp = maskparam.getDefaultValue(); 
    		if (paramvalueexp!=null){
    			String paramvaluestr = paramvalueexp.getBody();
    			if (paramvaluestr!=null){
    				paramvaluestr = paramvaluestr.trim();
    				if (paramvaluestr.length()==0) continue;
    				
    				UIComponent matchedcomponent = anaeventcomp.findSubComponentByLongUIName(maskparamname);
    				if (matchedcomponent==null){
    					// System.out.println("WARNING: can't find paramname in the anaevent " + maskparamname);
    					// Thread.dumpStack();
    					return false;
    				}
    				if (!paramvaluestr.equals(matchedcomponent.getRawValue())) return false;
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
	
	
	/**
	 * Match between a list of exec-event and a list of def-event (transitions)
	 * Usually called to match post-conditions of an event and out-transitions
	 * 
	 * @param anaeventlst
	 * @param transitionlst
	 */
	/*
	public static void doRecursiveMatchingBetweenExecAndDef(
			Vector<AnalyzerEvent> anaeventlst, Collection<Transition> transitionlst){		
		// if protocol has no requirement --> no need to match
		if ((transitionlst==null) || (transitionlst.size()<=0)) return;
		
		// find match for each event protocol
		Iterator iter = transitionlst.iterator();
		while (iter.hasNext()){
			Transition transition = (Transition) iter.next();
			boolean matchnexttrans = false;
			// find exec-event to match the protocol
			if (anaeventlst!=null){
				for (int i=0; i<anaeventlst.size(); i++){
					if (doRecursiveMatchingBetweenExecAndDef(anaeventlst.get(i), transition)){
						matchnexttrans = true;
						break;
					}
				}
			}
			
			// if not found match, print error
			if (!matchnexttrans){
				System.out.println("--- Failed to exact-match for protocol ");
				XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) transition.getTrigger());
				System.out.println(" (missing required post conditions)" +
						" possibly due to bug or early termination of program:");
				System.out.println("--- ");
			}
		}		
		
		// TODO: match for all exec-event
	}
	*/
	
	/**
	 * Try to match an exec-event and a transition, if matchable then recursively match the 
	 * post conditions
	 * 
	 * @param anaevent
	 * @param transition
	 * @return				: true if matchable
	 */
	/*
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
		
		doRecursiveMatchingBetweenExecAndDef(allpostcondevent, besttransitionlst);
		return true;
	}
	*/
	
	/**
	 * Scan state machines (protocol definitions) and match with execution history
	 * 
	 * @param stateMachineList:		collection of StateMachine
	 */
	public Vector<AnalyzerEvent> scanProtocolModel(ProtocolProject protocolProject){
		System.out.println("------- Start scanning protocol model");
		
		Vector<AnalyzerEvent> matchedEventList = new Vector<AnalyzerEvent>();
		
		EnhancedAnalyzerEventList enhancedevtlst = getAnalyzerEventList();
		Vector<AnalyzerEvent> evtlst = enhancedevtlst.getEventVector();
		for (int i=0; i<evtlst.size(); i++){
			PanoplyAnalyzerEvent anaevent = (PanoplyAnalyzerEvent) evtlst.get(i);
			String protocolID = anaevent.getProtocolID();
			if (protocolID!=null){
				Transition transition = protocolProject.findTransitionByProtocolID(protocolID);
				if (transition==null){
					System.out.println("ERROR: Cannot find protocol ID " + protocolID);
					anaevent.setMatchedDefinitionEvent(null);	
				} else{
					if (!compareEventParamsBetweenExecAndDef(anaevent, transition)) {
						System.out.println("ERROR: Protocol matched but the component not " + protocolID 
								+ " " + anaevent.getSelfGeneratedEventID());
						anaevent.setMatchedDefinitionEvent(null);
					} else{
						anaevent.setMatchedDefinitionEvent(transition);		
						matchedEventList.add(anaevent);		
					}
				}
			}
		}
			
		System.out.println("------- End scanning protocol model");
		return matchedEventList;
	}
	/*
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
		
		System.out.println("------- End scanning protocol model");
		return matchedEventList;
	}
	*/
	
	/**
	 * Check if an exec-event is the last node that can reach the goal (missing event)
	 * (no post-condition can be closer to the goal than the exec-event)
	 * 
	 * @param anaevent
	 * @return
	 */
	public boolean isLastNodeToTarget(AnalyzerEvent anaevent){
		Vector<AnalyzerEvent> postcondeventlst = 
			anaevent.getHierachyDirectPostCondEventWrapperList().getHighestLevelConditionAnalyzerEvent();
		if ((postcondeventlst==null) || (postcondeventlst.size()==0)) return true;
		for (int i=0; i<postcondeventlst.size(); i++){
			AnalyzerEvent postcondevent = postcondeventlst.get(i);
			if (postcondevent.getDistanceToGoal()<anaevent.getDistanceToGoal()) return false;
		}
		return true;
	}
	
	public static boolean isAnalyzerEventContainMissingPostConditionAtHighestLevel(
			AnalyzerEvent anaevent){
		FlatAnalyzerConditionWrapperList directpostcondwrapperlst =  anaevent.getDirectPostCondEventWrapperList();
		for (int i=0; i<directpostcondwrapperlst.size(); i++){
			AnalyzerConditionWrapperObject directwrapper = directpostcondwrapperlst.get(i);
			AnalyzerObjectState state = directwrapper.getAnalyzerObjectState();
			if ((state!=null) && state.isImmediateChildren()){
				// found an immediate children, now make sure there is a corresponding parent
				boolean foundparent = false;
				for (int j=0; j<directpostcondwrapperlst.size(); j++){
					AnalyzerConditionWrapperObject directwrapper2 = directpostcondwrapperlst.get(j);
					if (directwrapper2.getLowerLevelConditionList().contains(directwrapper)){
						foundparent = true;
						break;
					}					
				}
				if (!foundparent) return true;
			}
		}
		/*
		Vector<AnalyzerConditionWrapperObject> hierachyPostConditionWrapperLst =
			anaevent.getHierachyDirectPostCondEventWrapperList();
		for (int i=0; i<hierachyPostConditionWrapperLst.size(); i++){
			if (hierachyPostConditionWrapperLst.get(i).isConditionObjectMissing()) return true;
		}
		*/
		return false;
	}
	
	public static boolean isRootCauseOfMissingEvent(AnalyzerEvent anaevent, Vector<AnalyzerEvent> candidatelst){
		Transition transition = (Transition) anaevent.getMatchedDefinitionEvent();
		if (transition==null) return true;
		
		// get all AND transition (all condition)
		Collection<Transition> equivtranlst = ProtocolHelper.getAllEquivalentANDTransitions(transition);
		if (equivtranlst==null) return true;
		Iterator iter = equivtranlst.iterator();
		while (iter.hasNext()){
			Transition equivtran = (Transition) iter.next();
			// check if this condition is also met
			boolean condmet = false;
			for (int i=0; i<candidatelst.size(); i++){
				AnalyzerEvent evt = candidatelst.get(i);
				if (equivtran.equals(evt.getMatchedDefinitionEvent())){
					condmet = true;
					break;
				}
			}
			// if one equiv cond is not met, then this is not a root cause
			if (!condmet) return false;
		}		
		return true;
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
		
		// For each reachable event (not including final event), 
		// add it to the candidateEventList
		
		// for each exec-event
		for (int i=0; i<matchedEventList.size(); i++){
			AnalyzerEvent anaevent = matchedEventList.get(i);
			
			// calculate distance from each exec-event to the final def-event (misssing trans)
			// based on the prototype.  
			anaevent.setDistanceToGoal(calculateDistance(anaevent, missingtransition));
			
			// is this exec-event is reachable to the final def-event according to the protocol?
			if ((anaevent.getDistanceToGoal()!=AnalyzerEvent.UNREACHABLE_DISTANCE)
					&& (anaevent.getDistanceToGoal()!=0)){
				// yes, add it to the candidate event list
				candidateEventList.add(anaevent);
			}
		}	
		
		// only keep the candidate which is the last node to the target
		// because the missing event is the one after it
		for (int i=0; i<candidateEventList.size();){
			AnalyzerEvent anaevent = candidateEventList.get(i);
			if (!isLastNodeToTarget(anaevent)){
				candidateEventList.remove(i);
			} else i++;
		}
		
		// clean up to make sure only contain the root cause
		for (int i=0; i<candidateEventList.size();){
			AnalyzerEvent anaevent = candidateEventList.get(i);
			if (!isRootCauseOfMissingEvent(anaevent, candidateEventList)){
				candidateEventList.remove(i);
			} else i++;
		}
		
		// for each reachable event in the candidateEventList
		// if it is the last node in the execution history,
		// it is the last node in the missing link
		Vector<PossibleProblem> finalEventList = new Vector(); 
		for (int i=0; i<candidateEventList.size(); i++){
			AnalyzerEvent anaevent = candidateEventList.get(i);
			PossibleProblem prob = new PossibleProblem(anaevent);
			// why do we need this funtion?????
			if (isAnalyzerEventContainMissingPostConditionAtHighestLevel(anaevent)){
				prob.setProblemDetail(PossibleProblem.ERROR_AT_LOWER_LEVEL);
			}
			finalEventList.add(prob);
		}
		
		return finalEventList;
	}
	
	/**
	 * Calculate the distance from the exec-event to the def-event (targettransition)
	 * according to the protocol definition
	 *
	 * @param anaevent
	 * @param targettransition
	 * @return					: the distance or UNREACHABLE_DISTANCE for exec-event that cannot lead to the target
	 */
	public int calculateDistance(AnalyzerEvent anaevent, Transition targettransition){
		if (anaevent==null) return AnalyzerEvent.UNREACHABLE_DISTANCE;
		return calculateDistance((Transition) anaevent.getMatchedDefinitionEvent(), targettransition) ;
	}
	
	/**
	 * Calculate the distance from the def-event trans1 to the def-event trans2
	 * according to the protocol definition
	 * 
	 * @param trans1
	 * @param trans2
	 * @return			: the distance or UNREACHABLE_DISTANCE
	 */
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
