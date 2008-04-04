package analyzer.protocoldef;

import java.util.Collection;
import java.util.Iterator;
import java.util.Vector;
import org.omg.uml.behavioralelements.statemachines.EventTemplate;
import org.omg.uml.behavioralelements.statemachines.Pseudostate;
import org.omg.uml.behavioralelements.statemachines.SimpleState;
import org.omg.uml.behavioralelements.statemachines.StateMachine;
import org.omg.uml.behavioralelements.statemachines.StateVertex;
import org.omg.uml.behavioralelements.statemachines.Transition;
import org.omg.uml.foundation.core.Classifier;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.foundation.datatypes.Expression;
import org.omg.uml.foundation.datatypes.TransitionRelation;
import org.omg.uml.foundation.datatypes.TransitionRelationEnum;
import analyzer.event.AnalyzerEvent;

public class ProtocolHelper {

    /**
     * Get possible post-transitions of a transition and store in vector
     * where each element is a sub-vector represent a possibility outcome.
     * Each subvector contains all the post-transition (AND relationship)
     * 
     * ASSUME: in the protocol, an OR always before an AND.  For example:
     * a --> (b & c) | (d & e): OK
     * a --> (b | c) & (d | e): NOT OK, it should be: a --> (b & d) | (b & e) | (c & d) | (c & e)
     *  
     * @param transition
     * @return				: a vector of subvector (OR of all AND)
     */
    public static Vector<Vector<Transition>> getHierachyOutTransitionListOf(Transition transition){
		StateVertex outvertex = transition.getTarget();
		if (outvertex==null) return null;	// usually outvertex cannot be NULL though
				
		Collection<Transition> outtransitionlst = outvertex.getOutgoing();
		if ((outtransitionlst==null) || (outtransitionlst.size()<=0)) return null;	// no out transition
		
		Vector<Vector<Transition>> result = new Vector<Vector<Transition>>();
		// check if the out relation is an OR
		if (isOutTransitionRelationAnOR(transition)){	
			// yes, it is an OR, so go for each branch
			Iterator<Transition> iter = outtransitionlst.iterator();
			while (iter.hasNext()){
				Transition outtransition = iter.next();
				if (!isFakeTransition(outtransition)){
					// this out transition is a real transition, so this branch has ONLY one transition
					Vector<Transition> subbranch = new Vector<Transition>();
					subbranch.add(outtransition);
					result.add(subbranch);
				} else{
					// this out transition is a fake transition --> so this branch MUST
					// contains an AND of other transitions
					if (!isOutTransitionRelationAnAND(outtransition)){
						System.out.println("Incorrect protocol defition 1: An AND has to follow an OR relation");
						System.exit(0);
					}		
					Vector<Transition> subbranch = verifyNoFakeTransition(getOutTransitionListOf(outtransition));
					if (subbranch!=null) result.add(subbranch);
				}
			}			
			return result;
		}
		
		// the out relation is not an OR, so it HAS to be an AND (or undefined, which assumed to be AND)
		if (!isOutTransitionRelationNull(transition) && !isOutTransitionRelationAnAND(transition)){
			System.out.println("Incorrect protocol defition 2: A transition has to be either AND or OR");
			System.exit(0);			
		}
		Vector<Transition> subbranch = verifyNoFakeTransition(getOutTransitionListOf(transition));
		if (subbranch!=null) result.add(subbranch);
		return result;
    }
    
