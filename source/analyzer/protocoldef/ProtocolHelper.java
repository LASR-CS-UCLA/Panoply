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
     * Get all transitions that use the event template 
     * @param evttmplst
     * @return
     */
    public static Vector<Transition> getTransitionsThatUse(Vector<EventTemplate> evttmplst){
    	Vector<Transition> translst = new Vector();
    	for (int i=0; i<evttmplst.size(); i++){
    		Collection coll = evttmplst.get(i).getTransition();
    		if (coll!=null) translst.addAll(coll);
    	}
    	
    	boolean found;
    	do{
    		found = false;
    		for (int i=0; i<translst.size(); i++){
    			// Collection supertranslst = translst.get(i).getS
    		}
    	} while (found);
    	return translst;
    }

    /*
    public static boolean triggerDaeContain(Transition transition, PlainParameterList paramlst){
    	if (transition==null) return false;
    	EventTemplate evttmp = getDirectEventTemplate(transition);
    	return contain(evttmp, paramlst);
    }
    */

    public static void filterParentEventTemplate(Vector<EventTemplate> evtlst){
    	if (evtlst==null) return;
    	for (int i=0; i<evtlst.size()-1; i++){
    		EventTemplate evttmp = evtlst.get(i);
    		for (int j=i+1; j<evtlst.size(); j++){
    			if (evttmp==evtlst.get(j).getBaseTemplate()){
    				// evttmp is a parent
    				evtlst.remove(evttmp);
    				i--;
    				break;    				
    			}
    		}
    	}    	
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
