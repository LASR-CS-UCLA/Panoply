package panoply.apps.analyzer.GUI.panel.treepanel.execution;

import javax.swing.tree.*;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.treepanel.TreePanel;

import java.util.*;
import analyzer.*;
import analyzer.event.*;
import analyzer.object.AnalyzerObjectType;
import analyzer.utils.ToStringWrapper;

/**
 * @author Nam Nguyen
 * 
 * Display the events by types (tree form)
 *
 */
public class EventTypePanel extends TreePanel {
	/**
	 * 
	 */
	private static final long serialVersionUID = -6140182455881861293L;
	long totalEventNumber = 0;

	public EventTypePanel(AnalyzerViewer parentdialog) {
		super(parentdialog, EMPTY_EVENT_ROOT_NODE);
	}

	public void setEventTypeTree(
			AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>> eventTypeMap) {
		DefaultTreeModel treeModel = (DefaultTreeModel) getTree().getModel();
		DefaultMutableTreeNode topNode;
		// empty map?
		if ((eventTypeMap == null) || (eventTypeMap.size() == 0)) {
			topNode = new DefaultMutableTreeNode(EMPTY_EVENT_ROOT_NODE);
			treeModel.setRoot(topNode);
			return;
		}
		Vector<AnalyzerObjectType> eventTypeVector = eventTypeMap.toVector();
		
		topNode = new DefaultMutableTreeNode();
		treeModel.setRoot(topNode);
		
		totalEventNumber = 0;	// reset the total number of events
		
		for (int i = 0; i < eventTypeVector.size(); i++) {
			AnalyzerEventType type = (AnalyzerEventType) eventTypeVector.get(i);
			Vector<AnalyzerEvent> eventSet = eventTypeMap.get(type);
			totalEventNumber += eventSet.size();
			DefaultMutableTreeNode node = new DefaultMutableTreeNode(
					new ToStringWrapper(type.toString() + " ("
							+ eventSet.size() + " events)", type));
			treeModel.insertNodeInto(node, topNode, topNode.getChildCount());
			addEventVector(treeModel, node, eventSet);
		}
		topNode.setUserObject(eventTypeVector.size() + " event types"
				+ " (" + totalEventNumber + " event intances)");
		treeModel.reload();
	}

	/**
	 * add a list of new event into the tree under a node
	 * 
	 * @param treeModel
	 * @param node			: parent node
	 * @param eventVector	: list of event to be added
	 * 
	 */
	void addEventVector(DefaultTreeModel treeModel,
			DefaultMutableTreeNode node, Vector<AnalyzerEvent> eventVector) {
		if ((eventVector == null) || (eventVector.size() <= 0))
			return;
		for (int i = 0; i < eventVector.size(); i++) {
			DefaultMutableTreeNode childnode = new DefaultMutableTreeNode(
					new ToStringWrapper(eventVector.get(i).getEventTitle(),
							eventVector.get(i)));
			treeModel.insertNodeInto(childnode, node, node.getChildCount());
		}
	}
}