    /**
     * Get possible pre-transitions of a transition and store in vector
     * where each element is a sub-vector represent a possibility outcome.
     * Each subvector contains all the pre-transition (AND relationship)
     * 
     * ASSUME: in the protocol, an OR always before an AND.  For example:
     * (b & c) | (d & e) --> a: OK
     * (b | c) & (d | e) --> a: NOT OK, it should be: (b & d) | (b & e) | (c & d) | (c & e) --> a 
     *  
     * @param transition
     * @return				: a vector of subvector (OR of all AND)
     */
    public static Vector<Vector<Transition>> getHierachyInTransitionListOf(Transition transition){
		StateVertex invertex = transition.getSource();
		if (invertex==null) return null;	// usually invertex cannot be NULL though
				
		Collection<Transition> intransitionlst = invertex.getIncoming();
		if ((intransitionlst==null) || (intransitionlst.size()<=0)) return null;	// no out transition
		
		Vector<Vector<Transition>> result = new Vector<Vector<Transition>>();
		// check if the in relation is an OR
		if (isInTransitionRelationAnOR(transition)){	
			// yes, it is an OR, so go for each branch
			Iterator<Transition> iter = intransitionlst.iterator();
			while (iter.hasNext()){
				Transition intransition = iter.next();
				if (!isFakeTransition(intransition)){
					// this in transition is a real transition, so this branch has ONLY one transition
					Vector<Transition> subbranch = new Vector<Transition>();
					subbranch.add(intransition);
					result.add(subbranch);
				} else{
					// this in transition is a fake transition --> so this branch MUST
					// contains an AND of other transitions
					if (!isInTransitionRelationAnAND(intransition)){
						System.out.println("Incorrect protocol defition 1: An AND has to follow an OR relation");
						System.exit(0);
					}		
					Vector<Transition> subbranch = verifyNoFakeTransition(getInTransitionListOf(intransition));
					if (subbranch!=null) result.add(subbranch);
				}
			}			
			return result;
		}
		
		// the in relation is not an OR, so it HAS to be an AND (or undefined, which assumed to be AND)
		if (!isInTransitionRelationNull(transition) && !isInTransitionRelationAnAND(transition)){
			System.out.println("Incorrect protocol defition 2: A transition has to be either AND or OR");
			System.exit(0);			
		}
		Vector<Transition> subbranch = verifyNoFakeTransition(getInTransitionListOf(transition));
		if (subbranch!=null) result.add(subbranch);
		return result;
    }
    
    /**
     * Make sure a transition list contains no fake transition.  If so print out an WARNING
     * It also convert from a collection to a vector
     * 
     * @param transcoll
     * @return:				the transition list as a new vector
     */
    protected static Vector<Transition> verifyNoFakeTransition(Collection<Transition> transcoll){
    	if ((transcoll==null) || (transcoll.size()<=0)) return null;
    	Vector<Transition> transvec = new Vector<Transition>();
    	Iterator<Transition> iter = transcoll.iterator();
    	while (iter.hasNext()){
    		Transition trans = iter.next();
    		if (isFakeTransition(trans)){
    			System.out.println("WARNING: Contain invalid fake transition " + trans);
    		} else transvec.add(trans);
    	}
    	return transvec;
    }
	
	
    /**
     * Check if this transition is fake.  A transition is fake when it is used
     * to represent a combination of other transitions.  Usually fake transition
     * is one that doesn't have neither event template AND subprotocol
     * 
     * @param transition
     * @return
     */
    public static boolean isFakeTransition(Transition transition){
    	return ((transition.getEventTemplate()==null) 
    			&& (transition.getSubprotocol()==null));
    }
    
    /**
     * Return true if the transitionrelation is an AND (a null relation is considered an AND)
     * 
     * @param transitionRelation
     * @return
     */
    public static boolean isANDTransitionRelation(Object transitionRelation){
    	if (transitionRelation==null) return true;
    	return TransitionRelationEnum.TR_AND.equals(transitionRelation);
    }
    
    
    /**
     * return true if the transitionrelation is an OR (a null relation is not an OR)
     * 
     * @param transitionRelation
     * @return
     */
    public static boolean isORTransitionRelation(Object transitionRelation){
    	return TransitionRelationEnum.TR_OR.equals(transitionRelation);
    }
    
    /**
     * Check if the OUTPUT transition relation of a transition is NULL
     * 
     * @param transition
     * @return
     */
    public static boolean isOutTransitionRelationNull(Transition transition){
    	StateVertex outvertex = transition.getTarget();
		if (outvertex==null) return true;
		if (!(outvertex instanceof SimpleState)) return true;
		SimpleState outsimplestate = (SimpleState) outvertex;		

        return (outsimplestate.getOutTransitionRelation()==null);
    }
    
