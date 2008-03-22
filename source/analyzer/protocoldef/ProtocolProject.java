package analyzer.protocoldef;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Vector;

import org.omg.uml.behavioralelements.statemachines.EventTemplate;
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
	Vector<EventTemplate> eventTemplateVector = new Vector<EventTemplate>();

    public static String getCodeID(EventTemplate evttmp){
    	if (evttmp==null) return null;
    	Parameter param = ProtocolHelper.getParameter(evttmp, AnalyzerEvent.UI_ID_CODE_ID.getUIDisplayName());
    	if (param==null) return null;
    	if (param.getDefaultValue()==null) return null;
    	return param.getDefaultValue().getBody();
    }
	
	public ProtocolProject(XMIImporter xmiimporter, Collection<Model> xmimodelcollection){
		xmiImporter = xmiimporter;
		xmiModelCollection = xmimodelcollection;
		extractStateMachineDiagramsAndEventTemplates();
		buildTransitionMapAndVector(stateMachineDiagramCollection);
		Vector<EventTemplate> lst = findDAETriggeredByMultipleTransition();
		System.out.println(lst.size() + " defanaevt triggered by multiple transition");
		for (int i=0; i<lst.size(); i++){
			System.out.println(getCodeID(lst.get(i)));
		}
	}
	
	public Collection<StateMachine> getStateMachineDiagrams(){
		return stateMachineDiagramCollection;
	}
	
	public Vector<Transition> getTransitionList(){
		return transitionVector;
	}
    
	/*
	public Transition findTransitionByProtocolID(String protocolID){
		return transitionMap.get(protocolID);
	}
	*/
	public Transition findTransitionByTransitionID(String transitionID){
		return transitionMap.get(transitionID);
	}
	
	public Vector<Transition> findTransition(PlainParameterList paramlst){
		PlainParameterList newlst = new PlainParameterList();
		PlainParameter transitionIDParam = null;
		PlainParameter eventTemplateIDParam = null;
		for (int i=0; i<paramlst.size(); i++){
			PlainParameter param = paramlst.get(i);
			if (AnalyzerEvent.UI_ID_TRANS_ID.getUIDisplayName().equals(param.name)){
				if ((param.value!=null) && (!param.value.isEmpty())) transitionIDParam = param;
			} else if (EventTemplateHelper.UI_ID_EVENT_TEMPLATE_ID.getUIDisplayName().equals(param.name)){
				if ((param.value!=null) && (!param.value.isEmpty())) eventTemplateIDParam = param;
			} else if ((param.value!=null) && (!param.value.isEmpty())) newlst.add(param);
		}
		

		Vector<Transition> results = new Vector<Transition>();		
		if (transitionIDParam!=null){
			Transition transition = findTransitionByTransitionID(transitionIDParam.value);
			if (transition==null) return results;
			EventTemplate evttmp = ProtocolHelper.getRepresentDae(transition);
			if (eventTemplateIDParam!=null){
				if (evttmp==null) return results;
				if (!eventTemplateIDParam.value.equals(evttmp.getRefid())) return results;
			}
			
			if (ProtocolHelper.contain(evttmp, newlst)) results.add(transition);
			return results;
		}
		
		for (int i=0; i<transitionVector.size(); i++){
			Transition transition = transitionVector.get(i);
			EventTemplate evttmp = ProtocolHelper.getRepresentDae(transition);
			if (eventTemplateIDParam!=null){
				if (evttmp==null) continue;
				if (!eventTemplateIDParam.value.equals(evttmp.getRefid())) continue;
			}
			if (ProtocolHelper.contain(evttmp, newlst)) results.add(transition);
		}
		return results;
	}
	
	public Vector<EventTemplate> findDAETriggeredByMultipleTransition(){
		Vector<EventTemplate> result = new Vector<EventTemplate>();
		for (int i=0; i<eventTemplateVector.size(); i++){
			Collection translst = xmiImporter.getUmlPackage().getStateMachines().getATransitionEventTemplate().getTransition(eventTemplateVector.get(i));
			if ((translst!=null) && (translst.size()>1)) result.add(eventTemplateVector.get(i));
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
			transitionMap.put(transition.getRefid(), transition);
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
    public void extractStateMachineDiagramsAndEventTemplates(){
    	stateMachineDiagramCollection.clear();
    	eventTemplateVector.clear();
		if (xmiModelCollection==null) return; 
		Iterator<Model> iterator =  xmiModelCollection.iterator();
		while (iterator.hasNext()) {
			Model model = iterator.next();
			Collection ownedElems = model.getOwnedElement();
			Iterator<ModelElement> subiter = ownedElems.iterator();
			while (subiter.hasNext()){
				ModelElement elem = subiter.next();
				if (elem instanceof EventTemplate) eventTemplateVector.add((EventTemplate) elem);
				else if (elem instanceof StateMachine) stateMachineDiagramCollection.add((StateMachine) elem);
			}			
		}
		
		System.out.println("Model Package " + xmiImporter.getModelPackage()
				+ " UML Package " + xmiImporter.getUmlPackage());
		System.out.println("StateMachine added " + stateMachineDiagramCollection.size());
		System.out.println("EventTemplate added " + eventTemplateVector.size());
    }
}
