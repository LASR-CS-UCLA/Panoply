package panoply.apps.analyzer.protocoldef;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Vector;

import org.omg.uml.behavioralelements.statemachines.DefAnalyzerEvent;
import org.omg.uml.behavioralelements.statemachines.StateMachine;
import org.omg.uml.behavioralelements.statemachines.Transition;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.modelmanagement.Model;

import analyzer.event.AnalyzerEvent;
import analyzer.protocoldef.OMGMetaType;
import analyzer.protocoldef.XMIImporter;

public class ProtocolProject {
	XMIImporter xmiImporter = null;
	Collection<Model> xmiModelCollection = Collections.EMPTY_LIST;	
	Vector<StateMachine> stateMachineDiagramCollection = new Vector<StateMachine>();
	HashMap<String, Transition> transitionMap = new HashMap<String, Transition>();
	Vector<Transition> transitionVector = new Vector<Transition>();

    public static String getProtocolID(DefAnalyzerEvent defevt){
    	Parameter param = XMIImporter.getParameter(defevt, AnalyzerEvent.UI_ID_PROTOCOL_ID.getUIDisplayName());
    	if (param==null) return null;
    	if (param.getDefaultValue()==null) return null;
    	return param.getDefaultValue().getBody();
    }
	
	public ProtocolProject(XMIImporter xmiimporter, Collection<Model> xmimodelcollection){
		xmiImporter = xmiimporter;
		xmiModelCollection = xmimodelcollection;
		extractStateMachineDiagrams();
		buildTransitionMapAndVector(stateMachineDiagramCollection);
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
	
	/*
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
    */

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
			DefAnalyzerEvent defevt = XMIImporter.getDefAnalyzerEvent(transition);
			String protocolid = getProtocolID(defevt);
			if (protocolid==null) System.out.println("ERROR: DefAnalyzerEvent doesn't have protocol ID");
			else {
				transitionMap.put(protocolid, transition);
				transitionVector.add(transition);
			}
		}
    }
    
    /**
     * Get a list of state machines in a model list
     * 
     * @param modellist
     * @return Collection of StateMachine contained in the models
     */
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
}