    /**
     * Check if the INPUT transition relation of a transition is NULL
     * 
     * @param transition
     * @return
     */
    public static boolean isInTransitionRelationNull(Transition transition){
    	StateVertex invertex = transition.getSource();
		if (invertex==null) return true;
		if (!(invertex instanceof SimpleState)) return true;
		SimpleState insimplestate = (SimpleState) invertex;		

        return (insimplestate.getInTransitionRelation()==null);
    }
    
    /**
     * Check if the OUTPUT transition relation of a transition is an AND
     * @param transition
     * @return
     */
    public static boolean isOutTransitionRelationAnAND(Transition transition){
		StateVertex outvertex = transition.getTarget();
		if (outvertex==null) return false;
		if (!(outvertex instanceof SimpleState)) return false;
		SimpleState outsimplestate = (SimpleState) outvertex;		

        TransitionRelation outrelation = outsimplestate.getOutTransitionRelation();
		return isANDTransitionRelation(outrelation);    	
    }
    
    /**
     * Check if the INPUT transition relation of a transition is an AND
     * @param transition
     * @return
     */
    public static boolean isInTransitionRelationAnAND(Transition transition){
		StateVertex invertex = transition.getSource();
		if (invertex==null) return false;
		if (!(invertex instanceof SimpleState)) return false;
		SimpleState insimplestate = (SimpleState) invertex;		

        TransitionRelation inrelation = insimplestate.getInTransitionRelation();
		return isANDTransitionRelation(inrelation);    	
    }
    
    /**
     * Check if the OUTPUT transition relation of a transition is an OR
     * 
     * @param transition
     * @return
     */
    public static boolean isOutTransitionRelationAnOR(Transition transition){
		StateVertex outvertex = transition.getTarget();
		if (outvertex==null) return false;
		if (!(outvertex instanceof SimpleState)) return false;
		SimpleState outsimplestate = (SimpleState) outvertex;		

        TransitionRelation outrelation = outsimplestate.getOutTransitionRelation();
		return isORTransitionRelation(outrelation);    	
    }
    
    /**
     * Check if the INPUT transition relation of a transition is an OR
     * 
     * @param transition
     * @return
     */
    public static boolean isInTransitionRelationAnOR(Transition transition){
		StateVertex invertex = transition.getSource();
		if (invertex==null) return false;
		if (!(invertex instanceof SimpleState)) return false;
		SimpleState insimplestate = (SimpleState) invertex;		

        TransitionRelation inrelation = insimplestate.getInTransitionRelation();
		return isORTransitionRelation(inrelation);    	
    }
    
    /**
     * Get the out (post) transitions of a transition
     * 
     * @param transition
     * @return
     */
    public static Collection<Transition> getOutTransitionListOf(Transition transition){
    	StateVertex outvertex = transition.getTarget();
		if (outvertex==null) return null;		
				
		Collection<Transition> outtransitionlst = outvertex.getOutgoing();
		if ((outtransitionlst==null) || (outtransitionlst.size()<=0)) return null;
		return outtransitionlst;
    }
    
    /**
     * Get the in (pre) transitions of a transition
     * 
     * @param transition
     * @return
     */
    public static Collection<Transition> getInTransitionListOf(Transition transition){
    	StateVertex invertex = transition.getSource();
		if (invertex==null) return null;		
				
		Collection<Transition> intransitionlst = invertex.getIncoming();
		if ((intransitionlst==null) || (intransitionlst.size()<=0)) return null;
		return intransitionlst;
    }
    
