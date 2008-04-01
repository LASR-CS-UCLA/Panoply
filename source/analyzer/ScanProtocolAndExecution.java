package analyzer;

import java.util.Iterator;
import java.util.List;
import java.util.Vector;

import org.omg.uml.behavioralelements.statemachines.EventTemplate;
import org.omg.uml.behavioralelements.statemachines.Transition;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.foundation.datatypes.Expression;

import analyzer.event.AnalyzerEvent;
import analyzer.protocoldef.ProtocolHelper;
import analyzer.protocoldef.ProtocolProject;

public class ScanProtocolAndExecution {
	
	/**
	 * Scan protocol definitions and match with execution history
	 * 
	 */
	public static Vector<AnalyzerEvent> scanProtocol(
			Vector<AnalyzerEvent> evtlst,
			ProtocolProject protocolProject
			){
		System.out.println("------- Start scanning protocol model");

		Vector<AnalyzerEvent> singleMatchLst = findMatchedEventTemplateAndPossibleTransitionForAnalyzerEvent(evtlst, protocolProject);
		checkCausalForAnalyzerEventWithSingleTransitionMatch(singleMatchLst);
		
		

		System.out.println("------- End scanning protocol model");
		
		return null;
		
		/*
		
		
		
		Vector<AnalyzerEvent> matchedEventList = new Vector<AnalyzerEvent>();
		int ignoredEventCount = 0;
		int ambiguousEventCount = 0;
		
		
		for (int i=0; i<evtlst.size(); i++){
			AnalyzerEvent anaevent = evtlst.get(i);
			Vector<EventTemplate> evttmplst = findClosedMatchEventTemplate(anaevent, protocolProject);
			if (evttmplst==null) ignoredEventCount++;
			else{
				if (evttmplst.size()>1){
					System.out.println("WARNING: Found multiple matching event template for analyzer event " 
							+ anaevent.getSelfGeneratedEventID());
				}
				Vector<Transition> candidatetranslst = ProtocolHelper.getTransitionsThatUse(evttmplst);
				
				Vector<Transition> closedmatchtranslst = findClosedMatchTransitions(anaevent, candidatetranslst);
				anaevent.setMatchedTransitions(closedmatchtranslst);
				if (closedmatchtranslst.size()>0) matchedEventList.add(anaevent);
				if (closedmatchtranslst.size()>1){
					ambiguousEventCount++;
					System.out.println("Ambiguous for analyzer event " + anaevent.getSelfGeneratedEventID());
				}
			}
		}
			
		System.out.println("Ignore " + ignoredEventCount + " analyzer event with no matched event template");
		System.out.println("Ambiguous event " + ambiguousEventCount);
		System.out.println("------- End scanning protocol model");
		return matchedEventList;
		*/
	}
	
	/**
	 * Find matched event template and POSSIBLE matched transition for analyzer events
	 * (In other word, it ONLY looks for match with the parameters, not the casual relationship yet)
	 * 
	 * @param evtlst
	 * @param protocolProject
	 * @return:		List of analyzer events that match with ONLY a single transition
	 */
	static Vector<AnalyzerEvent> findMatchedEventTemplateAndPossibleTransitionForAnalyzerEvent(
			Vector<AnalyzerEvent> evtlst,
			ProtocolProject protocolProject
			){
		
		Vector<AnalyzerEvent> singleMatchEventList = new Vector<AnalyzerEvent>();
		int ignoredEventCount = 0;
		int ambiguousCount = 0;
		
		for (int i=0; i<evtlst.size(); i++){
			AnalyzerEvent anaevent = evtlst.get(i);
			// Vector<EventTemplate> evttmplst = findClosedMatchEventTemplate(anaevent, protocolProject);
			Vector<EventTemplate> evttmplst = findAllMatchEventTemplate(anaevent, protocolProject);
			if ((evttmplst==null) || (evttmplst.size()<=0)) ignoredEventCount++;
			else{
				if (evttmplst.size()>1){
					System.out.println("WARNING: Found multiple matching event template for analyzer event " 
							+ anaevent.getSelfGeneratedEventID());
				}
				Vector<Transition> candidatetranslst = ProtocolHelper.getTransitionsThatUse(evttmplst);
				
				anaevent.setParamMatchedTransitions(candidatetranslst);
				if (candidatetranslst.size()<=0){
					System.out.println("WARNING: can't find transition that use matched event template for "
							+ anaevent.getSelfGeneratedEventID());
				} else if (candidatetranslst.size()==1){
					// anaevent.setClosedMatchedTransitions(candidatetranslst);
					singleMatchEventList.add(anaevent);
				} else if (candidatetranslst.size()>1){
					ambiguousCount++;
					// System.out.println("1st phase: Ambiguous (match more than 1 transitions) analyzer event " + anaevent.getSelfGeneratedEventID());
				}
			}
		}
			
		System.out.println("Ignore " + ignoredEventCount + " analyzer event with no matched event template");
		System.out.println("Found " + ambiguousCount + " analyzer event match with multiple transitions");
		return singleMatchEventList;
	}
	
