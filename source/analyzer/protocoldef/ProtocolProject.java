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
import org.omg.uml.modelmanagement.Model;

import analyzer.event.AnalyzerEvent;

public class ProtocolProject {
	XMIImporter xmiImporter = null;
	Collection<Model> xmiModelCollection = Collections.EMPTY_LIST;	
	Vector<StateMachine> stateMachineDiagramCollection = new Vector<StateMachine>();
	
	Vector<Transition> transitionVector = new Vector<Transition>();
	HashMap<String, Transition> transitionMap = new HashMap();
	HashMap<String, Vector<Transition>> transitionsByCodeID = new HashMap();
	
	HashMap<String, Vector<EventTemplate>> eventTemplateByCodeID = new HashMap();
	Vector<EventTemplate> eventTemplateVector = new Vector<EventTemplate>();
	
	public ProtocolProject(XMIImporter xmiimporter, Collection<Model> xmimodelcollection){
		xmiImporter = xmiimporter;
		xmiModelCollection = xmimodelcollection;
		extractStateMachineDiagramsAndEventTemplates();
		buildTransitionMapAndVector(stateMachineDiagramCollection);
		Vector<EventTemplate> lst = findEventTemplateUsedByMultipleTransitions();
		System.out.println(lst.size() + " defanaevt triggered by multiple transition");
		for (int i=0; i<lst.size(); i++){
			System.out.println(ProtocolHelper.getCodeID(lst.get(i)));
		}
	}
	
	public Collection<StateMachine> getStateMachineDiagrams(){
		return stateMachineDiagramCollection;
	}
	
	public Vector<Transition> getTransitionList(){
		return transitionVector;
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
			String codeID = ProtocolHelper.getCodeID(transition);
			if (codeID==null) System.out.println("No codeID for transition ID " + transition.getRefid());
			else{
				Vector<Transition> translst = transitionsByCodeID.get(codeID);
				if (translst==null){
					translst = new Vector();
					transitionsByCodeID.put(codeID, translst);
				}
				translst.add(transition);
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
				if (elem instanceof EventTemplate){
					EventTemplate evttmp = (EventTemplate) elem;
					eventTemplateVector.add(evttmp);
					String codeID = ProtocolHelper.getCodeID(evttmp);
					if (codeID==null) System.out.println("WARNING: Detect event template with null code ID " + evttmp.getRefid());
					else{
						Vector<EventTemplate> evttmplst = eventTemplateByCodeID.get(codeID);
						if (evttmplst==null){
							evttmplst = new Vector<EventTemplate>();
							eventTemplateByCodeID.put(codeID, evttmplst);
						}
						evttmplst.add(evttmp);
					}
				} else if (elem instanceof StateMachine) stateMachineDiagramCollection.add((StateMachine) elem);
			}			
		}
		
		System.out.println("Model Package " + xmiImporter.getModelPackage()
				+ " UML Package " + xmiImporter.getUmlPackage());
		System.out.println("StateMachine added " + stateMachineDiagramCollection.size());
		System.out.println("EventTemplate added " + eventTemplateVector.size());
    }

    // ************************************************************************************
    // **************************** BEGIN SEARCH ******************************************
    // *****
	
	public Transition findTransitionByTransitionID(String transitionID){
		return transitionMap.get(transitionID);
	}
	
	/**
	 * Find ALL transitions contains ALL parameter in a list
	 * @param paramlst
	 * @return
	 */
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
			EventTemplate evttmp = ProtocolHelper.getEventTemplate(transition);
			if (eventTemplateIDParam!=null){
				if (evttmp==null) return results;
				if (!eventTemplateIDParam.value.equals(evttmp.getRefid())) return results;
			}
			
			if (ProtocolHelper.contain(evttmp, newlst)) results.add(transition);
			return results;
		}
		
		for (int i=0; i<transitionVector.size(); i++){
			Transition transition = transitionVector.get(i);
			EventTemplate evttmp = ProtocolHelper.getEventTemplate(transition);
			if (eventTemplateIDParam!=null){
				if (evttmp==null) continue;
				if (!eventTemplateIDParam.value.equals(evttmp.getRefid())) continue;
			}
			if (ProtocolHelper.contain(evttmp, newlst)) results.add(transition);
		}
		return results;
	}

	
	public Vector<Transition> findTransitionByCodeID(String codeID){
		return transitionsByCodeID.get(codeID);
	}
	
	public Vector<EventTemplate> findEventTemplateByCodeID(String codeID){
		return eventTemplateByCodeID.get(codeID);
	}
	
	public Vector<EventTemplate> findEventTemplateUsedByMultipleTransitions(){
		Vector<EventTemplate> result = new Vector<EventTemplate>();
		for (int i=0; i<eventTemplateVector.size(); i++){
			Collection translst = xmiImporter.getUmlPackage().getStateMachines().getATransitionEventTemplate().getTransition(eventTemplateVector.get(i));
			if ((translst!=null) && (translst.size()>1)) result.add(eventTemplateVector.get(i));
		}
		return result;
	}

	
    // *****
    // **************************** END SEARCH ********************************************
    // ************************************************************************************
}
