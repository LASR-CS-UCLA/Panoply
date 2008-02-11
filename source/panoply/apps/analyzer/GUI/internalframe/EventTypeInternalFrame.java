package panoply.apps.analyzer.GUI.internalframe;

import java.util.*;
import javax.swing.JInternalFrame;

import analyzer.event.AnalyzerEvent;
import analyzer.event.AnalyzerEventTypeHashMap;

import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.treepanel.TreePanelNodeSelectionListener;
import panoply.apps.analyzer.GUI.panel.treepanel.execution.EventTypePanel;

public class EventTypeInternalFrame  extends JInternalFrame{
	/**
	 * 
	 */
	private static final long serialVersionUID = 244651802105170447L;
	
	EventTypePanel eventTypePanel;
	
	public EventTypeInternalFrame(){
		super("Event Types",
				true,	// resizable
				false,	// closable
				true,	// maximizable
				true	// iconifiable
				);

		eventTypePanel = new EventTypePanel();
		add(eventTypePanel);
		setSize(500, 400);
	}
	
	public void setEventTypeTree(
			AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>> eventTypeMap){
		eventTypePanel.setEventTypeTree(eventTypeMap);
	}
	
	public void addNodeSelectionListener(TreePanelNodeSelectionListener listener){
		eventTypePanel.addNodeSelectionListener(listener);
	}
}
