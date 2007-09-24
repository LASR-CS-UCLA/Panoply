package panoply.apps.analyzer.GUI;

import javax.swing.*;
import java.util.*;

import analyzer.*;
import analyzer.event.*;
import panoply.apps.analyzer.event.*;
import panoply.apps.analyzer.GUI.Panel.SearchResult.EventTypePanel;
import panoply.apps.analyzer.GUI.Panel.SearchResult.ObjectTypePanel;
import panoply.apps.analyzer.GUI.Panel.SearchResult.TreePanel;
import panoply.apps.analyzer.GUI.Panel.SearchResult.EventTreePanel;
import panoply.apps.analyzer.GUI.Panel.SearchResult.EventTracePanel;
import panoply.apps.analyzer.GUI.Panel.SearchResult.ViewConditionPanel;
import panoply.apps.analyzer.log.PanoplyLogDescriptor;

public class InfoTabbedPane extends JTabbedPane{
	AnalyzerViewer parentDialog = null;
	TreePanel logTreePanel = null;				// description of log/ fragment files anlyzed (view box - displayed)
	ObjectTypePanel objectTypePanel = null;		// tab pannel of object view of the analyzed files
	EventTypePanel eventTypePanel = null;		// tab pannel of event type view of the analyzed files
	
	public InfoTabbedPane(AnalyzerViewer parentdialog, int width, int height){
		super();
		parentDialog = parentdialog;
		
		logTreePanel = new TreePanel(parentDialog, 
				Constant.EMPTY_SELECTED_LOG_FILE_ROOT_NODE);
		addTab("Log Tree", logTreePanel);
		objectTypePanel = new ObjectTypePanel(parentDialog);
		addTab("Object Type", objectTypePanel);
		eventTypePanel = new EventTypePanel(parentDialog);		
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
	
	public void displayEvents(Vector<AnalyzerEvent> eventList){
		// display all matched event (with the prototype) in a panel
		EventTreePanel eventinstancepanel = new EventTreePanel(parentDialog);
		addTab("", eventinstancepanel);
		setTabComponentAt(getTabCount()-1, new ButtonTabComponent("Matched", parentDialog, eventinstancepanel));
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
}
