package panoply.apps.analyzer;

import java.awt.Cursor;
import java.util.Iterator;
import java.util.List;
import java.util.Vector;
import javax.swing.JOptionPane;
import org.omg.uml.behavioralelements.statemachines.EventTemplate;
import org.omg.uml.behavioralelements.statemachines.Transition;
import org.omg.uml.foundation.core.Parameter;
import org.omg.uml.foundation.datatypes.Expression;
import analyzer.UIComponent;
import analyzer.event.AnalyzerEvent;
import analyzer.event.AnalyzerEventMask;
import analyzer.event.EnhancedAnalyzerEventList;
import analyzer.log.processor.PossibleProblem;
import analyzer.protocoldef.ProtocolHelper;
import analyzer.protocoldef.ProtocolProject;
import analyzer.protocoldef.XMIImporter;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.internalframe.EventListInternalFrame;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.log.PanoplyLogDescriptorList;
import panoply.apps.analyzer.log.processor.PanoplyLogProcessor;
import panoply.apps.analyzer.log.processor.ParseFragmentException;

public class PanoplyLogAnalyzer {
	PanoplyLogProcessor panoplyLogProcessor;
	ProtocolProject protocolProject;
	AnalyzerViewer analyzerViewer;
	
	public PanoplyLogAnalyzer(AnalyzerViewer analyzerviewer){
		panoplyLogProcessor = new PanoplyLogProcessor();
		protocolProject = null;
		analyzerViewer = analyzerviewer;
	}
	
	public void setPanoplyLogProcessor(PanoplyLogProcessor panoplylogprocessor){
		panoplyLogProcessor = panoplylogprocessor;
	}
	
	public PanoplyLogProcessor getPanoplyLogProcessor(){
		return panoplyLogProcessor;
	}
	
	public Vector<AnalyzerEvent> setProtocolProject(ProtocolProject protocolproject){
		protocolProject = protocolproject;

		EnhancedAnalyzerEventList enhancedevtlst = panoplyLogProcessor.getAnalyzerEventList();
		Vector<AnalyzerEvent> evtlst = enhancedevtlst.getEventVector();
		Vector<AnalyzerEvent> matchedEventList = scanProtocol(evtlst);
		return matchedEventList;
	}
	
	public ProtocolProject getProtocolProject(){
		return protocolProject;
	}
	
	/**
	 * @param desList: descriptor of all the fragments to be processed
	 * Get descriptor of all log files/fragments and processed sumary of all the 
	 * log/fragment files: read and sort by object/event views.
	 * @throws ParseFragmentException 
	 */
	public void setLogDescriptorList(PanoplyLogDescriptorList desList) 
			throws ParseFragmentException {		
		panoplyLogProcessor = new PanoplyLogProcessor();
		panoplyLogProcessor.importLog(desList);
	}
	
	/**
	 * Scan protocol definitions and match with execution history
	 * 
	 */
	public Vector<AnalyzerEvent> scanProtocol(Vector<AnalyzerEvent> evtlst){
		System.out.println("------- Start scanning protocol model");
		
		Vector<AnalyzerEvent> matchedEventList = new Vector<AnalyzerEvent>();
		int ignoredEventCount = 0;
		
		for (int i=0; i<evtlst.size(); i++){
			PanoplyAnalyzerEvent anaevent = (PanoplyAnalyzerEvent) evtlst.get(i);
			Vector<EventTemplate> evttmplst = findClosedMatchEventTemplate(anaevent);
			if (evttmplst==null) ignoredEventCount++;
			else{
				if (evttmplst.size()>1){
					System.out.println("WARNING: Found multiple matching event template");
				}
				Vector<Transition> transitionlst = ProtocolHelper.getTransitionsThatUse(evttmplst);
				findClosedMatchTransitions(anaevent, transitionlst);
				anaevent.setMatchedTransitions(transitionlst);
				if (transitionlst.size()>0) matchedEventList.add(anaevent);
				if (transitionlst.size()>1) 
					System.out.println("Ambiguous for analyzer event " + anaevent.getSelfGeneratedEventID());					
			}
		}
			
		System.out.println("------- End scanning protocol model");
		return matchedEventList;
	}
	
	/**
	 * Filter closed match transition in a candidate transition list
	 * by looking at causal relationship
	 * 
	 * @param anaevent
	 * @param candidatelst
	 */
	public void findClosedMatchTransitions(PanoplyAnalyzerEvent anaevent, Vector<Transition> candidatelst){
		
	}
	
	/**
	 * Find ALL event template that match an analyzer event
	 * @param anaevt
	 * @return
	 */
	public Vector<EventTemplate> findAllEventTemplate(PanoplyAnalyzerEvent anaevt){
		String codeID = anaevt.getCodeID();
		if (codeID==null) return null;
		else{
			Vector<EventTemplate> evttmplst = protocolProject.findEventTemplateByCodeID(codeID);
			if ((evttmplst==null) || (evttmplst.size()<=0)){
				System.out.println("Can't find EventTemplate to match code ID " + codeID);
				return null;
			}
			Vector<EventTemplate> candidates = new Vector();
			for (int i=0; i <evttmplst.size(); i++){
				EventTemplate evttmp = evttmplst.get(i);
				if (compareEventParameters(anaevt, evttmp)) candidates.add(evttmp);
			}
			return candidates;
		}
	}
	
	/**
	 * Find event template that closed match to an analyzer event
	 * @param anaevt
	 * @return
	 */
	public Vector<EventTemplate> findClosedMatchEventTemplate(PanoplyAnalyzerEvent anaevt){
		Vector<EventTemplate> candidates = findAllEventTemplate(anaevt);
		ProtocolHelper.filterParentEventTemplate(candidates);
		return candidates;
	}
	
	/**
	 * Compare the parameters of the exec AnalyzerEvent the protocol EventTemplate
	 * 
	 * (by comparing the values of the attributes) - Partial Match
	 * 
	 * @param anaevent:				event from execution history
	 * @param eventtemplate:		eventtemplate from the protocol
	 * @return:				 		true if equal 
	 */
	public static boolean compareEventParameters(
			AnalyzerEvent anaevent, EventTemplate eventtemplate){
		if ((anaevent == null) || (eventtemplate==null)) return false;
		UIComponent anaeventcomp = anaevent.getBriefDynamicDataComponent();
		
		// extract all the parameters of the event template
		List<Parameter> maskparamList = eventtemplate.getParameter();
		
		Iterator iterator = maskparamList.iterator();
    	while (iterator.hasNext()) {
    		Parameter maskparam = (Parameter) iterator.next();
    		String maskparamname = maskparam.getName();	
    		
    		Expression paramvalueexp = maskparam.getDefaultValue(); 
    		if (paramvalueexp!=null){
    			String paramvaluestr = paramvalueexp.getBody();
    			if (paramvaluestr!=null){
    				paramvaluestr = paramvaluestr.trim();
    				if (paramvaluestr.length()==0) continue;
    				
    				// find the corresponding param in the analyzer event
    				UIComponent matchedcomponent = anaeventcomp.findSubComponentByLongUIName(maskparamname);
    				if (matchedcomponent==null) return false;
    				if (!paramvaluestr.equals(matchedcomponent.getRawValue())) return false;
    			}
    		}
    	}
    	return true;
	}
	
	
	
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
}
