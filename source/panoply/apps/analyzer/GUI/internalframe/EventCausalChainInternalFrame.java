package panoply.apps.analyzer.GUI.internalframe;

import javax.swing.JInternalFrame;

import panoply.apps.analyzer.GUI.panel.treepanel.TreePanelNodeSelectionListener;
import panoply.apps.analyzer.GUI.panel.treepanel.execution.EventCausalChainPanel;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;

public class EventCausalChainInternalFrame extends JInternalFrame{	
	/**
	 * 
	 */
	private static final long serialVersionUID = -1196295635415786127L;
	EventCausalChainPanel eventCausalChainPanel;
	
	public EventCausalChainInternalFrame(){
		super("Causal Chain",
				true,	// resizable
				true,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		
		eventCausalChainPanel = new EventCausalChainPanel();
		add(eventCausalChainPanel);
	}
	
	public EventCausalChainInternalFrame(
			PanoplyAnalyzerEvent tracedanaevent,
			boolean isprecond,
			int traceLevelOption,
			TreePanelNodeSelectionListener eventSelectionListener){
		this();
		setEventInstanceTree(tracedanaevent, isprecond, traceLevelOption);
		addNodeSelectionListener(eventSelectionListener);
		setVisible(true);
		setSize(500, 400);
	}
	
	public void setEventInstanceTree(
			PanoplyAnalyzerEvent tracedanaevent,
			boolean isprecond,
			int traceLevelOption){
		eventCausalChainPanel.setEventInstanceTree(tracedanaevent, isprecond, traceLevelOption);
	}
	
	public void addNodeSelectionListener(TreePanelNodeSelectionListener listener){
		eventCausalChainPanel.addNodeSelectionListener(listener);
	}
}
