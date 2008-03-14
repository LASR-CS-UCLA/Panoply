package panoply.apps.analyzer.GUI.panel.treepanel.protocol;

import javax.swing.tree.*;
import java.util.*;

import analyzer.protocoldef.ProtocolHelper;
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

	public TransitionTreePanel() {
		super(EMPTY_EVENT_ROOT_NODE);
	}
		
	/**
	 * Update the Panel to display all transition from a transition list
	 * 
	 * @param transitionList:	list of all transitions to be displayed
	 * 
	 */
	public void setTransitionTree(Collection<Transition> transitionList){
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
			DefAnalyzerEvent defanaevt = ProtocolHelper.getTriggerDae(trans);
			if (defanaevt==null) defanaevt = ProtocolHelper.getRefDae(trans);
			DefaultMutableTreeNode childnode = new DefaultMutableTreeNode(					
					new ToStringWrapper(defanaevt.getName(),trans));
			treeModel.insertNodeInto(childnode, topNode, topNode.getChildCount());			
		}
		treeModel.reload();
	}
}
