package panoply.apps.analyzer.GUI;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.beans.PropertyChangeListener;
import java.util.*;

import analyzer.*;
import analyzer.event.*;
import analyzer.object.AnalyzerObjectTypeHashMap;
import panoply.apps.analyzer.event.*;
import panoply.apps.analyzer.GUI.panel.treepanel.TreePanel;
import panoply.apps.analyzer.GUI.panel.treepanel.execution.EventCausalChainPanel;
import panoply.apps.analyzer.GUI.panel.treepanel.execution.EventCausalHierarchyPanel;
import panoply.apps.analyzer.GUI.panel.treepanel.execution.EventListPanel;
import panoply.apps.analyzer.GUI.panel.treepanel.execution.EventTypePanel;
import panoply.apps.analyzer.GUI.panel.treepanel.execution.LogFileInfoPanel;
import panoply.apps.analyzer.GUI.panel.treepanel.execution.ObjectTypePanel;
import panoply.apps.analyzer.GUI.panel.treepanel.protocol.TransitionTreePanel;
import panoply.apps.analyzer.log.processor.*;

import panoply.apps.analyzer.log.PanoplyLogDescriptor;

import org.omg.uml.behavioralelements.statemachines.*;

/**
 * @author Nam Nguyen
 *
 * Unused now, replaced by JInternalFrame
 */
public class InfoTabbedPane extends JTabbedPane{
	AnalyzerViewer parentDialog = null;
	LogFileInfoPanel logTreePanel = null;				// description of log/ fragment files anlyzed (view box - displayed)
	ObjectTypePanel objectTypePanel = null;		// tab pannel of object view of the analyzed files
	EventTypePanel eventTypePanel = null;		// tab pannel of event type view of the analyzed files
	public static int NUM_FIX_PANEL = 3;
	
	public InfoTabbedPane(AnalyzerViewer parentdialog, int width, int height){
		super();
		parentDialog = parentdialog;
		
		logTreePanel = new LogFileInfoPanel();
		addTab("Log Tree", logTreePanel);
		objectTypePanel = new ObjectTypePanel();
		addTab("Object Type", objectTypePanel);
		eventTypePanel = new EventTypePanel();
		addTab("Event Type", eventTypePanel);
	}
	
	public TreePanel getLogTreePanel(){
		return logTreePanel;
	}
	
	public void setObjectTypeTree(
			AnalyzerObjectTypeHashMap<HashSet<String>> objectTypeMap){
		objectTypePanel.setObjectTypeTree(objectTypeMap);
	}
	
	public void setEventTypeTree(
			AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>> eventTypeMap){
		eventTypePanel.setEventTypeTree(eventTypeMap);
	}
	
	public void update(PanoplyLogProcessor logProcessor){		
		// update the tree listing the log files to be analyzed
		// LogViewerFrame.updateSelectedLogTree(logProcessor.getLogDescriptorList(),
		//		getLogTreePanel().getTree());
		setObjectTypeTree(logProcessor.getObjectTypeMap());
		setEventTypeTree(logProcessor.getEventTypeMap());		
	}
	
	
	/**
	 * Find all events satisfied the mask and create a new tab
	 * to show the results, called from the SearchPanel (when user
	 * click on the search button)
	 * 
	 * @param eventmask:	the mask to find the event
	 * @param sortOption:	option to sort (see EventInstancePanel)
	 */
	public void searchEvents(Vector<PanoplyLogDescriptor> logDescriptorList,
			AnalyzerEventMask eventmask, int sortOption){
		EventListPanel eventinstancepanel = new EventListPanel();
		addTab("", eventinstancepanel);
		setTabComponentAt(getTabCount()-1, new ButtonTabComponent("Search", parentDialog, eventinstancepanel));
		eventinstancepanel.setEventInstanceTree(
				logDescriptorList, 
				eventmask, sortOption);	
		setSelectedComponent(eventinstancepanel);
	}
	
	public void displayEvents(Vector<AnalyzerEvent> eventList, String tabtitle){
		// display all matched event (with the prototype) in a panel
		EventListPanel eventinstancepanel = new EventListPanel();
		addTab("", eventinstancepanel);
		setTabComponentAt(getTabCount()-1, new ButtonTabComponent(tabtitle, parentDialog, eventinstancepanel));
		eventinstancepanel.setEventInstanceTree(eventList);	
		setSelectedComponent(eventinstancepanel);	
	}
	
	
	public void traceEvent(
			PanoplyAnalyzerEvent tracedanaevent,
			boolean isprecond,
			int traceLevelOption){
		EventCausalChainPanel eventtracepanel = new EventCausalChainPanel();
		addTab("", eventtracepanel);
		setTabComponentAt(getTabCount()-1, new ButtonTabComponent("TraceToOrig", parentDialog, eventtracepanel));
		eventtracepanel.setEventInstanceTree(tracedanaevent, isprecond, traceLevelOption);
		setSelectedComponent(eventtracepanel);
	}
	
	public void viewConditionHierachyForSelectedEvent(AnalyzerEvent selectedAnalyzerEvent,
			int direction){
		EventCausalHierarchyPanel viewcondpanel = new EventCausalHierarchyPanel();
		addTab("", viewcondpanel);
		setTabComponentAt(getTabCount()-1, new ButtonTabComponent("Condition", parentDialog, viewcondpanel));
		viewcondpanel.setEventInstanceTree(selectedAnalyzerEvent, direction);
		setSelectedComponent(viewcondpanel);		
	}
	
	public void displayAllTransitions(Collection<Transition> transitionList){
		TransitionTreePanel transtreepanel = new TransitionTreePanel();
		addTab("", transtreepanel);
		setTabComponentAt(getTabCount()-1, new ButtonTabComponent("Transitions", parentDialog, transtreepanel));
		transtreepanel.setTransitionTree(transitionList);
		setSelectedComponent(transtreepanel);		
	}
}
