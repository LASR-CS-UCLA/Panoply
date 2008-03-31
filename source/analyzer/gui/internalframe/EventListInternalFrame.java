package analyzer.gui.internalframe;

import java.util.Vector;

import javax.swing.JInternalFrame;

import analyzer.event.AnalyzerEvent;
import analyzer.event.AnalyzerEventMask;
import analyzer.gui.panel.treepanel.TreePanelNodeSelectionListener;
import analyzer.gui.panel.treepanel.execution.EventListPanel;
import analyzer.log.LogDescriptor;

public class EventListInternalFrame extends JInternalFrame{

	/**
	 * 
	 */
	private static final long serialVersionUID = -112029683330543409L;
	EventListPanel eventListPanel;
	
	public EventListInternalFrame(String frameTittle){
		super(frameTittle,
				true,	// resizable
				true,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		
		eventListPanel = new EventListPanel();
		add(eventListPanel);
		setSize(500, 400);
	}
	
	public EventListInternalFrame(
			String frameTitle,
			Vector<LogDescriptor> logDescriptorList,
			AnalyzerEventMask mask,
			int sortOption,
			TreePanelNodeSelectionListener eventSelectionListener){
		this(frameTitle);
		setEventInstanceTree(logDescriptorList, mask, sortOption);
		addNodeSelectionListener(eventSelectionListener);
		setVisible(true);
		setSize(500, 400);
	}
	
	public EventListInternalFrame(
			String frameTitle,
			Vector<AnalyzerEvent> eventList,
			TreePanelNodeSelectionListener eventSelectionListener){
		this(frameTitle);
		setEventInstanceTree(eventList);
		addNodeSelectionListener(eventSelectionListener);
		setVisible(true);
	}
	
	public void setEventInstanceTree(
			Vector<LogDescriptor> logDescriptorList,
			AnalyzerEventMask mask,
			int sortOption) {
		eventListPanel.setEventInstanceTree(logDescriptorList, mask, sortOption);
	}
	
	public void setEventInstanceTree(Vector<AnalyzerEvent> eventList){
		eventListPanel.setEventInstanceTree(eventList);
	}
	
	public void addNodeSelectionListener(TreePanelNodeSelectionListener listener){
		eventListPanel.addNodeSelectionListener(listener);
	}
}
