package analyzer;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.Vector;

import org.omg.uml.behavioralelements.statemachines.EventTemplate;
import org.omg.uml.behavioralelements.statemachines.Transition;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.foundation.datatypes.Expression;

import analyzer.event.AnalyzerEvent;
import analyzer.gui.UIComponent;
import analyzer.object.FlatAnalyzerConditionWrapperList;
import analyzer.object.HierachyAnalyzerConditionWrapperList;
import analyzer.protocoldef.ProtocolHelper;
import analyzer.protocoldef.ProtocolProject;

public class ScanProtocolAndExecution {
	public static final int MATCH_MODE_PARAM = 0;
	public static final int MATCH_MODE_CAUSAL = 1;
	public static final int MATCH_MODE_CLOSED = 2;
	
	
	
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
		// checkCausalForAnalyzerEventWithSingleTransitionMatch(singleMatchLst);
		Vector<AnalyzerEvent> matchedEventLst = checkCausal(evtlst);
		
		

		System.out.println("------- End scanning protocol model");
		
		return matchedEventLst;
		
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
	 * ASUMING: Pre if not satisfy: incomple protocol or bug --> not matching
	 * 			Post if not satisfy: still match (not yet complete)
	 * @param singleMatchList
	 */
	static void checkCausalForAnalyzerEventWithSingleTransitionMatch(
			Vector<AnalyzerEvent> singleMatchList){
		System.out.println("checkCausalForAnalyzerEventWithSingleTransitionMatch for " + 
				singleMatchList.size() + " events");
		Vector<Transition> errtrans = new Vector<Transition>();
		int preandpostmatchedevent = 0;
		int preonlymatchedevent = 0;
		Vector<AnalyzerEvent> extraPreEvtLst = new Vector<AnalyzerEvent>();
		for (int i=0; i<singleMatchList.size();i++){
			AnalyzerEvent anaevt = singleMatchList.get(i);    
			Vector<Transition> translst = anaevt.getParamMatchedTransitions();
			if (translst.size()!=1){
				System.out.println("ERROR: The list contain event that match multiple transition " + anaevt.getSelfGeneratedEventID());
				continue;
			} 
			Transition trans = translst.get(0);
			extraPreEvtLst.removeAllElements();
			if (!verifyPreCausal(anaevt, trans, MATCH_MODE_PARAM, extraPreEvtLst)){
				
				if (!errtrans.contains(trans)){
					System.out.println("Mismatch in pre condition between execution and protocol for anaevt="
							+ anaevt.getSelfGeneratedEventID() + " - trans="
							+ trans.getRefid() + " " + trans.getName());

					HierachyAnalyzerConditionWrapperList condwrapperlst = anaevt.getHierachyDirectPreCondEventWrapperList();
					Vector<AnalyzerEvent> anaevtlst = null;
					if (condwrapperlst!=null) anaevtlst = condwrapperlst.getAllConditionAnalyzerEvent();
					for (int k=0; k<anaevtlst.size(); k++){
						if (anaevtlst.get(k).getParamMatchedTransitions().size()>0)
							System.out.println(anaevtlst.get(k).getParamMatchedTransitions().get(0).getRefid());
					}
					
					errtrans.add(trans);
				}
				
				continue;
			}
			anaevt.setCausalMatchedTransitions(translst);
			anaevt.setClosedMatchedTransitions(translst);
			preonlymatchedevent++;
			if (!verifyPostCausal(anaevt, trans, MATCH_MODE_PARAM)){
				if (!errtrans.contains(trans)){
					System.out.println("Mismatch in post condition between execution and protocol for anaevt="
							+ anaevt.getSelfGeneratedEventID() + " - trans="
							+ trans.getRefid());
					errtrans.add(trans);
				}
			} else preandpostmatchedevent++;
		}
		System.out.println("Adding causal, perfect match " + preandpostmatchedevent + " match pre-only "
				+ preonlymatchedevent);
	}
	