    /**
     * Get all equivalent AND transisions of a transition
     * For example: (A & B & C) --> D, equivalent of A is (A, B, C)
     * 
     * @param transition
     * @return
     */
    public static Collection<Transition> getAllEquivalentANDTransitions(Transition transition){
    	StateVertex outvertex = transition.getTarget();
		if (outvertex==null) return null;
		if (!(outvertex instanceof SimpleState)) return null;
		SimpleState outsimplestate = (SimpleState) outvertex;		

        TransitionRelation inrelation = outsimplestate.getInTransitionRelation();
        
        // if the inrelation is an OR --> no equivalent AND transition
		if (isORTransitionRelation(inrelation)) return null;
		
		Collection<Transition> intransitionlst = outvertex.getIncoming();
		if ((intransitionlst==null) || (intransitionlst.size()<=0)) return null;
		return intransitionlst;
    }  
    
    /**
     * Extract the subprotocol (a transition) from a transition
     * 
     * @param transition:	the transition contains the transition of a subprotocol
     * @return			: 	the subtransition or null if not found
     */
    public static Transition getSubprotocol(Transition transition){
    	if (transition==null) return null;
		return transition.getSubprotocol();
    }
    
    /**
     * Check if 2 transitions both refer to the same subprotocol
     * 
     * @param trans1
     * @param trans2
     * @return
     */
    public static boolean isFromSameSubProtocol(Transition trans1, Transition trans2){
    	if ((trans1==null) || (trans2==null)) return false;
    	Transition sub1 = trans1.getSubprotocol();
    	Transition sub2 = trans2.getSubprotocol();
    	if ((sub1==null) || (sub2==null)) return false;
    	return sub1.getStateMachine()==sub2.getStateMachine();
    }
    
    /**
     * Find a path from transition 1 to transition 2 (trans1 and trans2 must belong to the
     * same protocol)
     * 
     * @param trans1
     * @param trans2
     * @return
     */
    /*
    public static Vector<Transition> findPath(Transition trans1, Transition trans2){
    	if ((trans1==null) || (trans2==null) || (trans1==trans2)) return null;
    	if (trans1.getStateMachine()!=trans2.getStateMachine()) return null;
    	Vector<Transition> path = new Vector<Transition>();
    	
    	return null;
    }
    */
    
    /**
     * Extract the EventTemplate field from a transition (no recursive)
     * This method only look at the eventTemplate field of this transition.
     * (no follow up/recursive on the subprotocol if the eventtemplate field is null)
     * 
     * @param transition:	the transition contains the eventtemplate
     * @return			: 	the EventTemplate or null if not found
     */
    public static EventTemplate getDirectEventTemplate(Transition transition){
    	if (transition==null) return null;
		return transition.getEventTemplate();
    }
    
    /**
     * Extract the EventTemplate from a transition (or its sub protocol if
     * the event template is null)
     * More general than the getDirectEventTemplate since this one will
     * auto-traverse the subprotocol
     * 
     * @param transition:	the transition 
     * @return			: 	the EventTemplate or null if not found
     */
    public static EventTemplate getEventTemplate(Transition transition){
    	if (transition==null) return null;
    	EventTemplate evttmp = transition.getEventTemplate();
    	if (evttmp!=null) return evttmp;
    	Transition subtransition = transition.getSubprotocol();
    	if (subtransition==null) return null;
    	return getEventTemplate(subtransition);
    }

    /**
     * Get the code ID of a transition
     * 
     * @param transition the transition
     * @return
     */
    public static String getCodeID(Transition transition){
    	if (transition==null) return null;
    	EventTemplate evttmp = getEventTemplate(transition);
    	if (evttmp==null) return null;
    	return getCodeID(evttmp);
    }
    
    /**
     * Get ALL transitions (including super/sub) that use/share the event template 
     * @param evttmplst:	OK to be empty, but can NOT be null
     * @return:				the tranistion list (empty list is returned if none is found)
     */
    public static Vector<Transition> getTransitionsThatUse(Vector<EventTemplate> evttmplst){
    	Vector<Transition> translst = new Vector();
    	for (int i=0; i<evttmplst.size(); i++){
    		Collection coll = evttmplst.get(i).getTransition();
    		if (coll.size()<=0){
    			System.out.println("Found an event template unused by any transition " + evttmplst.get(i).getRefid());
    			continue;
    		}
    		Iterator<Transition> iter = coll.iterator();
    		while (iter.hasNext()){
    			Transition transition = iter.next();
    			if (!translst.contains(transition)){
    				translst.add(transition);
    				findSuperTransitionsThatShareEventTemplateWith(transition, translst);
    				findSubTransitionsThatShareEventTemplateWith(transition, translst);
    			}
    		}
    	}
    	return translst;
    }
    
