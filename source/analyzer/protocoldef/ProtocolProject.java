package analyzer.protocoldef;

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

public class ProtocolProject {
	XMIImporter xmiImporter = null;
	Collection<Model> xmiModelCollection = Collections.EMPTY_LIST;	
	Vector<StateMachine> stateMachineDiagramCollection = new Vector<StateMachine>();
	HashMap<String, Transition> transitionMap = new HashMap<String, Transition>();
	Vector<Transition> transitionVector = new Vector<Transition>();

    public static String getProtocolID(DefAnalyzerEvent defevt){
    	Parameter param = ProtocolHelper.getParameter(defevt, AnalyzerEvent.UI_ID_PROTOCOL_ID.getUIDisplayName());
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
	
	public Vector<Transition> findTransition(PlainParameterList paramlst){
		PlainParameterList newlst = new PlainParameterList();
		for (int i=0; i<paramlst.size(); i++){
			PlainParameter param = paramlst.get(i);
			if ((param.value!=null) && (!param.value.isEmpty())) newlst.add(param);
		}
		Vector<Transition> results = new Vector<Transition>();
		for (int i=0; i<transitionVector.size(); i++){
			Transition transition = transitionVector.get(i);
			if (ProtocolHelper.contain(transition, newlst)) results.add(transition);
		}
		return results;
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
			DefAnalyzerEvent defevt = ProtocolHelper.getDefAnalyzerEvent(transition);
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
