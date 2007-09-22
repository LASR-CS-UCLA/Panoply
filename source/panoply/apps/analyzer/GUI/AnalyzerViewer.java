package panoply.apps.analyzer.GUI;

import java.awt.Component;
import java.awt.Dimension;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;

import analyzer.*;
import analyzer.event.*;
import analyzer.protocoldef.XMIImporter;
import analyzer.log.io.*;
import analyzer.log.processor.*;
import analyzer.log.StackTraceWrapper;
import analyzer.utils.*;

import org.omg.uml.behavioralelements.statemachines.*;

import panoply.apps.analyzer.event.*;
import panoply.apps.analyzer.GUI.Panel.SearchPanel;
import panoply.apps.analyzer.GUI.Panel.CommandPanel;
import panoply.apps.analyzer.GUI.Panel.SelectedEventPanel;
import panoply.apps.analyzer.GUI.Panel.SearchResult.EventInstancePanel;
import panoply.apps.analyzer.GUI.Panel.SearchResult.EventTracePanel;
import panoply.apps.analyzer.GUI.Panel.SearchResult.EventTypePanel;
import panoply.apps.analyzer.GUI.Panel.SearchResult.ObjectTypePanel;
import panoply.apps.analyzer.GUI.Panel.SearchResult.TreePanel;
import panoply.apps.analyzer.GUI.Panel.SearchResult.ViewConditionPanel;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.log.PanoplyLogDescriptorList;
import panoply.apps.analyzer.log.processor.PanoplyLogProcessor;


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
public class AnalyzerViewer extends JDialog {
	static String dialogName = "Analyzer Viewer";
	PanoplyLogProcessor logProcessor = null;	// main processor, to capture object & event sumary of log files

	XMIImporter xmiImporter = new XMIImporter();
	Collection xmiModelCollection = null; 
	
	private PanoplyLogDescriptorList selectedLogDescriptorList = null;	// description of log/ fragment files anlyzed
	
	JTabbedPane statTabbedPane = null;
	CommandPanel commandPanel = null;
	SearchPanel searchPanel = null;
	TreePanel logTreePanel = null;			// description of log/ fragment files anlyzed (view box - displayed)
	ObjectTypePanel objectTypePanel = null;		// tab pannel of object view of the analyzed files
	EventTypePanel eventTypePanel = null;		// tab pannel of event type view of the analyzed files
	
	
	// Vector<EventTreePanel> eventTreePanelList = new Vector<EventTreePanel>();
	
	JTextArea statusTextArea = null;			// status text: print out debug or event info	
	
	SelectedEventPanel selectedEventPanel = null;
	
	int selectedLogTreeScrollPaneX = 20;
	int selectedLogTreeScrollPaneY = 20;
	
	ExampleFileFilter specFileFilter; 
	JFileChooser specFileDialog;