    /**
     * Test if transition1 is a sub transition of transition 2 (traverse the whole hierarchy)
     * 
     * @param trans1
     * @param trans2
     * @return
     */
    public static boolean isSubTransitionOf(Transition trans1, Transition trans2){
    	while (trans2!=null){
    		trans2 = trans2.getSubprotocol();
    		if (trans1==trans2) return true;
    	}
    	return false;
    }
    
    /**
     * Test if transition1 is a super transition of transition 2 (traverse the whole hierarchy)
     * 
     * @param trans1
     * @param trans2
     * @return
     */
    public static boolean isSuperTransitionOf(Transition trans1, Transition trans2){
    	return isSubTransitionOf(trans2, trans1);
    }
    
    /**
     * Find all super transition that share the same event template with a transition recursively
     * and add to the list
     * 
     * @param transition:		the transition
     * @param translst:			the result list
     */
    public static void findSuperTransitionsThatShareEventTemplateWith(Transition transition, Vector<Transition> translst){
    	if (transition==null) return;
    	Collection superlst = transition.getSuperprotocol();
    	if (superlst.size()<=0) return;
    	Iterator<Transition> iter = superlst.iterator();
    	while (iter.hasNext()){
    		Transition supertrans = iter.next();
    		if (supertrans.getEventTemplate()==null){
    			// found a super transition sharing the same event template, now make sure it's not added yet
    			if (!translst.contains(supertrans)){
    				// not added yet, so add in, and recursively
    				translst.add(supertrans);
    				findSuperTransitionsThatShareEventTemplateWith(supertrans, translst);
    			}
    		}
    	}
    }
    
    /**
     * Find all sub transition that share the same event template with a transition recursively
     * and add to the list
     * (Sometime sub transition doesn't define an event template and let the super transition to do it
     * depends on specific case)
     * 
     * @param transition:		the transition
     * @param translst:			the result list
     */
    public static void findSubTransitionsThatShareEventTemplateWith(Transition transition, Vector<Transition> translst){
    	if (transition==null) return;
    	Transition transtmp = transition.getSubprotocol();
    	while (transtmp!=null){
    		if (transtmp.getEventTemplate()!=null) return;	// found a sub transition with a defined template
    		transtmp = transtmp.getSubprotocol();
    	}
    	
    	// so all of the sub transitions in the hierachy never define an event template
    	transtmp = transition.getSubprotocol();
    	while (transtmp!=null){
    		if (!translst.contains(transtmp)) translst.add(transtmp);
    		transtmp = transtmp.getSubprotocol();
    	}
    }

    /**
     * Remove all parent event templates (essentially only keep the children) from a list
     * @param evtlst
     */
    public static Vector<EventTemplate> filterOutParentEventTemplate(Vector<EventTemplate> evtlst){
    	if (evtlst==null) return null;
    	Vector<EventTemplate> filteredList = new Vector<EventTemplate>();
    	
    	for (int i=0; i<evtlst.size(); i++){
    		EventTemplate evttmp = evtlst.get(i);
    		boolean isaparent = false;
    		// now check if the evttmp is a parent?
    		for (int j=0; j<evtlst.size(); j++){
    			if (evttmp==evtlst.get(j).getBaseTemplate()){	// it is a parent?
    				isaparent = true;
    				break;
    			}
    		}
    		if (!isaparent) filteredList.add(evttmp);
    	}
    	return filteredList;    	
    }

    /**
     * Get the code ID of an eventtemplate
     * 
     * @param evttmp the eventtemplate
     * @return
     */
    public static String getCodeID(EventTemplate evttmp){
    	if (evttmp==null) return null;
    	Parameter param = getParameter(evttmp, AnalyzerEvent.UI_ID_CODE_ID.getUIDisplayName());
    	if (param==null) return null;
    	if (param.getDefaultValue()==null) return null;
    	return param.getDefaultValue().getBody();
    }
    
