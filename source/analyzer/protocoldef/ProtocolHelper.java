package analyzer.protocoldef;

import java.util.Collection;
import java.util.Iterator;
import org.omg.uml.behavioralelements.statemachines.DefAnalyzerEvent;
import org.omg.uml.behavioralelements.statemachines.Event;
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

public class ProtocolHelper {    
    /**
     * Extract the trigger DefAnalyzerEvent from a transition
     * 
     * @param transition:	the transition contains the analyzer event
     * @return			: 	the DefAnalyzerEvent or null if not found
     */
    public static DefAnalyzerEvent getTriggerDae(Transition transition){
    	if (transition==null) return null;
		Event trigger = transition.getTrigger();
		if (trigger instanceof DefAnalyzerEvent){
			DefAnalyzerEvent defanaevent = (DefAnalyzerEvent) trigger;
			return defanaevent;
		} 
		return null;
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
     * Extract the represent DefAnalyzerEvent from a transition
     * More general than the getTriggerDae since this one will
     * auto-traverse the subprotocol
     * 
     * @param transition:	the transition 
     * @return			: 	the DefAnalyzerEvent or null if not found
     */
    public static DefAnalyzerEvent getRepresentDae(Transition transition){
    	if (transition==null) return null;
    	DefAnalyzerEvent defevt = getTriggerDae(transition);
    	if (defevt!=null) return defevt;
    	Transition subtransition = getSubprotocol(transition);
    	if (subtransition==null) return null;
    	return getRepresentDae(subtransition);
    }
    
    public static Parameter getParameter(DefAnalyzerEvent defevt, String paramName){
    	if ((defevt==null) || (paramName==null)) return null;
    	Iterator iterator = defevt.getParameter().iterator();
    	while (iterator.hasNext()) {
    		Parameter param = (Parameter) iterator.next();
    		if (paramName.equals(param.getName())) return param;
    	}
    	return null;
    }
    
    /**
     * Check if a transition contains a param with a specified value
     * 
     * @param transition	: the transition to check
     * @param paramName		 
     * @param paramValue
     * @return:	true if the transition contains the param, and its value matches paramValue
     */
    /**
     * Check if a DefAnalyzerEvent contains a parameter with a value
     * 
     * @param defanaevt:		
     * @param paramName
     * @param paramValue:	if null, then the parameter in the DefAnalyzerEvent has to be null/empty also
     * @return:				true if contains
     */
    public static boolean contain(DefAnalyzerEvent defanaevt, String paramName, String paramValue){
    	if (defanaevt==null) return false;

		Parameter param = getParameter(defanaevt, paramName);
		if (param==null) return false;
		
		String paramval = param.getDefaultValue().getBody();
		if (paramValue==null) return ((paramval==null) || (paramval.isEmpty()));
		else return (paramValue.equals(paramval));
    }

    public static boolean contain(DefAnalyzerEvent defanaevt, PlainParameterList paramlst){
    	if (defanaevt==null) return false;
    	for (int i=0; i<paramlst.size(); i++){
    		PlainParameter param = paramlst.get(i);
    		if (!contain(defanaevt, param.getName(), param.getValue())) return false;
    	}
    	return true;
    }

    public static boolean triggerDaeContain(Transition transition, PlainParameterList paramlst){
    	if (transition==null) return false;
    	DefAnalyzerEvent defanaevt = getTriggerDae(transition);
    	return contain(defanaevt, paramlst);
    }
    
    
    /**
     * Check if this transition is fake.  A transition is fake when it is used
     * to represent a combination of other transitions (out-transition)
     * 
     * @param transition
     * @return
     */
    public static boolean isFakeTransition(Transition transition){
    	return false;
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

		// printStateVertex(outsimplestate);
        TransitionRelation outrelation = outsimplestate.getOutTransitionRelation();
		return isORTransitionRelation(outrelation);    	
    }
    
    /**
     * Get the out (post) transitions of a transition
     * Usually use for AND relation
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
		printTrigger(transition.getTrigger());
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
    
    public static void printTrigger(Object trigger){
    	if (trigger instanceof DefAnalyzerEvent){
    		printAnalyzerEvent((DefAnalyzerEvent) trigger);
    	} else {
    		System.out.println("Unrecognized trigger! " + trigger);
    	}
    }
    
    public static void printAnalyzerEvent(DefAnalyzerEvent anaevent){
    	System.out.println("Event = " + anaevent.getName());
    	Iterator iterator = anaevent.getParameter().iterator();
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
