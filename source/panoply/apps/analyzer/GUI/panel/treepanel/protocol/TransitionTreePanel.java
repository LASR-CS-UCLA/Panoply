package panoply.apps.analyzer.GUI.panel.treepanel.protocol;

import javax.swing.tree.*;
import java.util.*;

import analyzer.protocoldef.XMIImporter;
import analyzer.utils.ToStringWrapper;

import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.treepanel.TreePanel;

import org.omg.uml.behavioralelements.statemachines.*;

public class TransitionTreePanel extends TreePanel{
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 7733102032318425186L;

	public TransitionTreePanel(AnalyzerViewer parentdialog) {
		super(parentdialog, EMPTY_EVENT_ROOT_NODE);
	}
		
	/**
	 * Update the Panel to display all events from an eventList
	 * 
	 * @param eventList:	list of all event to be displayed
	 * 
	 */
	public void updateTreeByTransitionList(Collection<Transition> transitionList){
		DefaultTreeModel treeModel = (DefaultTreeModel) getTree().getModel();
		DefaultMutableTreeNode topNode;
		
		if (transitionList==null){
			topNode = new DefaultMutableTreeNode(EMPTY_EVENT_ROOT_NODE);
			treeModel.setRoot(topNode);
			return;
		}
		
		topNode = new DefaultMutableTreeNode(transitionList.size() + " protocol events");
		treeModel.setRoot(topNode);
		
		// add each event
		Iterator iter = transitionList.iterator();
		while (iter.hasNext()){
			Transition trans = (Transition) iter.next();
			DefAnalyzerEvent defanaevt = XMIImporter.getDefAnalyzerEvent(trans);
			
			DefaultMutableTreeNode childnode = new DefaultMutableTreeNode(					
					new ToStringWrapper(defanaevt.getName(),trans));
			treeModel.insertNodeInto(childnode, topNode, topNode.getChildCount());			
		}
		treeModel.reload();
	}
}