	/**
	 * @param evtlst:		list of event to be matched
	 * @return:				the list of event matched with a transition
	 */
	static Vector<AnalyzerEvent> checkCausal(
			Vector<AnalyzerEvent> evtlst){
		boolean neweventadded = true;
		Vector<AnalyzerEvent> extraPreEvtLst = new Vector<AnalyzerEvent>();
		int numprecausalmatched = 0;
		Vector<AnalyzerEvent> matchedEventList = new Vector<AnalyzerEvent>();
		while (neweventadded){
			neweventadded = false;
			for (int i=0; i<evtlst.size(); i++){
				AnalyzerEvent evt = evtlst.get(i);
				Vector<Transition> matchedparam = evt.getParamMatchedTransitions();
				boolean newmatchedparamadded = true;
				while (newmatchedparamadded){
					newmatchedparamadded = false;
					// find a transition that matchs parameter but not match causal yet
					// to see if we can match causal
					for (int j=0; j<matchedparam.size(); j++){
						Transition trans = matchedparam.get(j);
						Vector<Transition> matchedcausal = evt.getCausalMatchedTransitions();
						if (!matchedcausal.contains(trans)){
							// found a transition matchs param but not casual yet
							// now check if it contains a subprotocol, 
							// if so, the subprotocol must satisfy first
							if ((trans.getSubprotocol()!=null) && 
								!matchedcausal.contains(trans.getSubprotocol())) continue;	// subprotcol not match so skip it
							
							// now check if all preconditions are satisfied
							extraPreEvtLst.removeAllElements();
							if (verifyPreCausal(evt, trans, MATCH_MODE_CAUSAL, extraPreEvtLst)){
								matchedcausal.add(trans);
								addPreEventRefBySuperProtocol(evt, trans, extraPreEvtLst);
								newmatchedparamadded = true;					
								neweventadded = true;			
								numprecausalmatched++;
								if (!matchedEventList.contains(evt)) matchedEventList.add(evt);
							}
						}
					}	// for all param-matched transitions (from all protocol) 
				}	// while newmatchedparamadded (a protocol is added)
			}	// for all event list
		} // while neweventadded
		System.out.println("Causal-Matching pair (event-transition) " + numprecausalmatched);
		return matchedEventList;
	}
	
	/**
	 * Carry on the PreEventRefBySuperProtocol by checking if any pre analyzer event
	 * might be referenced by 1 level higher protocol
	 * 
	 * @param evt:				the analyzer event
	 * @param trans:			the transition that match the analyzer event
	 * @param extraAnaEvtLst:	contains pre event that use a subprotocol
	 */
	static void addPreEventRefBySuperProtocol(AnalyzerEvent evt, Transition trans, 
			Vector<AnalyzerEvent> extraPreEvtLst){

		// if this transition might be used by any super protocol
		// add the anaevent into the preEventRefBySuperProtocol
		Collection<Transition> superlst = trans.getSuperprotocol(); 
		HashMap<Transition, AnalyzerEvent>evtPreEventRefBySuperProtocol = evt.getPreEventRefBySuperProtocol();
		if (superlst!=null){
			Iterator<Transition> iter = superlst.iterator();
			while (iter.hasNext()){				
				evtPreEventRefBySuperProtocol.put(iter.next(), evt);
			}
		}
		
		// check if any of its pre-events carry any PreEventRefBySuperProtocol
		HierachyAnalyzerConditionWrapperList precondwrapperlst = evt.getHierachyDirectPreCondEventWrapperList();
		Vector<AnalyzerEvent> preanaevtlst = null;
		if (precondwrapperlst!=null) preanaevtlst = precondwrapperlst.getAllConditionAnalyzerEvent();

		FlatAnalyzerConditionWrapperList impcondwrapperlst = evt.getImplicitCreatorPreCondEventWrapperList();
		if (impcondwrapperlst!=null) preanaevtlst.addAll(impcondwrapperlst.getAllConditionAnalyzerEvent());
		
		preanaevtlst.addAll(extraPreEvtLst);		
		
		for (int i=0; i<preanaevtlst.size(); i++){
			AnalyzerEvent preevt = preanaevtlst.get(i);			
			HashMap<Transition, AnalyzerEvent> preevtmap = preevt.getPreEventRefBySuperProtocol();
			if (preevtmap.size()==0) continue;
			Set<Transition> transset = preevtmap.keySet();
			Iterator<Transition> iter = transset.iterator();
			while (iter.hasNext()){
				Transition supertrans = iter.next();
				Transition subtrans = supertrans.getSubprotocol();
				if ((subtrans!=null) && (subtrans.getStateMachine()==trans.getStateMachine())){
					// the subtrans is same level (protocol) as trans
					// so the supertrans is in 1 level up of trans
					evtPreEventRefBySuperProtocol.put(supertrans, preevtmap.get(supertrans));
				}
			}
		}
	}
	
	
	/**
	 * Verify an analyzer event satisfy the PRE causality defined in a transition
	 * 
	 * @param anaevt
	 * @param trans
	 * @param matchmode
	 * @param extraAnaEvtLst:	pre event that use a subprotocol will be added to this list
	 * @return
	 */
	static boolean verifyPreCausal(AnalyzerEvent anaevt, Transition trans, 
			int matchmode, Vector<AnalyzerEvent> extraAnaEvtLst){
		Vector<Vector<Transition>> hierInLst = ProtocolHelper.getHierachyInTransitionListOf(trans);
		if ((hierInLst==null) || (hierInLst.size()==0)) return true;
		// check if match at least one possibility
		int matchCount = 0;
		for (int i=0; i<hierInLst.size(); i++){
			Vector<Transition> possibility = hierInLst.get(i);	// get each possibility to test
			if (verifyPreCausal(anaevt, trans, possibility, matchmode, extraAnaEvtLst)) matchCount++;
		}
		if (matchCount>1){
			System.out.println("WARNING: the pre conditions satisfy more than 1 possibility, anaevt=" 
					+ anaevt.getSelfGeneratedEventID() + " - trans="
					+ trans.getRefid());
		}
		return (matchCount>0);
	}
	
