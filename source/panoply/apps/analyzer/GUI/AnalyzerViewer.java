package panoply.apps.analyzer.GUI;

import java.awt.Dimension;
import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;
import java.awt.event.*;
import java.util.*;


import panoply.apps.analyzer.*;
import analyzer.event.*;
import analyzer.*;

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
	PanoplyLogProcessor logProcessor = null;	// main processor, to capture object & event sumary of log files
	private PanoplyLogDescriptorList selectedLogDescriptorList = null;	// description of log/ fragment files anlyzed
	
	JTabbedPane statTabbedPane = null;
	LogTreePanel logTreePanel = null;			// description of log/ fragment files anlyzed (view box - displayed)
	ObjectTypePanel objectTypePanel = null;		// tab pannel of object view of the analyzed files
	EventTypePanel eventTypePanel = null;		// tab pannel of event type view of the analyzed files
	
	
	// Vector<EventTreePanel> eventTreePanelList = new Vector<EventTreePanel>();
	
	JTextArea statusTextArea = null;			// status text: print out debug or event info
	
	JCheckBox withPreCondCheckbox = null;
	JCheckBox withNoPreCondCheckbox = null;
	JButton searchButton = null;
	JButton traceButton = null;
	
	EventDetailPanel eventDetailPanel = null;
	
	int selectedLogTreeScrollPaneX = 20;
	int selectedLogTreeScrollPaneY = 20;
	AnalyzerEventMask eventMask = null;
	
	public static final String SEARCH_EVENT_CMD = "SearchEvent";
	public static final String TRACE_EVENT_CMD = "TraceEvent";

	public AnalyzerViewer(Frame owner, boolean modal) {
		super(owner, modal);
		
		eventMask = new AnalyzerEventMask();
		
		setPreferredSize(new Dimension(1300, 900));
		// setLayout(new BorderLayout());
		setLayout(null);
		pack();
		logProcessor = new PanoplyLogProcessor();
		
		// tab Pane (events listing)
		statTabbedPane = new JTabbedPane();
		statTabbedPane.setBounds(selectedLogTreeScrollPaneX,
				selectedLogTreeScrollPaneY, 500, 400);
		add(statTabbedPane);
		logTreePanel = new LogTreePanel(this);
		statTabbedPane.addTab("Log Tree", logTreePanel);
		objectTypePanel = new ObjectTypePanel(this);
		statTabbedPane.addTab("Object Type", objectTypePanel);
		eventTypePanel = new EventTypePanel(this);
		statTabbedPane.addTab("Event Type", eventTypePanel);
		
		JPanel searchPane = new JPanel();
		SearchBoxItemListener searchBoxItemListener = new SearchBoxItemListener();
		withPreCondCheckbox = new JCheckBox("Contained Pre-condition");
		withPreCondCheckbox.setSelected(eventMask.includePreCond);
		withNoPreCondCheckbox = new JCheckBox("Contained NO Pre-condition");
		withNoPreCondCheckbox.setSelected(eventMask.includeNoPreCond);
		searchPane.add(withPreCondCheckbox);
		withPreCondCheckbox.addItemListener(searchBoxItemListener);		// Register a listener for the check boxes.
		searchPane.add(withNoPreCondCheckbox);
		withNoPreCondCheckbox.addItemListener(searchBoxItemListener);	// Register a listener for the check boxes.
		
		SearchBoxActionListener searchBoxActionListener = new SearchBoxActionListener();
		searchButton = new JButton("Search");
		searchButton.setActionCommand(SEARCH_EVENT_CMD);
		searchButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		searchButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		searchButton.addActionListener(searchBoxActionListener);
		searchButton.setToolTipText("Click to search events");
		searchPane.add(searchButton);
		
		traceButton = new JButton("Trace");
		traceButton.setActionCommand(TRACE_EVENT_CMD);
		traceButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		traceButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		traceButton.addActionListener(searchBoxActionListener);
		traceButton.setToolTipText("Click to trace back events");
		searchPane.add(traceButton);
		
		searchPane.setBounds(statTabbedPane.getX()+statTabbedPane.getWidth() + 20,
				statTabbedPane.getY(), 700, 100);
		searchPane.setBorder(
	            BorderFactory.createCompoundBorder(
	                    BorderFactory.createCompoundBorder(
	                                    BorderFactory.createTitledBorder("Search"),
	                                    BorderFactory.createEmptyBorder(5,5,5,5)),
	                                    searchPane.getBorder()));
	    add(searchPane);
	    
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

		eventDetailPanel = new EventDetailPanel();
		eventDetailPanel.setBounds(searchPane.getX(),
				searchPane.getY() + searchPane.getHeight() + 30, 700, 500);
	    add(eventDetailPanel);
	            
	}
	
	public JTabbedPane getStatTabbedPane(){
		return statTabbedPane;
	}

	/**
	 * @param desList: descriptor of all the fragments to be processed
	 * Get descriptor of all log files/fragments and processed sumary of all the 
	 * log/fragment files: read and sort by object/event views.
	 */
	public void setLogDescriptorList(PanoplyLogDescriptorList desList) {
		selectedLogDescriptorList = desList;
		
		// update the tree listing the log files to be analyzed
		LogViewerFrame.updateSelectedLogTree(desList, logTreePanel.tree);
		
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
		logProcessor.add(desList);
		objectTypePanel.updateObjectTypeTree(logProcessor.getObjectTypeMap());
		eventTypePanel.updateEventTypeTree(logProcessor.getEventTypeMap());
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
		printlnStatus(anaevent.toLogString());
		printlnStatus();
		eventDetailPanel.updateEvent(anaevent);
	}
	
	public void searchEvent(){
		EventInstancePanel eventinstancepanel = new EventInstancePanel(this);
		statTabbedPane.addTab("", eventinstancepanel);
		statTabbedPane.setTabComponentAt(statTabbedPane.getTabCount()-1, new ButtonTabComponent("Search", this, eventinstancepanel));
		eventinstancepanel.updateEventInstanceTree(logProcessor.getLogDescriptorList(), eventMask);	
		statTabbedPane.setSelectedComponent(eventinstancepanel);
	}
	
	public void traceEvent(PanoplyAnalyzerEvent anaevent){
		Vector<AnalyzerPreConditionObject> missingconditionobject = new Vector<AnalyzerPreConditionObject>();
		Vector<PanoplyAnalyzerEvent> conditioneventlst = logProcessor.tracePreCondEvent(anaevent, 1000, missingconditionobject);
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

		EventTracePanel eventtracepanel = new EventTracePanel(this);
		statTabbedPane.addTab("", eventtracepanel);
		statTabbedPane.setTabComponentAt(statTabbedPane.getTabCount()-1, new ButtonTabComponent("Trace", this, eventtracepanel));
		eventtracepanel.updateEventInstanceTree(anaevent);
		statTabbedPane.setSelectedComponent(eventtracepanel);
	}
	
	public class SearchBoxItemListener implements ItemListener{
        public void itemStateChanged(ItemEvent e) {        
            Object source = e.getItemSelectable();

            if (source == withPreCondCheckbox) {
            	eventMask.includePreCond = (e.getStateChange() == ItemEvent.SELECTED);
            } else if (source == withNoPreCondCheckbox) {
            	eventMask.includeNoPreCond = (e.getStateChange() == ItemEvent.SELECTED);            	
            } 
        }
	}
	
	public class SearchBoxActionListener implements ActionListener{
		public void actionPerformed(ActionEvent e) {
			// TODO Auto-generated method stub
			if (AnalyzerViewer.SEARCH_EVENT_CMD.equals(e.getActionCommand())){
				// set busy cursor
				Cursor oldCursor = getCursor();				
				setCursor(new Cursor(Cursor.WAIT_CURSOR));
				
				searchEvent();
				
				// normal cursor
				setCursor(oldCursor);
			} else if (AnalyzerViewer.TRACE_EVENT_CMD.equals(e.getActionCommand())){
				// set busy cursor
				Cursor oldCursor = getCursor();				
				setCursor(new Cursor(Cursor.WAIT_CURSOR));
				
				if (statTabbedPane !=null){
					Component selectedpanel = statTabbedPane.getSelectedComponent();
					if (selectedpanel instanceof EventTreePanel){
						((EventTreePanel) selectedpanel).actionPerformed(e);
					}
				}
				
				// normal cursor
				setCursor(oldCursor);
			} 
		}
		
	}
}
