package analyzer.gui.internalframe;

import javax.swing.JInternalFrame;

import analyzer.event.AnalyzerEvent;
import analyzer.gui.panel.treepanel.TreePanelNodeSelectionListener;
import analyzer.gui.panel.treepanel.execution.EventCausalChainPanel;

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
			AnalyzerEvent tracedanaevent,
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
			AnalyzerEvent tracedanaevent,
			boolean isprecond,
			int traceLevelOption){
		eventCausalChainPanel.setEventInstanceTree(tracedanaevent, isprecond, traceLevelOption);
	}
	
	public void addNodeSelectionListener(TreePanelNodeSelectionListener listener){
		eventCausalChainPanel.addNodeSelectionListener(listener);
	}
}
