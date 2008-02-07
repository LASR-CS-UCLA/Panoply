package panoply.apps.analyzer.GUI;

import java.awt.Dimension;
import java.io.*;

import javax.swing.*;
import java.util.*;

import org.omg.uml.behavioralelements.statemachines.*;
import org.omg.uml.foundation.core.Parameter;

import analyzer.*;
import analyzer.event.*;
import analyzer.log.io.*;
import analyzer.log.processor.*;
import analyzer.log.StackTraceWrapper;
import analyzer.object.AnalyzerPreConditionWrapperObject;
import analyzer.protocoldef.UICommand;
import analyzer.protocoldef.XMIImporter;
import analyzer.utils.*;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.*;
import panoply.apps.analyzer.GUI.internalframe.EventTypeInternalFrame;
import panoply.apps.analyzer.GUI.internalframe.ManipulateEventInternalFrame;
import panoply.apps.analyzer.GUI.internalframe.MessageInternalFrame;
import panoply.apps.analyzer.GUI.internalframe.ObjectTypeInternalFrame;
import panoply.apps.analyzer.GUI.panel.SearchPanel;
import panoply.apps.analyzer.GUI.panel.ManipulateEventPanel;
import panoply.apps.analyzer.log.PanoplyLogDescriptorList;
import panoply.apps.analyzer.log.processor.PanoplyLogProcessor;

import panoply.event.*;
import panoply.network.*;

import panoply.sphere.SpherePrefs;


/**
 * @author Nam Nguyen
 * 
 * AnalyzerViewer:
 * 		launched by LogViewerFrame 
 * 		view and display statistic numbers of selected log files/fragments
 * 					_ Object types
 * 					_ Event types
 * 
 */
public class AnalyzerViewer extends JFrame {
	static String dialogName = "Analyzer Viewer";
	LogViewer parentApplication = null;
	
	PanoplyLogProcessor logProcessor = null;	// main processor, to capture object & event sumary of log files
	XMIImporter xmiImporter = new XMIImporter();
	Collection xmiModelCollection = null;	
	private PanoplyLogDescriptorList selectedLogDescriptorList = null;	// description of log/ fragment files anlyzed
	
	ArgoClient argoClient = null;
	
	//********************************************
	//********* USER INTERFACE *******************
	//********************************************
	JDesktopPane analyzerDesktopPane = null;
	AnalyzerViewerMenuBar menuBar = null;
	InfoTabbedPane infoTabbedPane = null;
	ObjectTypeInternalFrame objectTypeInternalFrame;
	EventTypeInternalFrame eventTypeInternalFrame;
	// JTextArea statusTextArea = null;			// status text: print out debug or event info
	// CommandPanel commandPanel = null;
	SearchPanel searchPanel = null;		
	// SelectedEventPanel selectedEventPanel = null;
	MessageInternalFrame ifMessage;
	ManipulateEventInternalFrame ifDisplayEventInfo;
	
	int selectedLogTreeScrollPaneX = 20;
	int selectedLogTreeScrollPaneY = 20;
	
	ExampleFileFilter specFileFilter; 
	JFileChooser specFileDialog;
	//********************************************
	//********* END OF USER INTERFACE ************
	//********************************************