	/**
	 * Verify an analyzer event satisfy the POST causality defined in a transition
	 * 
	 * @param anaevt
	 * @param trans
	 * @param matchmode
	 * @return
	 */
	static boolean verifyPostCausal(AnalyzerEvent anaevt, Transition trans, int matchmode){
		Vector<Vector<Transition>> hierOutLst = ProtocolHelper.getHierachyOutTransitionListOf(trans);
		if ((hierOutLst==null) || (hierOutLst.size()==0)) return true;
		// check if match at least one possibility
		int matchCount = 0;
		for (int i=0; i<hierOutLst.size(); i++){
			Vector<Transition> possibility = hierOutLst.get(i);	// get each possibility to test
			if (verifyPostCausal(anaevt, possibility, matchmode)) matchCount++;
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
	 * Verify that an analyzer event satisfy a list of pre causality
	 * 
	 * @param anaevt:			the analyzer event
	 * @param trans:			transition to match with
	 * @param inpossibility:	all the pre conditions that the analyzer event must satisfy
	 * @param matchmode:
	 * @param extraAnaEvtLst:	pre event that use a subprotocol will be added to this list
	 * @return
	 */
	static boolean verifyPreCausal(AnalyzerEvent anaevt, Transition trans, Vector<Transition> inpossibility, 
			int matchmode, Vector<AnalyzerEvent> extraAnaEvtLst){
		if ((inpossibility==null) || (inpossibility.size()<=0)) return true;
		HierachyAnalyzerConditionWrapperList hiercondwrapperlst = anaevt.getHierachyDirectPreCondEventWrapperList();
		Vector<AnalyzerEvent> hieranaevtlst=null;
		if (hiercondwrapperlst!=null) hieranaevtlst = hiercondwrapperlst.getAllConditionAnalyzerEvent();
		
		FlatAnalyzerConditionWrapperList impcondwrapperlst = anaevt.getImplicitCreatorPreCondEventWrapperList();
		Vector<AnalyzerEvent> impanaevtlst = null;
		if (impcondwrapperlst!=null) impanaevtlst = impcondwrapperlst.getAllConditionAnalyzerEvent();
		
		Vector<AnalyzerEvent> extrapreevtlst = new Vector<AnalyzerEvent>();
		
		for (int i=0; i<inpossibility.size(); i++){
			Transition pretrans = inpossibility.get(i);
			// check if pretrans and trans are from the same sub protocol
			if (ProtocolHelper.isFromSameSubProtocol(pretrans, trans)){
				
				// the subprotocol must be satisfied already 
				// need to find the corresponding analyzer event for sub protocol of pretrans
				AnalyzerEvent preanaevt = findPreAnalyzerEventMatchPreTransition(anaevt, trans, pretrans);
				if (preanaevt==null){
					/*
					if (trans.getRefid().equals("tid-1206148928871")){
						System.out.println("verifyPreCausal 3 ");
					}
					*/
					return false;	// can't find the corresponding analyzer event --> not match
				}
				/*
				if (trans.getRefid().equals("tid-1206148928871")){
					System.out.println("verifyPreCausal 4 " + preanaevt.getDisplayTitle()
							+ " " + preanaevt.getCausalMatchedTransitionRefids());
					Set<Transition> aset = preanaevt.getPreEventRefBySuperProtocol().keySet();
					Iterator<Transition> iter = aset.iterator();
					while (iter.hasNext()){
						System.out.println(iter.next().getRefid());
					}
				}
				*/
				// so the preanaevt satisfy the sub protocol requirement
				// still need to make sure the preanaevt also satisfy the pretrans
				if (!preanaevt.getCausalMatchedTransitions().contains(pretrans)){
					/*
					if (trans.getRefid().equals("tid-1206148928871")){
						System.out.println("verifyPreCausal 5 ");
					}
					*/
					return false;
				}
				if (!extraAnaEvtLst.contains(preanaevt)) extrapreevtlst.add(preanaevt);
			} else{			
				// make sure this transition is in the real condition list
				if (!verifyContainAnalyzerMatchTransition(hieranaevtlst, pretrans, matchmode) &&
						!verifyContainAnalyzerMatchTransition(impanaevtlst, pretrans, matchmode)) return false;			
			}
		}
		// All out transitions are satisfied
		extraAnaEvtLst.addAll(extrapreevtlst);
		return true;
	}
	
	/**
	 * Find the corresponding analyzer event that already matched with a pre transition of a transition
	 * REQUIRE: 
	 * 1) anaevt already matchs trans
	 * 2) pretrans is one of the "indirect" pre transition of trans 
	 * 
	 * @param anaevt:		The current analyzer event
	 * @param trans:		The matching transition for anaevt
	 * @param pretrans:		An upstream transition of trans
	 * @return:				The matching analyzer event mached with pretrans
	 */
	static AnalyzerEvent findPreAnalyzerEventMatchPreTransition(AnalyzerEvent anaevt, Transition trans, Transition pretrans){
		return anaevt.getPreEventRefBySuperProtocol().get(pretrans);
	}
	
	/**
	 * Verify that an analyzer event satisfy a list of post causality
	 * 
	 * @param anaevt:			the analyzer event
	 * @param outpossibility:	all the post conditions that the event must satisfy
	 * @param matchmode:
	 * @return
	 */
	static boolean verifyPostCausal(AnalyzerEvent anaevt, Vector<Transition> outpossibility, int matchmode){
		if ((outpossibility==null) || (outpossibility.size()<=0)) return true;
		HierachyAnalyzerConditionWrapperList hiercondwrapperlst = anaevt.getHierachyDirectPostCondEventWrapperList();
		Vector<AnalyzerEvent> hieranaevtlst = hiercondwrapperlst.getAllConditionAnalyzerEvent();
		
		Vector<AnalyzerEvent> impanaevtlst = null;
		FlatAnalyzerConditionWrapperList impcondwrapperlst = anaevt.getImplicitCreatorPostCondEventWrapperList();
		if (impcondwrapperlst!=null) impanaevtlst = impcondwrapperlst.getAllConditionAnalyzerEvent();
		
		for (int i=0; i<outpossibility.size(); i++){
			Transition trans = outpossibility.get(i);
			// make sure this transition is in the real condition list
			if (!verifyContainAnalyzerMatchTransition(hieranaevtlst, trans, matchmode) &&
					!verifyContainAnalyzerMatchTransition(impanaevtlst, trans, matchmode)) return false;	
		}
		// All out transitions are satisfied
		return true;
	}
	
	/**
	 * Verify that a list of analyzer event contains an event that matchs a transition
	 * 
	 * @param anaevtlst:		analyzer event list
	 * @param trans:			the transition must be matched
	 * @param matchmode:		the mode
	 * @return
	 */
	static boolean verifyContainAnalyzerMatchTransition(
			Vector<AnalyzerEvent> anaevtlst, 
			Transition trans,
			int matchmode){
		if ((anaevtlst==null) || (trans==null)) return false;
		for (int i=0; i<anaevtlst.size(); i++){
			AnalyzerEvent anaevt = anaevtlst.get(i);
			switch (matchmode){
			case MATCH_MODE_PARAM:
				if (anaevt.getParamMatchedTransitions().contains(trans)) return true;
				break;
			case MATCH_MODE_CAUSAL:
				if (anaevt.getCausalMatchedTransitions().contains(trans)) return true;
				break;
			case MATCH_MODE_CLOSED:
				if (anaevt.getClosedMatchedTransitions().contains(trans)) return true;
				break;				
			}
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
	

	
	/**
	 * @param evtlst
	 * @param transitionID
	 * @param matchMode
	 * @return
	 */
	public static Vector<AnalyzerEvent> findEventMatchTransition(
			Vector<AnalyzerEvent> evtlst, Transition transition, int matchMode){
		Vector<AnalyzerEvent> result = new Vector<AnalyzerEvent>();
		for (int i=0; i<evtlst.size(); i++){
			AnalyzerEvent anaevt = evtlst.get(i);
			switch (matchMode){
			case MATCH_MODE_PARAM:
				if (anaevt.getParamMatchedTransitions().contains(transition)) result.add(anaevt);
				break;
			case MATCH_MODE_CAUSAL:
				if (anaevt.getCausalMatchedTransitions().contains(transition)) result.add(anaevt);
				break;
			case MATCH_MODE_CLOSED:
				if (anaevt.getClosedMatchedTransitions().contains(transition)) result.add(anaevt);
				break;				
			}
		}
		return result;
	}
}