    /**
     * Get a parameter from an eventtemplate by parameter name
     * @param evttemp
     * @param paramName
     * @return
     */
    public static Parameter getParameter(EventTemplate evttemp, String paramName){
    	if ((evttemp==null) || (paramName==null)) return null;
    	Iterator iterator = evttemp.getParameter().iterator();
    	while (iterator.hasNext()) {
    		Parameter param = (Parameter) iterator.next();
    		if (paramName.equals(param.getName())) return param;
    	}
    	return null;
    }
    
    /**
     * Check if a EventTemplate contains a parameter with a value
     * 
     * @param defanaevt:		
     * @param paramName
     * @param paramValue:	if null, then the parameter in the EventTemplate has to be null/empty also
     * @return:				true if contains
     */
    public static boolean contain(EventTemplate evttmp, String paramName, String paramValue){
    	if (evttmp==null) return false;

		Parameter param = getParameter(evttmp, paramName);
		if (param==null) return false;
		
		String paramval = param.getDefaultValue().getBody();
		if (paramValue==null) return ((paramval==null) || (paramval.isEmpty()));
		else return (paramValue.equals(paramval));
    }

    /**
     * Check if a EventTemplate contains ALL parameters in a parameter list
     * @param evttmp
     * @param paramlst
     * @return
     */
    public static boolean contain(EventTemplate evttmp, PlainParameterList paramlst){
    	if (evttmp==null) return false;
    	for (int i=0; i<paramlst.size(); i++){
    		PlainParameter param = paramlst.get(i);
    		if (!contain(evttmp, param.getName(), param.getValue())) return false;
    	}
    	return true;
    }
    
    public static void printStateMachine(StateMachine stateMachine){
		System.out.println("Name = " + stateMachine.getName());
		Collection transitions = stateMachine.getTransitions();
		Iterator iterator = transitions.iterator();
		while (iterator.hasNext()) {
			Transition transition = (Transition) iterator.next();
			printTransition(transition);
		}
    }
    
    public static void printTransition(Transition transition){
		System.out.println("Transition Name = " + transition.getName());
		System.out.print("Source: ");
		printStateVertex(transition.getSource());
		System.out.print("Target: ");
		printStateVertex(transition.getTarget());
		printEventTemplate(transition.getEventTemplate());
    }
    
    public static void printStateVertex(StateVertex stateVertex){
    	if (stateVertex instanceof SimpleState){
    		SimpleState simple = (SimpleState) stateVertex;
    	} else if (stateVertex instanceof Pseudostate) {
    		Pseudostate pseudostate = (Pseudostate) stateVertex;
    	}
		System.out.print(stateVertex.getName() + " - ");
		System.out.print(stateVertex.getIncoming().size() + " incoming - ");
		System.out.println(stateVertex.getOutgoing().size() + " outcoming");
    }
    
    public static void printEventTemplate(EventTemplate evttmp){
    	System.out.println("Event = " + evttmp.getName());
    	Iterator iterator = evttmp.getParameter().iterator();
    	while (iterator.hasNext()) {
    		Parameter param = (Parameter) iterator.next();
    		printParameter(param);
    	}
    }
    
    public static void printParameter(Parameter param){
    	if (param.getDefaultValue()!=null){
	    	System.out.println("Param = " + param.getName());
	    	printDefaultValue(param.getDefaultValue());
	    	System.out.println("Kind = " + param.getKind());
	    	printType(param.getType());
    	}
    }
    
    public static void printType(Classifier typ){
    	System.out.println("Type = " + typ.getName());
    }
    
    public static void printDefaultValue(Expression exp){
    	if (exp!=null) System.out.println("Default = " + exp.getBody());
    }
    
    public static void printCollection(Collection col){
    	Iterator iterator = col.iterator();
    	while (iterator.hasNext()) {
    		System.out.println(iterator.next());
    	}
    }
}
