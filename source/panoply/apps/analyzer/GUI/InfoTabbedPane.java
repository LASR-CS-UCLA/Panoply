package panoply.apps.analyzer.GUI;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.beans.PropertyChangeListener;
import java.util.*;

import analyzer.*;
import analyzer.event.*;
import analyzer.object.AnalyzerObjectTypeHashMap;
import panoply.apps.analyzer.event.*;
import panoply.apps.analyzer.GUI.panel.tabtree.TreePanel;
import panoply.apps.analyzer.GUI.panel.tabtree.execution.EventTracePanel;
import panoply.apps.analyzer.GUI.panel.tabtree.execution.EventTreePanel;
import panoply.apps.analyzer.GUI.panel.tabtree.execution.EventTypePanel;
import panoply.apps.analyzer.GUI.panel.tabtree.execution.ObjectTypePanel;
import panoply.apps.analyzer.GUI.panel.tabtree.execution.ViewConditionPanel;
import panoply.apps.analyzer.GUI.panel.tabtree.protocol.*;
import panoply.apps.analyzer.log.processor.*;

import panoply.apps.analyzer.log.PanoplyLogDescriptor;

import org.omg.uml.behavioralelements.statemachines.*;

public class InfoTabbedPane extends JTabbedPane{
	AnalyzerViewer parentDialog = null;
	TreePanel logTreePanel = null;				// description of log/ fragment files anlyzed (view box - displayed)
	ObjectTypePanel objectTypePanel = null;		// tab pannel of object view of the analyzed files
	EventTypePanel eventTypePanel = null;		// tab pannel of event type view of the analyzed files
	public static int NUM_FIX_PANEL = 3;
	
	public InfoTabbedPane(AnalyzerViewer parentdialog, int width, int height){
		super();
		parentDialog = parentdialog;
		
		logTreePanel = new TreePanel(parentDialog, 
				Constant.EMPTY_SELECTED_LOG_FILE_ROOT_NODE);
		addTab("Log Tree", logTreePanel);
		objectTypePanel = new ObjectTypePanel(parentDialog);
		addTab("Object Type", objectTypePanel);
		eventTypePanel = new EventTypePanel(parentDialog);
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
		EventTreePanel eventinstancepanel = new EventTreePanel(parentDialog);
		addTab("", eventinstancepanel);
		setTabComponentAt(getTabCount()-1, new ButtonTabComponent("Search", parentDialog, eventinstancepanel));
		eventinstancepanel.updateEventInstanceTree(
				logDescriptorList, 
				eventmask, sortOption);	
		setSelectedComponent(eventinstancepanel);
	}
	
	public void displayEvents(Vector<AnalyzerEvent> eventList, String tabtitle){
		// display all matched event (with the prototype) in a panel
		EventTreePanel eventinstancepanel = new EventTreePanel(parentDialog);
		addTab("", eventinstancepanel);
		setTabComponentAt(getTabCount()-1, new ButtonTabComponent(tabtitle, parentDialog, eventinstancepanel));
		eventinstancepanel.updateEventInstanceTreeByEventList(eventList);	
		setSelectedComponent(eventinstancepanel);	
	}
	
	
	public void traceEvent(
			PanoplyAnalyzerEvent tracedanaevent,
			boolean isprecond,
			int traceLevelOption){
		EventTracePanel eventtracepanel = new EventTracePanel(parentDialog);
		addTab("", eventtracepanel);
		setTabComponentAt(getTabCount()-1, new ButtonTabComponent("TraceToOrig", parentDialog, eventtracepanel));
		eventtracepanel.updateEventInstanceTree(tracedanaevent, isprecond, traceLevelOption);
		setSelectedComponent(eventtracepanel);
	}
	
	public void viewConditionHierachyForSelectedEvent(AnalyzerEvent selectedAnalyzerEvent,
			int direction){
		ViewConditionPanel viewcondpanel = new ViewConditionPanel(parentDialog);
		addTab("", viewcondpanel);
		setTabComponentAt(getTabCount()-1, new ButtonTabComponent("Condition", parentDialog, viewcondpanel));
		viewcondpanel.updateEventInstanceTree(selectedAnalyzerEvent, direction);
		setSelectedComponent(viewcondpanel);		
	}
	
	public void displayAllTransitions(Collection<Transition> transitionList){
		TransitionTreePanel transtreepanel = new TransitionTreePanel(parentDialog);
		addTab("", transtreepanel);
		setTabComponentAt(getTabCount()-1, new ButtonTabComponent("Transitions", parentDialog, transtreepanel));
		transtreepanel.updateTreeByTransitionList(transitionList);
		setSelectedComponent(transtreepanel);		
	}
}
