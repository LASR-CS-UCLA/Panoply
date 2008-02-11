package panoply.apps.analyzer.GUI.internalframe;

import javax.swing.JInternalFrame;

import analyzer.event.AnalyzerEvent;

import panoply.apps.analyzer.GUI.panel.treepanel.TreePanelNodeSelectionListener;
import panoply.apps.analyzer.GUI.panel.treepanel.execution.EventCausalHierarchyPanel;

public class EventCausalHierarchyInternalFrame extends JInternalFrame{
	EventCausalHierarchyPanel eventCausalHierarchyPanel;
	
	public EventCausalHierarchyInternalFrame(){
		super("Causal Hierarchy",
				true,	// resizable
				true,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		
		eventCausalHierarchyPanel = new EventCausalHierarchyPanel();
		add(eventCausalHierarchyPanel);
	}
	
	public EventCausalHierarchyInternalFrame(
			AnalyzerEvent anaevent,
			int direction,
			TreePanelNodeSelectionListener eventSelectionListener){
		this();
		setEventInstanceTree(anaevent, direction);
		addNodeSelectionListener(eventSelectionListener);
		setVisible(true);
		setSize(500, 400);
	}

	public void setEventInstanceTree(
			AnalyzerEvent anaevent,
			int direction){
		eventCausalHierarchyPanel.setEventInstanceTree(anaevent, direction);
	}
	
	public void addNodeSelectionListener(TreePanelNodeSelectionListener listener){
		eventCausalHierarchyPanel.addNodeSelectionListener(listener);
	}
}