	public AnalyzerViewer(Frame owner, boolean modal) {
		super(owner, modal);
		this.setTitle(dialogName);
		
		setPreferredSize(new Dimension(1300, 1000));
		// setLayout(new BorderLayout());
		setLayout(null);
		pack();
		logProcessor = new PanoplyLogProcessor();
		
		// tab Pane (events listing)
		statTabbedPane = new JTabbedPane();
		statTabbedPane.setBounds(selectedLogTreeScrollPaneX,
				selectedLogTreeScrollPaneY, 500, 400);
		add(statTabbedPane);
		logTreePanel = new TreePanel(this, Constant.EMPTY_SELECTED_LOG_FILE_ROOT_NODE);
		statTabbedPane.addTab("Log Tree", logTreePanel);
		objectTypePanel = new ObjectTypePanel(this);
		statTabbedPane.addTab("Object Type", objectTypePanel);
		eventTypePanel = new EventTypePanel(this);
		statTabbedPane.addTab("Event Type", eventTypePanel);
		
		commandPanel = new CommandPanel(this);		
		commandPanel.setBounds(statTabbedPane.getX()+statTabbedPane.getWidth() + 20,
				statTabbedPane.getY(), 720, 60);
		commandPanel.setBorder(
	            BorderFactory.createCompoundBorder(
	                    BorderFactory.createCompoundBorder(
	                                    BorderFactory.createTitledBorder("Command"),
	                                    BorderFactory.createEmptyBorder(5,5,5,5)),
	                                    commandPanel.getBorder()));
	    add(commandPanel);
		
		
		searchPanel = new SearchPanel(this);		
		searchPanel.setBounds(statTabbedPane.getX()+statTabbedPane.getWidth() + 20,
				commandPanel.getY() + commandPanel.getHeight() + 5, 720, 410);
		searchPanel.setBorder(
	            BorderFactory.createCompoundBorder(
	                    BorderFactory.createCompoundBorder(
	                                    BorderFactory.createTitledBorder("Search"),
	                                    BorderFactory.createEmptyBorder(5,5,5,5)),
	                                    searchPanel.getBorder()));
	    add(searchPanel);
	    
	    // Output text
		statusTextArea = new JTextArea();
		statusTextArea.setEditable(false);
		statusTextArea.setName("Description");
		statusTextArea.setText("");
		statusTextArea.setLineWrap(true);
        statusTextArea.setWrapStyleWord(true);
        JScrollPane areaScrollPane = new JScrollPane(statusTextArea);
        areaScrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        areaScrollPane.setBounds(statTabbedPane.getX(),
        		statTabbedPane.getY() + statTabbedPane.getHeight()+30, 500, 400);
        areaScrollPane.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                                BorderFactory.createTitledBorder("Status"),
                                BorderFactory.createEmptyBorder(5,5,5,5)),
                areaScrollPane.getBorder()));
		add(areaScrollPane);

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
				
		// Dialogbox to for user to choose log directory
		specFileDialog = new JFileChooser();
		specFileDialog.setDialogTitle("Choose XMI specification file");
		specFileDialog.setFileSelectionMode(JFileChooser.FILES_ONLY);
		specFileFilter = new ExampleFileFilter();
		specFileFilter.addExtension("xmi");
		specFileDialog.setFileFilter(specFileFilter);
		/*
		viewEventDetailPanel.setBounds(searchPanel.getX(),
				searchPanel.getY() + searchPanel.getHeight() + 30, 700, 400);
	    add(viewEventDetailPanel);
	    */
	            
	}
	
	public JTabbedPane getStatTabbedPane(){
		return statTabbedPane;
	}
	
	public SearchPanel getSearchPanel(){
		return searchPanel;
	}

	/**
	 * @param desList: descriptor of all the fragments to be processed
	 * Get descriptor of all log files/fragments and processed sumary of all the 
	 * log/fragment files: read and sort by object/event views.
	 */
	public void setLogDescriptorList(PanoplyLogDescriptorList desList) {
		// clean up the interface
		statusTextArea.setText("");
		while (statTabbedPane.getTabCount()>3){
			statTabbedPane.removeTabAt(3);
		}
		System.gc();
		
		selectedLogDescriptorList = desList;
		
		// update the tree listing the log files to be analyzed
		LogViewerFrame.updateSelectedLogTree(desList, logTreePanel.getTree());		
		
		logProcessor = new PanoplyLogProcessor();
		// processed the log files in the desList
		updateLogProcessor(desList);
	}

	/**
	 * update the objects and events statistical analysis from files specified in desList
	 * 
	 * @param desList: files to be analyzed
	 */
	public void updateLogProcessor(PanoplyLogDescriptorList desList) {
		logProcessor.processLog(desList);
		objectTypePanel.setObjectTypeTree(logProcessor.getObjectTypeMap());
		eventTypePanel.setEventTypeTree(logProcessor.getEventTypeMap());
	}
	
	public void printStatus(String status){
		statusTextArea.append(status);
	}
	
	public void printlnStatus(String status){
		statusTextArea.append(status);
		statusTextArea.append("\n");
	}
	
	public void printlnStatus(){
		statusTextArea.append("\n");
	}
	
	public void objectSelected(AnalyzerEvent anaevent){
		printStatus("["+anaevent.getEventLongTitle()+"] ");
		printlnStatus(anaevent.toDetailString());
		printlnStatus();
		selectedEventPanel.newEventSelected(anaevent);
	}
	
	public void dropEvent(EventToDrop evttodrop){
		LogViewerFrame frame = (LogViewerFrame) getOwner();
		frame.dropEvent(evttodrop);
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
		EventInstancePanel eventinstancepanel = new EventInstancePanel(this);
		statTabbedPane.addTab("", eventinstancepanel);
		statTabbedPane.setTabComponentAt(statTabbedPane.getTabCount()-1, new ButtonTabComponent("Search", this, eventinstancepanel));
		eventinstancepanel.updateEventInstanceTree(logProcessor.getLogDescriptorList(), 
				eventmask, sortOption);	
		statTabbedPane.setSelectedComponent(eventinstancepanel);
	}
	
	public void whyNotEvent(AnalyzerEventMask eventmask){
		Collection<StateMachine> statemachinediagramlst = 
			xmiImporter.getAllStateMachineDiagrams(xmiModelCollection);
		Collection<Transition> alltransitionlist = xmiImporter.getAllTransitions(statemachinediagramlst);
		Vector<Transition> matchedtransition = logProcessor.findTransition(alltransitionlist, eventmask);
		System.out.println("Found " + matchedtransition.size() + " matched transitions");
		for (int i=0; i<matchedtransition.size(); i++){
			XMIImporter.printAnalyzerEvent((DefAnalyzerEvent) matchedtransition.get(i).getTrigger());
		}
		
		for (int i=0; i<matchedtransition.size(); i++){
			Transition matchedtrans = matchedtransition.get(i);
			Vector<PossibleProblem> problst = logProcessor.whyNotEvent(matchedtrans);
			
			for (int j=0; j<problst.size(); j++){
				PossibleProblem prob = problst.get(j);
				AnalyzerEvent anaevent = prob.getSuspectAnalyzerEvent();
				
				System.out.println();
				System.out.println("*** Suspect " + j + " distance to goal " + anaevent.getDistanceToGoal());
				System.out.println("REASON: " + prob.getProblemDetail());
				System.out.println(anaevent.toLogString());
				System.out.println("***");
				System.out.println();			
			}

			/*
			EventInstancePanel eventinstancepanel = new EventInstancePanel(this);
			statTabbedPane.addTab("", eventinstancepanel);
			statTabbedPane.setTabComponentAt(statTabbedPane.getTabCount()-1, new ButtonTabComponent("Suspect", this, eventinstancepanel));
			eventinstancepanel.updateEventInstanceTreeByEventList(
					anaeventlst);	
			statTabbedPane.setSelectedComponent(eventinstancepanel);
			*/
		}
	}
	
	/*
	public void traceEvent(ActionEvent e){
		if (statTabbedPane !=null){
			Component selectedpanel = statTabbedPane.getSelectedComponent();
			if (selectedpanel instanceof EventTreePanel){
				((EventTreePanel) selectedpanel).actionPerformed(e);
			} else {
				System.out.println(Constant.ERROR_MSG_NO_EVENT_SELECT_TO_TRACE);
			}
		}
	}
	*/
	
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

		EventTracePanel eventtracepanel = new EventTracePanel(this);
		statTabbedPane.addTab("", eventtracepanel);
		statTabbedPane.setTabComponentAt(statTabbedPane.getTabCount()-1, new ButtonTabComponent("TraceToOrig", this, eventtracepanel));
		eventtracepanel.updateEventInstanceTree(anaevent, true, traceLevelOption);
		statTabbedPane.setSelectedComponent(eventtracepanel);
	}
	
	public void traceEventForward(PanoplyAnalyzerEvent anaevent, int traceLevelOption){
		if (anaevent==null){
			printlnStatus("Please select an event first");
			return;
		}
		
		EventTracePanel eventtracepanel = new EventTracePanel(this);
		statTabbedPane.addTab("", eventtracepanel);
		statTabbedPane.setTabComponentAt(statTabbedPane.getTabCount()-1, new ButtonTabComponent("TraceForward", this, eventtracepanel));
		eventtracepanel.updateEventInstanceTree(anaevent, false, traceLevelOption);
		statTabbedPane.setSelectedComponent(eventtracepanel);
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
			System.out.println(specFileDialog.getSelectedFile());
			xmiModelCollection = xmiImporter.read(specFileDialog.getSelectedFile().toURI().toString());
			Vector<AnalyzerEvent> matchedEventList = logProcessor.scanProtocolModel(
					xmiImporter.getAllStateMachineDiagrams(xmiModelCollection));
			
			// display all matched event (with the prototype) in a panel
			EventInstancePanel eventinstancepanel = new EventInstancePanel(this);
			statTabbedPane.addTab("", eventinstancepanel);
			statTabbedPane.setTabComponentAt(statTabbedPane.getTabCount()-1, new ButtonTabComponent("Matched", this, eventinstancepanel));
			eventinstancepanel.updateEventInstanceTreeByEventList(matchedEventList);	
			statTabbedPane.setSelectedComponent(eventinstancepanel);			
		}
	}
	
	public void viewConditionHierachyForSelectedEvent(AnalyzerEvent selectedAnalyzerEvent,
			int direction){
		if (selectedAnalyzerEvent==null){
			printlnStatus("Please select an event first");
			return;
		}

		ViewConditionPanel viewcondpanel = new ViewConditionPanel(this);
		statTabbedPane.addTab("", viewcondpanel);
		statTabbedPane.setTabComponentAt(statTabbedPane.getTabCount()-1, new ButtonTabComponent("Condition", this, viewcondpanel));
		viewcondpanel.updateEventInstanceTree(selectedAnalyzerEvent, direction);
		statTabbedPane.setSelectedComponent(viewcondpanel);		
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
}
