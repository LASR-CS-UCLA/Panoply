package analyzer.protocoldef;

import java.util.*;

import javax.jmi.model.ModelPackage;
import javax.jmi.reflect.RefPackage;

import org.netbeans.api.xmi.XMIReader;
import org.netbeans.api.xmi.XMIReaderFactory;
import org.netbeans.lib.jmi.xmi.InputConfig;

import org.omg.uml.foundation.core.Classifier;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.foundation.datatypes.Expression;
import org.omg.uml.foundation.datatypes.TransitionRelation;
import org.omg.uml.foundation.datatypes.TransitionRelationEnum;
import org.omg.uml.modelmanagement.Model;

import org.omg.uml.behavioralelements.statemachines.*;

import analyzer.event.AnalyzerEvent;

/**
 * @author Nam Nguyen
 * 
 * This class import protocol definition from XMI file
 * XMI file is created from ArgoUML
 *
 */
public class XMIImporter {
    static final String MOF_EXTENT_NAME = "MOF Extent";

    static final String MODEL_EXTENT_NAME = "model extent";

    /**
     * UML 1.4 metamodel definition in XMI format.
     */
    static final String METAMODEL_URL = "file:/root/workspace/Panoply/resources/mof/01-02-15_Diff.xml";
    
    XMIReader XMIreader = null;
    protected RefPackage umlPackage = null;
    
    // Top level MOF extent.
    protected ModelPackage mofExtent = null;
    
    Collection xmiModelCollection = null;
    
    public class UEL implements org.netbeans.lib.jmi.xmi.UnknownElementsListener {
        /*
         * @see org.netbeans.lib.jmi.xmi.UnknownElementsListener#elementFound(java.lang.String)
         */
        public void elementFound(String name) {
        }
    }

    public XMIImporter() {
		// Connect to the repository          
	    org.netbeans.api.mdr.MDRepository repository =
	    	org.netbeans.api.mdr.MDRManager.getDefault().getDefaultRepository();	    
	    
	    // MOF Package containing UML metamodel (M2).
	    javax.jmi.model.MofPackage mofPackage = null;	
	    
	    // Top level MOF extent.
	    mofExtent = (ModelPackage) repository.getExtent(MOF_EXTENT_NAME);
	    	
	    // Create an extent and read in our metamodel (M2 model)
	    if (mofExtent == null) {
	
	        try {
	            mofExtent = 
	                (ModelPackage) repository.createExtent(MOF_EXTENT_NAME);
	        } catch (org.netbeans.api.mdr.CreationFailedException e) {
	        	e.printStackTrace();
	            // throw new UmlException(e);
	        }
	        System.out.println("MDR Init - created MOF extent");
	        XMIreader = XMIReaderFactory.getDefault().createXMIReader();
	        System.out.println("MDR Init - created XMI reader");
	        java.net.URL resource = null;
	        System.out.println("reader = " + XMIreader + " resource = " + resource + " mofExtent = " + mofExtent);
	        try {
	        	resource = new java.net.URL(METAMODEL_URL);
	        } catch (java.net.MalformedURLException e){
	        	e.printStackTrace();
	        }
	        try {
	        	XMIreader.read(resource.toString(), mofExtent);
	        } catch (java.io.IOException e) {
	        	e.printStackTrace();
	            // throw new UmlException(e);
	        } catch (javax.jmi.xmi.MalformedXMIException e) {
	        	e.printStackTrace();
	            // throw new UmlException(e);
	        }
	        System.out.println("MDR Init - read UML metamodel");
	    }
	
	    for (Iterator iter =
	            mofExtent.getMofPackage().refAllOfClass().iterator();
	        iter.hasNext();) {
	        javax.jmi.model.MofPackage pkg = (javax.jmi.model.MofPackage) iter.next();
	        if ("UML".equals(pkg.getName())) {
	            mofPackage = pkg;
	            break;
	        }
	    }
	    
	    umlPackage = repository.getExtent(MODEL_EXTENT_NAME);
	    System.out.println("MDR Init - tried to get UML extent");
	    if (umlPackage == null) {
	        try {
	            umlPackage =
	                repository.createExtent(
	                        MODEL_EXTENT_NAME, mofPackage);
	        } catch (org.netbeans.api.mdr.CreationFailedException e) {
	        	e.printStackTrace();
	            // throw new UmlException(e);
	        }
	        System.out.println("MDR Init - created UML extent");
	    }
	
	    if (umlPackage == null) {
	    	System.out.println("Could not find MofPackage UML");
	        System.exit(1);
	        return;
	    } 
	    
	    // XMIReaderImpl.java
	    InputConfig config = new InputConfig();
	    // config.setUnknownElementsListener(this);
	    config.setUnknownElementsIgnored(true);
	    XMIreader = XMIReaderFactory.getDefault().createXMIReader(config);
    }
    
