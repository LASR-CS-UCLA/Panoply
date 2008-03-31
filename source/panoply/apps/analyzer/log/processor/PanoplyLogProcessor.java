package panoply.apps.analyzer.log.processor;

import java.util.*;
import java.io.File;
import analyzer.*;
import analyzer.event.*;
import analyzer.log.LogFragmentDescriptor;
import analyzer.log.io.TraceLogger;
import analyzer.log.processor.LogProcessor;
import analyzer.log.processor.ParseFragmentException;
import analyzer.log.processor.PossibleProblem;
import analyzer.object.AnalyzerConditionWrapperObject;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectState;
import analyzer.object.AnalyzerPostConditionWrapperObject;
import analyzer.protocoldef.*;
import org.omg.uml.behavioralelements.statemachines.*;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.foundation.datatypes.Expression;
import panoply.apps.analyzer.log.PanoplyLogFragmentDescriptor;
import panoply.apps.analyzer.log.io.PanoplyFileLogger;

public class PanoplyLogProcessor extends LogProcessor {	
	public PanoplyLogProcessor() {
		super();
	}

	// *******************************************************************************
	// ************************* BEGIN SEARCH LOG ************************************
	// *******************************************************************************
	
	/**
	 * TO BE MOVED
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
			EventTemplate eventtemplate = ProtocolHelper.getEventTemplate(transition);
			if (mask.isMatched(eventtemplate)) matchedTransitionList.add(transition);
		}		
		
		return matchedTransitionList;
	}

	// *******************************************************************************
	// ************************* END SEARCH LOG **************************************
	// *******************************************************************************
	
	
	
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
	/*
	public static Vector<AnalyzerEvent> getSameLevelDirectPostCondEvent(AnalyzerEvent anaevent){
		return anaevent.getHierachyDirectPostCondEventWrapperList().getHighestLevelConditionAnalyzerEvent();
	}
	*/
 	
	/*
	public static Vector<AnalyzerEvent> getAllIndirectPostCondEvent(AnalyzerEvent anaevent){
		Vector<AnalyzerEvent> indirectpostcondeventlst = new Vector<AnalyzerEvent>();
		getAllIndirectPostCondEvent(anaevent, indirectpostcondeventlst);
		return indirectpostcondeventlst;
	}
	*/
	
	
	/**
	 * Depth first search
	 * 
	 * @param anaevent
	 * @param indirectpostcondeventlst
	 */
	/*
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
	*/
	
	/**
	 * TO BE REMOVED
	 * Compare if the parameters of the exec and def event are the same 
	 * (by comparing the values of the attributes) - Partial Match
	 * 
	 * @param anaevent	:		event from execution history
	 * @param transition:		event from definition
	 * @return			: 		true if the same 
	 */
	/*
	public static boolean compareEventParamsBetweenExecAndDef(
			AnalyzerEvent anaevent, Transition masktransition){
		if ((anaevent == null) || (masktransition==null)) return false;
		UIComponent anaeventcomp = anaevent.getBriefDynamicDataComponent();
		
		// extract the defAnalyzerEvent from the transition
		EventTemplate maskevttmp = ProtocolHelper.getEventTemplate(masktransition);
		if (maskevttmp==null) return false;
		// extract all the parameters
		List<Parameter> maskparamList = maskevttmp.getParameter();
		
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
	*/
	
	/**
	 * Find a match in transition list (protocol definition) for an anaevent (execution history)
	 * 
	 * @param anaevent
	 * @param transitionlst
	 * @return
	 */
	/*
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
	*/
	
	
	/**
	 * Find the match score (number of match) between a list of anaevent and list of transition
	 * @param anaeventlst
	 * @param outtransitionlst
	 * @return
	 */
	/*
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
	*/
	
	/**
	 * Find a best match between a list of anaevent and different possibilities of list of transition
	 * @param anaeventlst
	 * @param transitionpossibilitylst
	 * @return
	 */
	/*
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
	*/
	
	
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
		Transition transition = null;	// = (Transition) anaevent.getMatchedDefinitionEvent();
		// TO BE FIXED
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
				// TEMP COMMENT OUT
				// if (equivtran.equals(evt.getMatchedDefinitionEvent())){
				// 	condmet = true;
				// 	break;
				// }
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
		Vector<AnalyzerEvent> matchedEventList = findEvent(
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
	 * TO BE FIXED
	 * Calculate the distance from the exec-event to the def-event (targettransition)
	 * according to the protocol definition
	 *
	 * @param anaevent
	 * @param targettransition
	 * @return					: the distance or UNREACHABLE_DISTANCE for exec-event that cannot lead to the target
	 */
	public int calculateDistance(AnalyzerEvent anaevent, Transition targettransition){
		if (anaevent==null) return AnalyzerEvent.UNREACHABLE_DISTANCE;
		return calculateDistance((Transition) anaevent.getClosedMatchedTransitions().get(0), targettransition) ;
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
