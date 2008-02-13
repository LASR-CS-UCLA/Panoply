package panoply.apps.analyzer.GUI.internalframe;

import java.util.Collection;

import javax.swing.JInternalFrame;

import org.omg.uml.behavioralelements.statemachines.Transition;

import panoply.apps.analyzer.GUI.panel.treepanel.TreePanelNodeSelectionListener;
import panoply.apps.analyzer.GUI.panel.treepanel.protocol.TransitionTreePanel;

public class TransitionTreeInternalFrame extends JInternalFrame{
	TransitionTreePanel transitionTreePanel;
	
	public TransitionTreeInternalFrame(){
		super("Transitions",
				true,	// resizable
				true,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		
		transitionTreePanel = new TransitionTreePanel();
		add(transitionTreePanel);
		setSize(500, 400);
	}
	
	public TransitionTreeInternalFrame(Collection<Transition> transitionList,
			TreePanelNodeSelectionListener eventSelectionListener){
		this();
		setTransitionTree(transitionList);
		addNodeSelectionListener(eventSelectionListener);
	}
	
	public void addNodeSelectionListener(TreePanelNodeSelectionListener listener){
		transitionTreePanel.addNodeSelectionListener(listener);
	}
		
	/**
	 * Update the Panel to display all transition from a transition list
	 * 
	 * @param transitionList:	list of all transitions to be displayed
	 * 
	 */
	public void setTransitionTree(Collection<Transition> transitionList){
		transitionTreePanel.setTransitionTree(transitionList);
	}
}