	/**
	 * Event that match with single transition is in a high probability to match that transition
	 * This will confirm if the immediate causal relationship follow the protocol definition.
	 * If so, then we can highly believe the event must match that transition
	 * 2 immediate causal relationship binding:
	 * 	Pre: if not satisfy the pre: high chance of not matching due to incomplete protocol, or bug
	 *  Post: if not satisfy the post: hard to say: post hasn't have time to happen yet, or incomplete protocol/bug
	 * 
	 * ASUMING: Pre if not satisfy: incomple protocol, not bug --> not matching, not potential either
	 * 			Post if not satisfy: simply not matching, but still keep in potential list
	 * @param singleMatchList
	 */
	static void checkCausalForAnalyzerEventWithSingleTransitionMatch(
			Vector<AnalyzerEvent> singleMatchList){
		System.out.println("checkCausalForAnalyzerEventWithSingleTransitionMatch for " + 
				singleMatchList.size() + " events");
		Vector<Transition> errtrans = new Vector<Transition>();
		int matchedevent = 0;
		for (int i=0; i<singleMatchList.size();i++){
			AnalyzerEvent anaevt = singleMatchList.get(i);    
			Vector<Transition> translst = anaevt.getParamMatchedTransitions();
			if (translst.size()!=1){
				System.out.println("ERROR: The list contain event that match multiple transition " + anaevt.getSelfGeneratedEventID());
				continue;
			} 
			Transition trans = translst.get(0);
			if (!verifyPreCausal(anaevt, trans)){
				
				if (!errtrans.contains(trans)){
					System.out.println("Mismatch in pre condition between execution and protocol for anaevt="
							+ anaevt.getSelfGeneratedEventID() + " - trans="
							+ trans.getRefid() + " " + trans.getName());

					HierachyAnalyzerConditionWrapperList condwrapperlst = anaevt.getHierachyDirectPreCondEventWrapperList();
					Vector<AnalyzerEvent> anaevtlst = condwrapperlst.getAllConditionAnalyzerEvent();
					for (int k=0; k<anaevtlst.size(); k++){
						if (anaevtlst.get(k).getParamMatchedTransitions().size()>0)
							System.out.println(anaevtlst.get(k).getParamMatchedTransitions().get(0).getRefid());
					}
					
					errtrans.add(trans);
				}
				
				continue;
			}
			if (!verifyPostCausal(anaevt, trans)){

				if (!errtrans.contains(trans)){
					System.out.println("Mismatch in post condition between execution and protocol for anaevt="
							+ anaevt.getSelfGeneratedEventID() + " - trans="
							+ trans.getRefid());
					errtrans.add(trans);
				}
				continue;
			}
			anaevt.setCausalMatchedTransitions(translst);
			anaevt.setClosedMatchedTransitions(translst);
			matchedevent++;
		}
		System.out.println("Adding causal, singletransitionmatch reduce to " + matchedevent);
	}
	
	
	
	/**
	 * Check an analyzer event satisfy the pre causality defined in the protocol in order
	 * to truly match a transition
	 * 
	 * @param anaevt
	 * @param trans
	 * @return
	 */
	static boolean verifyPreCausal(AnalyzerEvent anaevt, Transition trans){
		Vector<Vector<Transition>> hierInLst = ProtocolHelper.getHierachyInTransitionListOf(trans);
		if ((hierInLst==null) || (hierInLst.size()==0)) return true;
		// check if match at least one possibility
		int matchCount = 0;
		for (int i=0; i<hierInLst.size(); i++){
			Vector<Transition> possibility = hierInLst.get(i);	// get each possibility to test
			if (verifyPreCausal(anaevt, possibility)) matchCount++;
		}
		if (matchCount>1){
			System.out.println("WARNING: the pre conditions satisfy more than 1 possibility, anaevt=" 
					+ anaevt.getSelfGeneratedEventID() + " - trans="
					+ trans.getRefid());
		}
		return (matchCount>0);
	}
	