	public AnalyzerViewer(LogViewer parent) {
		super(dialogName);
		
		parentApplication = parent;
		
		setPreferredSize(new Dimension(1300, 1000));
		// setLayout(new BorderLayout());
		setLayout(null);
		pack();
		analyzerDesktopPane = new JDesktopPane();
		analyzerDesktopPane.setDragMode(JDesktopPane.OUTLINE_DRAG_MODE);
		setContentPane(analyzerDesktopPane);
		
		
		
		logProcessor = new PanoplyLogProcessor();
		
		menuBar = new AnalyzerViewerMenuBar(this);
		setJMenuBar(menuBar);
		
		// tab Pane (events listing)
		infoTabbedPane = new InfoTabbedPane(this, 460, 360);
		infoTabbedPane.setBounds(selectedLogTreeScrollPaneX,
				selectedLogTreeScrollPaneY, 500, 400);
		// add(infoTabbedPane);
		
		objectTypeInternalFrame = new ObjectTypeInternalFrame(this);
		objectTypeInternalFrame.setBounds(selectedLogTreeScrollPaneX,
				selectedLogTreeScrollPaneY, 500, 400);
		objectTypeInternalFrame.setVisible(true);
		analyzerDesktopPane.add(objectTypeInternalFrame);
		
		eventTypeInternalFrame = new EventTypeInternalFrame(this);
		eventTypeInternalFrame.setBounds(selectedLogTreeScrollPaneX,
				selectedLogTreeScrollPaneY, 500, 400);
		eventTypeInternalFrame.setVisible(true);
		analyzerDesktopPane.add(eventTypeInternalFrame);
		
		searchPanel = new SearchPanel(this);		
		searchPanel.setBounds(infoTabbedPane.getX()+infoTabbedPane.getWidth() + 20,
				infoTabbedPane.getY(), 720, 410);
		searchPanel.setBorder(
	            BorderFactory.createCompoundBorder(
	                    BorderFactory.createCompoundBorder(
	                                    BorderFactory.createTitledBorder("Search"),
	                                    BorderFactory.createEmptyBorder(5,5,5,5)),
	                                    searchPanel.getBorder()));
	    // add(searchPanel);
	    
	    // Output text		
		ifMessage = new MessageInternalFrame(this);
		ifMessage.setBounds(infoTabbedPane.getX(),
        		infoTabbedPane.getY() + infoTabbedPane.getHeight()+30, 500, 400);
		ifMessage.setVisible(true);
		analyzerDesktopPane.add(ifMessage);
		/*
		statusTextArea = new JTextArea();
		statusTextArea.setEditable(false);
		statusTextArea.setName("Description");
		statusTextArea.setText("");
		statusTextArea.setLineWrap(true);
        statusTextArea.setWrapStyleWord(true);
        JScrollPane areaScrollPane = new JScrollPane(statusTextArea);
        areaScrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        areaScrollPane.setBounds(infoTabbedPane.getX(),
        		infoTabbedPane.getY() + infoTabbedPane.getHeight()+30, 500, 400);
        areaScrollPane.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                                BorderFactory.createTitledBorder("Status"),
                                BorderFactory.createEmptyBorder(5,5,5,5)),
                areaScrollPane.getBorder()));
                
		add(areaScrollPane);
		*/
		
		ifDisplayEventInfo = new ManipulateEventInternalFrame(this);
		ifDisplayEventInfo.setBounds(searchPanel.getX(), 
				searchPanel.getY() + searchPanel.getHeight() + 30, 720, 420);
		ifDisplayEventInfo.setVisible(true);
		analyzerDesktopPane.add(ifDisplayEventInfo);
		
		/*
		selectedEventPanel = new SelectedEventPanel(this);
		selectedEventPanel.setBounds(searchPanel.getX(), 
				searchPanel.getY() + searchPanel.getHeight() + 30, 720, 420);
		selectedEventPanel.setBorder(
	            BorderFactory.createCompoundBorder(
	                    BorderFactory.createCompoundBorder(
	                                    BorderFactory.createTitledBorder("Selected Event"),
	                                    BorderFactory.createEmptyBorder(5,5,5,5)),
	                                    selectedEventPanel.getBorder()));
		add(selectedEventPanel);
		*/
				
		// Dialogbox to for user to choose log directory
		specFileDialog = new JFileChooser();
		specFileDialog.setDialogTitle("Choose XMI specification file");
		specFileDialog.setFileSelectionMode(JFileChooser.FILES_ONLY);
		specFileFilter = new ExampleFileFilter();
		specFileFilter.addExtension("xmi");
		specFileDialog.setFileFilter(specFileFilter);
	}
	
	public void setArgoClient(ArgoClient argoclient){
		argoClient = argoclient;
	}
	
	public JTabbedPane getInfoTabbedPane(){
		return infoTabbedPane;
	}
	
	public SearchPanel getSearchPanel(){
		return searchPanel;
	}
	
	public ManipulateEventPanel getSelectedEventPanel(){
		return ifDisplayEventInfo.getSelectedEventPanel();
	}

