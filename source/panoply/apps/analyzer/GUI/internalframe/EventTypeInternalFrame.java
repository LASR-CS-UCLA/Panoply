package panoply.apps.analyzer.GUI.internalframe;

import java.util.*;
import javax.swing.JInternalFrame;

import analyzer.event.AnalyzerEvent;
import analyzer.event.AnalyzerEventTypeHashMap;

import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.treepanel.execution.EventTypePanel;

public class EventTypeInternalFrame  extends JInternalFrame{
	/**
	 * 
	 */
	private static final long serialVersionUID = 244651802105170447L;

	AnalyzerViewer parentDialog = null;
	
	EventTypePanel eventTypePanel;
	
	public EventTypeInternalFrame(AnalyzerViewer parentdialog){
		super("Event Types",
				true,	// resizable
				false,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		parentDialog = parentdialog;

		eventTypePanel = new EventTypePanel(parentDialog);
		add(eventTypePanel);
	}
	
	public void setEventTypeTree(
			AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>> eventTypeMap){
		eventTypePanel.setEventTypeTree(eventTypeMap);
	}
}
