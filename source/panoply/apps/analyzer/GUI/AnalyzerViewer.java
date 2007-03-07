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
	private JTree selectedLogTree = null;		// description of log/ fragment files anlyzed (view box - displayed)
	
	JTabbedPane statTabbedPane = null;
	ObjectTypePanel objectTypePanel = null;		// tab pannel of object view of the analyzed files
	EventTypePanel eventTypePanel = null;		// tab pannel of event type view of the analyzed files
	// EventInstancePanel eventInstancePanel = null;	// tab pannel of event view of the analyzed files
	
	// Vector<EventTreePanel> eventTreePanelList = new Vector<EventTreePanel>();
	
	JTextArea statusTextArea = null;			// status text: print out debug or event info
	
	JCheckBox withPreCondCheckbox = null;
	JCheckBox withNoPreCondCheckbox = null;
	JButton searchButton = null;
	JButton traceButton = null;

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
		selectedLogTree = new JTree(new DefaultTreeModel(
				new DefaultMutableTreeNode(
						Constant.EMPTY_SELECTED_LOG_FILE_ROOT_NODE)));
		JScrollPane selectedLogTreeScrollPane = new JScrollPane(
				selectedLogTree, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		selectedLogTreeScrollPane.setBounds(selectedLogTreeScrollPaneX,
				selectedLogTreeScrollPaneY, 500, 300);
		add(selectedLogTreeScrollPane);
		
		// tab Pane (events listing)
		statTabbedPane = new JTabbedPane();
		statTabbedPane.setBounds(selectedLogTreeScrollPane.getX(),
				selectedLogTreeScrollPane.getY()
						+ selectedLogTreeScrollPane.getHeight() + 30, 600, 500);
		add(statTabbedPane);
		objectTypePanel = new ObjectTypePanel(this);
		statTabbedPane.addTab("Object Type", objectTypePanel);
		eventTypePanel = new EventTypePanel(this);
		statTabbedPane.addTab("Event Type", eventTypePanel);
		// statTabbedPane.setTabComponentAt(0, new ButtonTabComponent("Object Type", this, objectTypePanel));
		// statTabbedPane.setTabComponentAt(1, new ButtonTabComponent("Event Type", this, eventTypePanel));
		// statTabbedPane.setTabComponentAt(2, new ButtonTabComponent("Event Instance", this, eventInstancePanel));
		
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
        areaScrollPane.setBounds(statTabbedPane.getX()+statTabbedPane.getWidth() + 20,
				statTabbedPane.getY(), 500, 400);
        areaScrollPane.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                                BorderFactory.createTitledBorder("Status"),
                                BorderFactory.createEmptyBorder(5,5,5,5)),
                areaScrollPane.getBorder()));
		add(areaScrollPane);
		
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
		
		searchPane.setBounds(selectedLogTreeScrollPane.getX()+selectedLogTreeScrollPane.getWidth() + 20,
				selectedLogTreeScrollPane.getY(), 700, 300);
		searchPane.setBorder(
	            BorderFactory.createCompoundBorder(
	                    BorderFactory.createCompoundBorder(
	                                    BorderFactory.createTitledBorder("Search"),
	                                    BorderFactory.createEmptyBorder(5,5,5,5)),
	                                    searchPane.getBorder()));
	    add(searchPane);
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
		LogViewerFrame.updateSelectedLogTree(desList, selectedLogTree);
		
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
		// eventInstancePanel.updateEventInstanceTree(logProcessor.getLogDescriptorList(), eventMask);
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
	
	/*
	public void updateEventInstanceTree(){
		eventInstancePanel.updateEventInstanceTree(logProcessor.getLogDescriptorList(), eventMask);		
	}
	*/
	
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
