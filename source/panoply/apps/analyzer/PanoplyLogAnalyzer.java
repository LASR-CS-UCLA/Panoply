package panoply.apps.analyzer;

import java.util.Iterator;
import java.util.List;
import java.util.Vector;
import org.omg.uml.behavioralelements.statemachines.EventTemplate;
import org.omg.uml.behavioralelements.statemachines.Transition;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.foundation.datatypes.Expression;
import analyzer.UIComponent;
import analyzer.event.AnalyzerEvent;
import analyzer.protocoldef.ProtocolHelper;
import analyzer.protocoldef.ProtocolProject;

public class PanoplyLogAnalyzer {
	
	public PanoplyLogAnalyzer(){
	}
	
	/**
	 * @param desList: descriptor of all the fragments to be processed
	 * Get descriptor of all log files/fragments and processed sumary of all the 
	 * log/fragment files: read and sort by object/event views.
	 * @throws ParseFragmentException 
	 */
	/*
	public void setLogDescriptorList(Vector<LogDescriptor> ldv) 
			throws ParseFragmentException {		
		panoplyLogProcessor = new PanoplyLogProcessor();
		panoplyLogProcessor.importLog(ldv);
	}
	*/
	/*
	public PanoplyLogProcessor getPanoplyLogProcessor(){
		return panoplyLogProcessor;
	}
	*/
	
	/*
	public Vector<AnalyzerEvent> setProtocolProject(ProtocolProject protocolproject){
		protocolProject = protocolproject;

		EnhancedAnalyzerEventList enhancedevtlst = panoplyLogProcessor.getAnalyzerEventList();
		Vector<AnalyzerEvent> evtlst = enhancedevtlst.getEventVector();
		Vector<AnalyzerEvent> matchedEventList = scanProtocol(evtlst);
		return matchedEventList;
	}
	*/
	
	/*
	public ProtocolProject getProtocolProject(){
		return protocolProject;
	}
	*/
	
	
	
	/*
	public Vector<AnalyzerEvent> scanProtocolModel(Collection<StateMachine> stateMachineList){
		System.out.println("------- Start scanning protocol model");
		
		Vector<AnalyzerEvent> matchedEventList = new Vector<AnalyzerEvent>();
		
		// find the source transitions from the protocol
		Collection<Transition> transitionLst = XMIImporter.getAllTransitions(stateMachineList);
		Collection<Transition> sourceTransitionLst = XMIImporter.findSourceEvents(transitionLst);
		if (sourceTransitionLst==null) return null;
		
		// find the source events from the execution history
		EnhancedAnalyzerEventList sourceEventLst = findSourceEvents();
		if (sourceEventLst==null) return null;
		
		// simple matching algorithm
		// match each source event in the protocol with the souce event in the execution
		// need to improve later
		for (int i=0; i<sourceEventLst.size(); i++){
			AnalyzerEvent anaevent = sourceEventLst.get(i);
			Iterator iter = sourceTransitionLst.iterator();
			while (iter.hasNext()){
				Transition transition = (Transition) iter.next();	
				if (doRecursiveMatchingBetweenExecAndDef(anaevent, transition)){
					// System.out.println("Find matching between " + anaevent + " and " + transition);
					matchedEventList.add(anaevent);
				}
			}
		}
		
		System.out.println("------- End scanning protocol model");
		return matchedEventList;
	}
	*/
	
	/*
	public Vector<AnalyzerEvent> whyNotEvent(AnalyzerEventMask eventmask){
		eventmask.getMaskDataComponent().print();
		Vector<Transition> transitionlst = protocolProject.getTransitionList();
		Vector<Transition> matchedtransition = 
			panoplyLogProcessor.findTransition(transitionlst, eventmask);
		if (matchedtransition==null) return null;
		
		
		System.out.println("Found " + matchedtransition.size() + " matched transitions");

		Vector<AnalyzerEvent> matchedEventList = new Vector();
		for (int i=0; i<matchedtransition.size(); i++){
			Transition matchedtrans = matchedtransition.get(i);
			Vector<PossibleProblem> problst = panoplyLogProcessor.whyNotEvent(matchedtrans);
			
			for (int j=0; j<problst.size(); j++){
				PossibleProblem prob = problst.get(j);
				AnalyzerEvent anaevent = prob.getSuspectAnalyzerEvent();
				matchedEventList.add(anaevent);
				
				System.out.println();
				System.out.println("*** Suspect " + (j+1) + " distance to goal " + anaevent.getDistanceToGoal());
				System.out.println("REASON: " + prob.getProblemDetail());
				System.out.println(anaevent.toLogString());
				System.out.println("***");
				System.out.println();			
			}
		}
		
		return matchedEventList;
	}
	*/
}
