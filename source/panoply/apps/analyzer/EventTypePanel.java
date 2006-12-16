package panoply.apps.analyzer;

import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;
import java.util.*;
import analyzer.*;
import analyzer.event.*;
import analyzer.utils.ToStringWrapper;

public class EventTypePanel extends JPanel {
	/**
	 * 
	 */
	private static final long serialVersionUID = -6140182455881861293L;
	public static final String EMPTY_OBJECT_TYPE_ROOT_NODE = "0 event";
	JTree eventTypeTree = null;

	public EventTypePanel() {
		super(new GridLayout(1, 1));
		eventTypeTree = new JTree(new DefaultTreeModel(
				new DefaultMutableTreeNode(EMPTY_OBJECT_TYPE_ROOT_NODE)));
		JScrollPane objectTypeTreeScrollPane = new JScrollPane(eventTypeTree,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		add(objectTypeTreeScrollPane);
	}

	public void updateEventTypeTree(
			AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>> eventTypeMap) {
		DefaultTreeModel treeModel = (DefaultTreeModel) eventTypeTree.getModel();
		DefaultMutableTreeNode topNode;
		// empty map?
		if ((eventTypeMap == null) || (eventTypeMap.size() == 0)) {
			topNode = new DefaultMutableTreeNode(EMPTY_OBJECT_TYPE_ROOT_NODE);
			treeModel.setRoot(topNode);
			return;
		}
		Vector<AnalyzerObjectType> eventTypeVector = eventTypeMap.toVector();
		topNode = new DefaultMutableTreeNode(eventTypeVector.size()
				+ " event types");
		treeModel.setRoot(topNode);
		for (int i = 0; i < eventTypeVector.size(); i++) {
			AnalyzerEventType type = (AnalyzerEventType) eventTypeVector.get(i);
			Vector<AnalyzerEvent> eventSet = eventTypeMap.get(type);
			DefaultMutableTreeNode node = new DefaultMutableTreeNode(
					new ToStringWrapper(type.toString() + " ("
							+ eventSet.size() + " events)", type));
			treeModel.insertNodeInto(node, topNode, topNode.getChildCount());
			addEventVector(treeModel, node, eventSet);
		}
	}

	void addEventVector(DefaultTreeModel treeModel,
			DefaultMutableTreeNode node, Vector<AnalyzerEvent> eventVector) {
		if ((eventVector == null) || (eventVector.size() <= 0))
			return;
		for (int i = 0; i < eventVector.size(); i++) {
			DefaultMutableTreeNode childnode = new DefaultMutableTreeNode(
					new ToStringWrapper(eventVector.get(i).getEventType().toString(),
							eventVector.get(i)));
			treeModel.insertNodeInto(childnode, node, node.getChildCount());
		}
	}
}