	/**
	 * Check an analyzer event satisfy the post causality defined in the protocol in order
	 * to truly match a transition
	 * 
	 * @param anaevt
	 * @param trans
	 * @return
	 */
	static boolean verifyPostCausal(AnalyzerEvent anaevt, Transition trans){
		Vector<Vector<Transition>> hierOutLst = ProtocolHelper.getHierachyOutTransitionListOf(trans);
		if ((hierOutLst==null) || (hierOutLst.size()==0)) return true;
		// check if match at least one possibility
		int matchCount = 0;
		for (int i=0; i<hierOutLst.size(); i++){
			Vector<Transition> possibility = hierOutLst.get(i);	// get each possibility to test
			if (verifyPostCausal(anaevt, possibility)) matchCount++;
		}
		if (matchCount>1){
			// ok to satisfy more than 1 possibility though (for post)
			System.out.println("WARNING: the post conditions satisfy more than 1 possibility, anaevt=" 
					+ anaevt.getSelfGeneratedEventID() + " - trans="
					+ trans.getRefid() + " OK for post");
		}
		return (matchCount>0);
	}
	
	/**
	 * Verify that an analyzer event satisfy the pre causality by causing a list
	 * of post conditions
	 * 
	 * @param anaevt
	 * @param inpossibility
	 * @return
	 */
	static boolean verifyPreCausal(AnalyzerEvent anaevt, Vector<Transition> inpossibility){
		if ((inpossibility==null) || (inpossibility.size()<=0)) return true;
		HierachyAnalyzerConditionWrapperList hiercondwrapperlst = anaevt.getHierachyDirectPreCondEventWrapperList();
		Vector<AnalyzerEvent> hieranaevtlst = hiercondwrapperlst.getAllConditionAnalyzerEvent();
		
		FlatAnalyzerConditionWrapperList impcondwrapperlst = anaevt.getImplicitCreatorPreCondEventWrapperList();
		Vector<AnalyzerEvent> impanaevtlst = impcondwrapperlst.getAllConditionAnalyzerEvent();
		
		for (int i=0; i<inpossibility.size(); i++){
			Transition trans = inpossibility.get(i);
			// make sure this transition is in the real condition list
			if (!verifyContainTransition(hieranaevtlst, trans) &&
					!verifyContainTransition(impanaevtlst, trans)) return false;			
		}
		// All out transitions are satisfied
		return true;
	}
	
	/**
	 * Verify that an analyzer event satisfy the post causality by causing a list
	 * of post conditions
	 * 
	 * @param anaevt
	 * @param outpossibility
	 * @return
	 */
	static boolean verifyPostCausal(AnalyzerEvent anaevt, Vector<Transition> outpossibility){
		if ((outpossibility==null) || (outpossibility.size()<=0)) return true;
		HierachyAnalyzerConditionWrapperList hiercondwrapperlst = anaevt.getHierachyDirectPostCondEventWrapperList();
		Vector<AnalyzerEvent> hieranaevtlst = hiercondwrapperlst.getAllConditionAnalyzerEvent();
		
		Vector<AnalyzerEvent> impanaevtlst = null;
		FlatAnalyzerConditionWrapperList impcondwrapperlst = anaevt.getImplicitCreatorPostCondEventWrapperList();
		if (impcondwrapperlst!=null) impanaevtlst = impcondwrapperlst.getAllConditionAnalyzerEvent();
		
		for (int i=0; i<outpossibility.size(); i++){
			Transition trans = outpossibility.get(i);
			// make sure this transition is in the real condition list
			if (!verifyContainTransition(hieranaevtlst, trans) &&
					!verifyContainTransition(impanaevtlst, trans)) return false;	
		}
		// All out transitions are satisfied
		return true;
	}
	
	/**
	 * Verify that a list of analyzer event contains an event that closed matched to a transition
	 * 
	 * @param anaevtlst
	 * @param trans
	 * @return
	 */
	static boolean verifyContainTransition(Vector<AnalyzerEvent> anaevtlst, Transition trans){
		if (anaevtlst==null) return false;
		for (int i=0; i<anaevtlst.size(); i++){
			AnalyzerEvent anaevt = anaevtlst.get(i);
			if (anaevt.getParamMatchedTransitions().contains(trans)) return true;
		}
		return false;
	}
	