    public Collection getXMIModelCollection(){
    	return xmiModelCollection;
    }
    
    /**
     * Read the XMI model file and store the model list in xmiModelCollection
     * and return it
     * 
     * @param fileURI ("file:/root/tmp.xmi")
     * @return all models in the XMI file
     */
    public Collection read(String fileURI){
    	xmiModelCollection = Collections.EMPTY_LIST;	    
	    
	    try {
	    	xmiModelCollection =
	            XMIreader.read(fileURI, umlPackage);
	    } catch (javax.jmi.xmi.MalformedXMIException e) {
	    	e.printStackTrace();
	        // throw new org.argouml.model.XmiException(e);
	    } catch (java.io.IOException e) {
	    	e.printStackTrace();
	        // throw new org.argouml.model.XmiException(e);
	    }	    
	
	    /*
		System.out.println("XMIImporter: Done reading " + fileURI);
		System.out.println(newElements.size() + " " + newElements.toString());
		
		
		Iterator iterator =  newElements.iterator();
		while (iterator.hasNext()) {
			Model model = (Model) iterator.next();
			System.out.println(model.getName() + " - " + model.getOwnedElement());
			System.out.println("ClientDep");
			printCollection(model.getClientDependency());
			System.out.println("getComment");
			printCollection(model.getComment());
			System.out.println("getConstraint");
			printCollection(model.getConstraint());
			System.out.println("getElementImport");
			printCollection(model.getElementImport());
			System.out.println("getGeneralization");
			printCollection(model.getGeneralization());
			System.out.println("getOwnedElement");
			printCollection(model.getOwnedElement());
			System.out.println("getSourceFlow");
			printCollection(model.getSourceFlow());
			System.out.println("getStereotype");
			printCollection(model.getStereotype());
			System.out.println("getTaggedValue");
			printCollection(model.getTaggedValue());
			System.out.println("getTargetFlow");
			printCollection(model.getTargetFlow());
			System.out.println("getTemplateParameter");
			printCollection(model.getTemplateParameter());
	
			
			// Collection diagrams = org.argouml.model.Model.getModelManagementHelper()
	        // .getAllModelElementsOfKind(model,OMGMetaType.StateMachine);
			Collection diagrams = OMGMetaType.getAllModelElementsOfKind(
					getModelPackage(), getUmlPackage(), model,OMGMetaType.StateMachine);
			System.out.println(diagrams);
			
			Collection ownedElements = org.argouml.model.Model.getFacade().getOwnedElements(model);
			System.out.println("Owned elements " + ownedElements);
			Iterator elements = ownedElements.iterator();
		    while (elements.hasNext()) {
				Object element = elements.next();
				System.out.println(element);
				System.out.println(org.argouml.model.Model.getFacade().getName(element));
		    }
		    
		}
		
		
		Collection stateMachineDiagrams = getAllStateMachineDiagrams(newElements);

		iterator =  stateMachineDiagrams.iterator();
		while (iterator.hasNext()) {
			StateMachine stateMachine = (StateMachine) iterator.next();
			printStateMachine(stateMachine);
		}
		*/
	    
		return xmiModelCollection;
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
    
    /**
     * Get a list of state machines in a model list
     * 
     * @param modellist
     * @return Collection of StateMachine contained in the models
     */
    public Collection<StateMachine> getAllStateMachineDiagrams(Collection modellist){
		if (modellist==null) return null;    	
		Collection statediagrams = new ArrayList();
		Iterator iterator =  modellist.iterator();
		while (iterator.hasNext()) {
			Model model = (Model) iterator.next();
			statediagrams.addAll(OMGMetaType.getAllModelElementsOfKind(
					getModelPackage(), getUmlPackage(), model,OMGMetaType.StateMachine));			
		}
		return statediagrams;
    }
    
    /**
     * Get all the transitions contained in a collection of state machines
     * 
     * @param stateMachineList: collection of state machines
     * @return				: all transitions
     */
    public static Collection<Transition> getAllTransitions(Collection<StateMachine> stateMachineList){
    	if (stateMachineList==null) return null;
    	Vector<Transition> transList = new Vector<Transition>();
		Iterator iterator =  stateMachineList.iterator();
		while (iterator.hasNext()) {
			StateMachine stateMachine = (StateMachine) iterator.next();
			transList.addAll(stateMachine.getTransitions());
		}
		if (transList.size()==0) return null;
		return transList;
    }
    
    public static Transition findTransitionByParamFromStateMachineList(
    		Collection<StateMachine> stateMachineList,
    		String paramName, String paramValue){
    	if (stateMachineList==null) return null;
		Iterator iterator =  stateMachineList.iterator();
		while (iterator.hasNext()) {
			StateMachine stateMachine = (StateMachine) iterator.next();
			Collection transitionlist = stateMachine.getTransitions();
			Transition result = findTransitionByParamFromTransitionList(
					transitionlist, paramName, paramValue);
			if (result!=null) return result;
		}
		return null;
    }
    
    public static Transition findTransitionByParamFromTransitionList(
    		Collection<Transition> transitionList,
    		String paramName, String paramValue){
		Iterator iterator = transitionList.iterator();
		while (iterator.hasNext()) {
			Transition transition = (Transition) iterator.next();
			if (transitionMatchParam(transition, paramName, paramValue)) return transition;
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
    public static boolean transitionMatchParam(Transition transition,
    		String paramName, String paramValue){
    	DefAnalyzerEvent defanaevt = XMIImporter.getDefAnalyzerEvent(transition);
    	if (defanaevt==null) return false;

		Parameter param = getParameter(defanaevt, paramName);
		if (param==null) return false;
		
		String paramval = param.getDefaultValue().getBody();
		return (paramValue.equals(paramval));
    }
    
    public static boolean isSourceTransition(Transition transition){
    	StateVertex sourceVertex = transition.getSource();
    	Collection incomingTransitions = sourceVertex.getIncoming();
    	if ((incomingTransitions==null) || (incomingTransitions.size()==0)) return true;
    	else return false;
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

		printStateVertex(outsimplestate);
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
     * Get possible post-transitions of a transition and store in vector
     * where each element is a sub-vector represent a possibility outcome.
     * Each subvector contains all the post-transition (AND relationship)
     *  
     * @param transition
     * @return				: a vector of subvector (OR of all AND)
     */
    public static Collection<Collection> getHierachyOutTransitionListOf(Transition transition){
		StateVertex outvertex = transition.getTarget();
		if (outvertex==null) return null;	
				
		Collection<Transition> outtransitionlst = outvertex.getOutgoing();
		if ((outtransitionlst==null) || (outtransitionlst.size()<=0)) return null;
		
		// check if the out relation is an OR
		// printTransition(transition);
		if (isOutTransitionRelationAnOR(transition)){
			// out relation is an OR, create a vector of possibilities
			Vector<Collection> result = new Vector<Collection>();
			Iterator iter = outtransitionlst.iterator();
			while (iter.hasNext()){
				Transition outtransition = (Transition) iter.next();
				if (!isFakeTransition(outtransition)){
					// a real transition
					Vector<Transition> subvector = new Vector<Transition>();
					subvector.add(outtransition);
					result.add(subvector);
				} else{
					// it a fake transition --> it must be a combination of transition 
					// make sure the next out relation has to be AND
					if (!isOutTransitionRelationAnAND(outtransition)){
						System.out.println("Incorrect protocol defition 1: An AND has to follow an OR relation");
						System.exit(0);
					}
					result.add(getOutTransitionListOf(outtransition));
				}
			}			
			return result;
		}
		
		// the out relation is not an OR, so it has to be an AND
		if (!isOutTransitionRelationNull(transition) && !isOutTransitionRelationAnAND(transition)){
			System.out.println("Incorrect protocol defition 2: A transition has to be either AND or OR");
			System.exit(0);			
		}
		Vector<Collection> result = new Vector<Collection>();
		result.add(getOutTransitionListOf(transition));
		return result;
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
     * Find all source events (events that do not have any precondition) from
     * a list of transitions
     * 
     * @param transitionList:	collection of transitions 
     * @return				  :	list of the source transitions
     */
    public static Collection<Transition> findSourceEvents(Collection<Transition> transitionList){
    	if (transitionList == null) return null;
    	Vector<Transition> eventList = new Vector<Transition>();    	
    	
		Iterator iterator =  transitionList.iterator();
		while (iterator.hasNext()) {
			Transition transition = (Transition) iterator.next();
			if (isSourceTransition(transition)) {
				DefAnalyzerEvent defanaevent = getDefAnalyzerEvent(transition);
				if (defanaevent!=null){
					eventList.add(transition);
					System.out.println("Adding source transition " + transition.getName() 
							+ " - " + defanaevent.getName());
				}
			}
		}		
    	return eventList;
    }
    
    /**
     * Extract the DefAnalyzerEvent from a transition
     * 
     * @param transition:	the transition contains the analyzer event
     * @return			: 	the DefAnalyzerEvent or null if not found
     */
    public static DefAnalyzerEvent getDefAnalyzerEvent(Transition transition){
		Event trigger = transition.getTrigger();
		if (trigger instanceof DefAnalyzerEvent){
			DefAnalyzerEvent defanaevent = (DefAnalyzerEvent) trigger;
			return defanaevent;
		} 
		return null;
    }
    
    public static Parameter getParameter(DefAnalyzerEvent anaevent, String paramName){
    	if (paramName==null) return null;
    	Iterator iterator = anaevent.getParameter().iterator();
    	while (iterator.hasNext()) {
    		Parameter param = (Parameter) iterator.next();
    		if (paramName.equals(param.getName())) return param;
    	}
    	return null;
    }

    /**
     * @return Top level MOF extent.
     */
    public ModelPackage getModelPackage() {
        return mofExtent;
    }
    
    /**
     * @return Returns the root UML Factory package for user model.
     */
    public RefPackage getUmlPackage() {
        return umlPackage;
    }
	
	
	/**
	 * @return the values (as String) of all components of the events 
	 */
    /*
	public static String[] getComponentValues(DefAnalyzerEvent defanaevt, int[] componentidxs){	
		String[] result = new String[componentidxs.length];
		for (int i=0; i<componentidxs.length; i++){
			result[i] = getComponentValue(defanaevt, componentidxs[i]);
		}
		
		return result;
	}
	*/
	
	/**
	 * @param componentidx
	 * @return the value of the component corresponding to the index
	 */
    /*
	public static String getComponentValue(DefAnalyzerEvent defanaevt, int componentidx){
		Parameter param = XMIImporter.getParameter(
				defanaevt, 
				AnalyzerEvent.getComponentName(componentidx));
		if (param==null) return null;
		Expression exp = param.getDefaultValue();
		if (exp==null) return "";
		else return exp.getBody();
	}
	*/
}