	/**
	 * @param desList: descriptor of all the fragments to be processed
	 * Get descriptor of all log files/fragments and processed sumary of all the 
	 * log/fragment files: read and sort by object/event views.
	 */
	public void setLogDescriptorList(PanoplyLogDescriptorList desList) {
		// clean up the interface
		ifMessage.getMessageTextArea().setText("");	
		while (infoTabbedPane.getTabCount()>InfoTabbedPane.NUM_FIX_PANEL){
			infoTabbedPane.removeTabAt(InfoTabbedPane.NUM_FIX_PANEL);
		}
		System.gc();
		
		selectedLogDescriptorList = desList;
		logProcessor = new PanoplyLogProcessor();
		logProcessor.importLog(desList);
		
		// update the tree listing the log files to be analyzed
		LogViewerFrame.updateSelectedLogTree(desList, infoTabbedPane.getLogTreePanel().getTree());		
		infoTabbedPane.update(logProcessor);
		
		objectTypeInternalFrame.setObjectTypeTree(logProcessor.getObjectTypeMap());
		eventTypeInternalFrame.setEventTypeTree(logProcessor.getEventTypeMap());
	}
	
	public void printStatus(String status){
		ifMessage.getMessageTextArea().append(status);
	}
	
	public void printlnStatus(String status){
		ifMessage.getMessageTextArea().append(status);
		ifMessage.getMessageTextArea().append("\n");
	}
	
	public void printlnStatus(){
		ifMessage.getMessageTextArea().append("\n");
	}

	/**
	 * Called when a new object is selected
	 * If object is AnalyzerEvent or Transition, SelectedEvent panel
	 * will display the detail infos of the object
	 * 
	 * @param object: the newly selected object
	 */
	public void objectSelected(Object object){
		if (object instanceof AnalyzerEvent){
			AnalyzerEvent anaevent = (AnalyzerEvent) object;
			printStatus("["+anaevent.getEventLongTitle()+"] ");
			printlnStatus(anaevent.toDetailString());
			printlnStatus();
			getSelectedEventPanel().newEventSelected(anaevent);
		} else if (object instanceof Transition){
			Transition transition = (Transition) object;
			getSelectedEventPanel().newTransitionSelected(transition);
		}
	}
	
	public void dropEvent(EventToDrop evttodrop){
        Network spherenet = new Network("131.179.192.170:1066");
        JoinEvent je = new JoinEvent(spherenet);
        je.manuallyGenerated = true;
		parentApplication.sendMyEvent(new DropEvent(EventSubType.REGISTER,evttodrop));
	}
	
	public void undropEvent(EventToDrop evttodrop){
        Network spherenet = new Network("131.179.192.170:1066");
        JoinEvent je = new JoinEvent(spherenet);
        je.manuallyGenerated = true;
		parentApplication.sendMyEvent(new DropEvent(EventSubType.UNREGISTER,evttodrop));
	}
	
	/**
	 * Find all events satisfied the mask and create a new tab
	 * to show the results, called from the SearchPanel (when user
	 * click on the search button)
	 * 
	 * @param eventmask:	the mask to find the event
	 * @param sortOption:	option to sort (see EventInstancePanel)
	 */
	public void searchEvent(AnalyzerEventMask eventmask, int sortOption){
		infoTabbedPane.searchEvents(
				logProcessor.getLogDescriptorList(),
				eventmask, sortOption);
	}
	