	/**
	 * Find all event templates that CLOSED MATCH to an analyzer event:
	 * 1) Parameters must mach
	 * 2) Take the more specific one (sub event template) rather than 
	 * the general one (parent event template)
	 * 
	 * @param anaevt:		the analyzer events
	 * @return:				all event templates that CLOSED MATCH to the analyzer event
	 */
	public static Vector<EventTemplate> findClosedMatchEventTemplate(
			AnalyzerEvent anaevt,
			ProtocolProject protocolProject
			){
		Vector<EventTemplate> allmatchlst = findAllMatchEventTemplate(anaevt, protocolProject);
		return ProtocolHelper.filterOutParentEventTemplate(allmatchlst);
	}

	/**
	 * Find all event templates that CLOSED MATCH to an analyzer event.
	 * This is more general than the findClosedMatchEventTemplate
	 * 
	 * 1) Parameters must mach
	 * 2) Take all specific (sub event template) and general event templates (parent event template)
	 * 
	 * @param anaevt
	 * @param protocolProject
	 * @return
	 */
	public static Vector<EventTemplate> findAllMatchEventTemplate(
			AnalyzerEvent anaevt,
			ProtocolProject protocolProject
			){
		String codeID = anaevt.getCodeID();
		if (codeID==null) return null;
		else{
			Vector<EventTemplate> evttmplst = protocolProject.findEventTemplateByCodeID(codeID);
			if ((evttmplst==null) || (evttmplst.size()<=0)){
				System.out.println("Can't find EventTemplate to match code ID " + codeID);
				return null;
			}
			Vector<EventTemplate> candidates = new Vector();
			for (int i=0; i <evttmplst.size(); i++){
				EventTemplate evttmp = evttmplst.get(i);
				if (compareEventParameters(anaevt, evttmp)) candidates.add(evttmp);
			}
			return candidates;
		}
	}
	
	/**
	 * Compare the parameters of the exec AnalyzerEvent the protocol EventTemplate 
	 * (by comparing the values of the attributes) - Partial Match
	 * 
	 * @param anaevent:				event from execution history
	 * @param eventtemplate:		eventtemplate from the protocol
	 * @return:				 		true if equal 
	 */
	public static boolean compareEventParameters(
			AnalyzerEvent anaevent, EventTemplate eventtemplate){
		if ((anaevent == null) || (eventtemplate==null)) return false;
		UIComponent anaeventcomp = anaevent.getBriefDynamicDataComponent();
		
		// extract all the parameters of the event template
		List<Parameter> maskparamList = eventtemplate.getParameter();
		
		Iterator<Parameter> iterator = maskparamList.iterator();
    	while (iterator.hasNext()) {
    		Parameter maskparam = iterator.next();
    		String maskparamname = maskparam.getName();	
    		
    		Expression paramvalueexp = maskparam.getDefaultValue(); 
    		if (paramvalueexp!=null){
    			String paramvaluestr = paramvalueexp.getBody();
    			if (paramvaluestr!=null){
    				paramvaluestr = paramvaluestr.trim();
    				if (paramvaluestr.length()==0) continue;
    				
    				// find the corresponding param in the analyzer event
    				UIComponent matchedcomponent = anaeventcomp.findSubComponentByLongUIName(maskparamname);
    				if (matchedcomponent==null) return false;
    				if (!paramvaluestr.equals(matchedcomponent.getRawValue())) return false;
    			}
    		}
    	}
    	return true;
	}
	
	/**
	 * Find all transitions that CLOSED MATCH to an analyzer event from a candidate list 
	 * 1) causal relationship must match between analyzer event and the transition)
	 * 2) prefer the super protocol (more specific) rather than the sub protocol (more general) 
	 * 
	 * @param anaevent
	 * @param candidatelst
	 */
	/*
	public static Vector<Transition> findClosedMatchTransitions(
			AnalyzerEvent anaevent, 
			Vector<Transition> candidatelst){
		if (candidatelst==null) return null;
		Vector<Transition> matchCausalLst = findCausalMatchTransitions(anaevent, candidatelst);
		return ProtocolHelper.filterOutSubTransition(matchCausalLst);
	}
	*/
	
	public static Vector<Transition> findCausalMatchTransitions(
			AnalyzerEvent anaevent,
			Vector<Transition> candidatelst){
		if (candidatelst==null) return null;
		Vector<Transition> matchCausalLst = new Vector<Transition>();
		
		
		
		return matchCausalLst;
	}
}
