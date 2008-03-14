package analyzer.protocoldef;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Vector;

import org.omg.uml.behavioralelements.statemachines.DefAnalyzerEvent;
import org.omg.uml.behavioralelements.statemachines.StateMachine;
import org.omg.uml.behavioralelements.statemachines.Transition;
import org.omg.uml.foundation.core.ModelElement;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.modelmanagement.Model;

import analyzer.event.AnalyzerEvent;

public class ProtocolProject {
	XMIImporter xmiImporter = null;
	Collection<Model> xmiModelCollection = Collections.EMPTY_LIST;	
	Vector<StateMachine> stateMachineDiagramCollection = new Vector<StateMachine>();
	Vector<Transition> transitionVector = new Vector<Transition>();
	HashMap<String, Transition> transitionMap = new HashMap<String, Transition>();
	Vector<DefAnalyzerEvent> defAnalyzerEventVector = new Vector<DefAnalyzerEvent>();

    public static String getProtocolID(DefAnalyzerEvent defevt){
    	if (defevt==null) return null;
    	Parameter param = ProtocolHelper.getParameter(defevt, AnalyzerEvent.UI_ID_PROTOCOL_ID.getUIDisplayName());
    	if (param==null) return null;
    	if (param.getDefaultValue()==null) return null;
    	return param.getDefaultValue().getBody();
    }
	
	public ProtocolProject(XMIImporter xmiimporter, Collection<Model> xmimodelcollection){
		xmiImporter = xmiimporter;
		xmiModelCollection = xmimodelcollection;
		extractStateMachineDiagramsAndDefAnalyzerEvents();
		buildTransitionMapAndVector(stateMachineDiagramCollection);
		Vector<DefAnalyzerEvent> lst = findDAETriggeredByMultipleTransition();
		System.out.println(lst.size() + " defanaevt triggered by multiple transition");
		for (int i=0; i<lst.size(); i++){
			System.out.println(getProtocolID(lst.get(i)));
		}
	}
	
	public Collection<StateMachine> getStateMachineDiagrams(){
		return stateMachineDiagramCollection;
	}
	
	public Vector<Transition> getTransitionList(){
		return transitionVector;
	}
    
	public Transition findTransitionByProtocolID(String protocolID){
		return transitionMap.get(protocolID);
	}
	
	public Vector<Transition> findTransition(PlainParameterList paramlst){
		PlainParameterList newlst = new PlainParameterList();
		for (int i=0; i<paramlst.size(); i++){
			PlainParameter param = paramlst.get(i);
			if ((param.value!=null) && (!param.value.isEmpty())) newlst.add(param);
		}
		Vector<Transition> results = new Vector<Transition>();
		for (int i=0; i<transitionVector.size(); i++){
			Transition transition = transitionVector.get(i);
			DefAnalyzerEvent defevt = ProtocolHelper.getTriggerDae(transition);
			if (defevt==null) defevt = ProtocolHelper.getRefDae(transition);
			if (ProtocolHelper.contain(defevt, newlst)) results.add(transition);
		}
		return results;
	}
	
	public Vector<DefAnalyzerEvent> findDAETriggeredByMultipleTransition(){
		Vector<DefAnalyzerEvent> result = new Vector<DefAnalyzerEvent>();
		for (int i=0; i<defAnalyzerEventVector.size(); i++){
			Collection translst = xmiImporter.getUmlPackage().getStateMachines().getATransitionTrigger().getTransition(defAnalyzerEventVector.get(i));
			if ((translst!=null) && (translst.size()>1)) result.add(defAnalyzerEventVector.get(i));
		}
		return result;
	}

    public void buildTransitionMapAndVector(Vector<StateMachine> statemachinevector){
    	transitionMap.clear();
    	transitionVector.clear();
    	if (statemachinevector==null) return;
    	
		Iterator<StateMachine> iterator =  statemachinevector.iterator();
		while (iterator.hasNext()) {
			StateMachine stateMachine = iterator.next();
			buildTransitionMapAndVector(stateMachine.getTransitions());
		} 	
    }
    
    public void buildTransitionMapAndVector(Collection<Transition> transitioncollection){
		Iterator<Transition> iterator = transitioncollection.iterator();
		while (iterator.hasNext()) {
			Transition transition = iterator.next();
			transitionVector.add(transition);
			
			DefAnalyzerEvent defevt = ProtocolHelper.getTriggerDae(transition);
			String protocolid = getProtocolID(defevt);
			if (protocolid==null) System.out.println("ERROR: DefAnalyzerEvent doesn't have protocol ID");
			else {
				transitionMap.put(protocolid, transition);
			}
		}
    }
    
    /**
     * Get a list of state machines in a model list
     * 
     * @param modellist
     * @return Collection of StateMachine contained in the models
     */
    /*
    public void extractStateMachineDiagrams(){
    	stateMachineDiagramCollection.clear();
		if (xmiModelCollection==null) return; 
		Iterator<Model> iterator =  xmiModelCollection.iterator();
		while (iterator.hasNext()) {
			Model model = iterator.next();
			stateMachineDiagramCollection.addAll(OMGMetaType.getAllModelElementsOfKind(
					xmiImporter.getModelPackage(), xmiImporter.getUmlPackage(), model,OMGMetaType.StateMachine));			
		}
    }
    */
    
    /**
     * Get a list of state machines in a model list
     * 
     * @param modellist
     * @return Collection of StateMachine contained in the models
     */
    public void extractStateMachineDiagramsAndDefAnalyzerEvents(){
    	stateMachineDiagramCollection.clear();
    	defAnalyzerEventVector.clear();
		if (xmiModelCollection==null) return; 
		Iterator<Model> iterator =  xmiModelCollection.iterator();
		while (iterator.hasNext()) {
			Model model = iterator.next();
			Collection ownedElems = model.getOwnedElement();
			Iterator<ModelElement> subiter = ownedElems.iterator();
			while (subiter.hasNext()){
				ModelElement elem = subiter.next();
				if (elem instanceof DefAnalyzerEvent) defAnalyzerEventVector.add((DefAnalyzerEvent) elem);
				else if (elem instanceof StateMachine) stateMachineDiagramCollection.add((StateMachine) elem);
			}			
		}
		
		System.out.println("Model Package " + xmiImporter.getModelPackage()
				+ " UML Package " + xmiImporter.getUmlPackage());
		System.out.println("StateMachine added " + stateMachineDiagramCollection.size());
		System.out.println("DefAnalyzerEvent added " + defAnalyzerEventVector.size());
    }
}