	public void whyNotEvent(AnalyzerEventMask eventmask){
		Collection<StateMachine> statemachinediagramlst = 
			xmiImporter.getAllStateMachineDiagrams(xmiModelCollection);
		Collection<Transition> alltransitionlist = xmiImporter.getAllTransitions(statemachinediagramlst);
		Vector<Transition> matchedtransition = logProcessor.findTransition(alltransitionlist, eventmask);
		if (matchedtransition==null){
			printlnStatus("** ERROR - No matching transition in the protocol found");
			return;
		}
		
		System.out.println("Found " + matchedtransition.size() + " matched transitions");
		/*
		for (int i=0; i<matchedtransition.size(); i++){
			XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) matchedtransition.get(i).getTrigger());
		}
		*/

		Vector<AnalyzerEvent> matchedEventList = new Vector();
		for (int i=0; i<matchedtransition.size(); i++){
			Transition matchedtrans = matchedtransition.get(i);
			Vector<PossibleProblem> problst = logProcessor.whyNotEvent(matchedtrans);
			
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
		
		infoTabbedPane.displayEvents(matchedEventList, "Suspects");
	}
	
	public void displayAllTransitions(){
		Collection<StateMachine> statemachinediagramlst = 
			xmiImporter.getAllStateMachineDiagrams(xmiModelCollection);
		Collection<Transition> alltransitionlist = xmiImporter.getAllTransitions(statemachinediagramlst);
		infoTabbedPane.displayAllTransitions(alltransitionlist);
	}
	
	public void traceEventBackward(PanoplyAnalyzerEvent anaevent, int traceLevelOption){
		if (anaevent==null){
			printlnStatus("Please select an event first");
			return;
		}
		
		if (!logProcessor.isTraceAllDone()){ 
			Vector<AnalyzerPreConditionWrapperObject> missingconditionobject = new Vector<AnalyzerPreConditionWrapperObject>();
			Vector<PanoplyAnalyzerEvent> conditioneventlst = logProcessor.tracePreCondEvent(
					anaevent, 
					PanoplyLogProcessor.UNBOUND_DEPTH_LEVEL_SEARCH, 
					missingconditionobject);
			printlnStatus("Precondition list ** START **");
			if ((conditioneventlst==null) || (conditioneventlst.size()==0)) {
				printlnStatus("None found");
			} else {
				for (int i=0; i<conditioneventlst.size(); i++){
					printStatus("["+conditioneventlst.get(i).getEventLongTitle()+"] ");
					printlnStatus(conditioneventlst.get(i).toLogString());
					printlnStatus();
				}
			}
	
			if (missingconditionobject.size()>0){
				printlnStatus("Missing these condition object:");
				for (int i=0; i<missingconditionobject.size(); i++){
					printlnStatus(missingconditionobject.get(i).toLogString());
					printlnStatus();
				}
			}
			printlnStatus("Precondition list ** END **");
		}
		
		infoTabbedPane.traceEvent(anaevent, true, traceLevelOption);
	}
	
	public void traceEventForward(PanoplyAnalyzerEvent anaevent, int traceLevelOption){
		if (anaevent==null){
			printlnStatus("Please select an event first");
			return;
		}
		infoTabbedPane.traceEvent(anaevent, false, traceLevelOption);
	}
	
	public void viewConditionHierachyForSelectedEvent(AnalyzerEvent selectedAnalyzerEvent,
			int direction){
		if (selectedAnalyzerEvent==null){
			printlnStatus("Please select an event first");
			return;
		}
		infoTabbedPane.viewConditionHierachyForSelectedEvent(selectedAnalyzerEvent, direction);		
	}
	
	public void findStackTraceForSelectedEvent(AnalyzerEvent selectedAnalyzerEvent){
		if (selectedAnalyzerEvent==null){
			printlnStatus("Please select an event first");
			return;
		}
		StackTraceWrapper stackwrapper = TraceLogger.findStackTraceForEvent(selectedAnalyzerEvent);
		if (stackwrapper==null){
			printlnStatus("Can't find stack trace");
			return;			
		}
		printlnStatus("** Stack trace start *** ");
		Vector<String> stacktracestring = stackwrapper.getStackTraceString();
		for (int i=0; i<stacktracestring.size(); i++){
			printlnStatus(stacktracestring.get(i));
		}
		printlnStatus("** Stack trace end *** \n");
	}
	
	/**
	 * Trace and establish all link for pre/post conditions for all events
	 * 
	 */
	public void traceAllEvent(){
		Vector<AnalyzerPreConditionWrapperObject> missingconditionobject = new Vector<AnalyzerPreConditionWrapperObject>();
		
		logProcessor.traceImmPreCondEvent(missingconditionobject);
		logProcessor.updatePreCondEventCausalLength();		
		logProcessor.updatePostCondEventCausalLength();	
		logProcessor.buildHierachyCondition();
		logProcessor.createAutoLayerForSameEventFlow();
		
		if (missingconditionobject.size()>0){
			printlnStatus("** Missing these condition object:");
			for (int i=0; i<missingconditionobject.size(); i++){
				printlnStatus(missingconditionobject.get(i).toLogString());
				printlnStatus();
			}
			printlnStatus("** End of Missing condition object:");
		}	
		printlnStatus("Trace All DONE...");
	}
	
	public void loadSpecFile(){
		// specFileDialog.setCurrentDirectory(logDirFile);
		int returnVal = specFileDialog.showOpenDialog(this);
		if (returnVal == specFileDialog.APPROVE_OPTION) {
			// System.out.println(specFileDialog.getSelectedFile());
			xmiModelCollection = xmiImporter.read(specFileDialog.getSelectedFile().toURI().toString());
			Vector<AnalyzerEvent> matchedEventList = logProcessor.scanProtocolModel(
					xmiImporter.getAllStateMachineDiagrams(xmiModelCollection));
			infoTabbedPane.displayEvents(matchedEventList, "Matched Proto");
		}
	}
	
	public void importLog(){
		LogViewerFrame logViewerFrame = new LogViewerFrame(this);
		String defaultLogDirName = SpherePrefs.getProperty(
				PanoplyPreferenceTag.COLLECTED_LOG_DIR_STRING,
				PanoplyPreferenceTag.DEFAULT_LOG_ANALYZER_DIR);
		File logdirfile = new File(defaultLogDirName);
		File[] subfiles = logdirfile.listFiles();
		File lastmodifieddir = null;
		if (subfiles!=null){
			for (int i=0; i<subfiles.length;i++){
				if (subfiles[i].isDirectory()){
					if (lastmodifieddir==null) lastmodifieddir = subfiles[i];
					else if (subfiles[i].lastModified()>lastmodifieddir.lastModified()) lastmodifieddir = subfiles[i]; 
				}
			}
		} 
		if (lastmodifieddir!=null) logViewerFrame.setLogDirName(lastmodifieddir);
		else logViewerFrame.setLogDirName(defaultLogDirName);
	}
	
	public void commandToArgoAppToFront(){
		if (argoClient==null){
			printlnStatus("ArgoClient is not setup yet");
			return;			
		}
		
		UICommand uicmd = new UICommand(UICommand.APP_TO_FRONT, null);
		argoClient.sendCommand(uicmd);		
	}
	
	public void commandToArgoShowTransition(AnalyzerEvent selectedAnalyzerEvent){
		if (argoClient==null){
			printlnStatus("ArgoClient is not setup yet");
			return;			
		}
		
		if (selectedAnalyzerEvent==null){
			printlnStatus("Please select an event first");
			return;
		}
		
		Transition transition = 
			(Transition) selectedAnalyzerEvent.getMatchedDefinitionEvent();
		if (transition==null){
			printlnStatus("This event doesn't have a matching prototype transition");
			return;
		}
		
		Parameter param = XMIImporter.getParameter((DefAnalyzerEvent)transition.getTrigger(), PanoplyLogProcessor.PROTOTYPE_ID_PARAM);
		
		/*
		ObjectOutputStream oos = argoClient.getObjectOutputStream();
		try{
			String transID = param.getDefaultValue().getBody();
			UICommand uicmd = new UICommand(UICommand.SHOW_TRANSITION_EVENT,
					transID);
			oos.writeObject(transID);
			printlnStatus("Sent to Argo: " + uicmd.toString());
		} catch (IOException e){
			System.out.println(e);
		}
		*/
		
		String transID = param.getDefaultValue().getBody();
		UICommand uicmd = new UICommand(UICommand.SHOW_TRANSITION_EVENT,
				transID);
		argoClient.sendCommand(uicmd);
	}
	
	public void commandByArgo(UICommand uicmd){
    	if (uicmd==null) return;
    	
    	if (uicmd.checkCommand(UICommand.SHOW_TRANSITION_EVENT)){
    		commandByArgoShowTransition(uicmd);
    		commandByArgoAppToFront(uicmd);
    	} else if (uicmd.checkCommand(UICommand.APP_TO_FRONT)){
    		commandByArgoAppToFront(uicmd);
    	}
	}
	
	public void commandByArgoShowTransition(UICommand uicmd){
		Object attch = uicmd.getAttachment();
		if (attch == null){
			printlnStatus("Received NULL attachment from Argo");
			return;
		}
		
		Collection<StateMachine> statemachinediagramlst = 
			xmiImporter.getAllStateMachineDiagrams(xmiModelCollection);
		
		Transition trans = XMIImporter.findTransitionByParamFromStateMachineList(statemachinediagramlst,
				PanoplyLogProcessor.PROTOTYPE_ID_PARAM,
				attch.toString());
		
		if (trans==null){
			printlnStatus("Can not find a transition that matches the request");
			return;
		} else{
			printlnStatus("Received transition from Argo " + trans.getName());
			getSelectedEventPanel().newTransitionSelected(trans);
		}		
	}
	
	public void commandByArgoAppToFront(UICommand uicmd){
		setVisible(false);
		setVisible(true);
		toFront();
	}
}
