package panoply.apps.analyzer.GUI.panel.treepanel.execution;

import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import java.awt.*;
import java.util.*;
import analyzer.*;
import analyzer.event.*;
import analyzer.object.AnalyzerObjectType;
import analyzer.object.AnalyzerObjectTypeHashMap;
import analyzer.utils.ToStringWrapper;

/**
 * @author Nam Nguyen
 * 
 * Display the object by types
 *
 */
public class ObjectTypePanel extends JPanel {
	/**
	 * 
	 */
	private static final long serialVersionUID = 6694155506578872094L;
	public static final String EMPTY_OBJECT_TYPE_ROOT_NODE = "0 object";
	JTree objectTypeTree = null;
	AnalyzerViewer parentDialog = null;		// back pointer to the parent dialog

	public ObjectTypePanel(AnalyzerViewer parentdialog) {
		super(new GridLayout(1, 1));
		parentDialog = parentdialog;
		
		objectTypeTree = new JTree(new DefaultTreeModel(
				new DefaultMutableTreeNode(EMPTY_OBJECT_TYPE_ROOT_NODE)));
		JScrollPane objectTypeTreeScrollPane = new JScrollPane(objectTypeTree,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		add(objectTypeTreeScrollPane);
	}

	public void setObjectTypeTree(
			AnalyzerObjectTypeHashMap<HashSet<String>> objectTypeMap) {
		DefaultTreeModel treeModel = (DefaultTreeModel) objectTypeTree.getModel();
		DefaultMutableTreeNode topNode;
		// empty map?
		if ((objectTypeMap == null) || (objectTypeMap.size() == 0)) {
			topNode = new DefaultMutableTreeNode(EMPTY_OBJECT_TYPE_ROOT_NODE);
			treeModel.setRoot(topNode);
			return;
		}
		Vector<AnalyzerObjectType> objectTypeVector = objectTypeMap.toVector();
		topNode = new DefaultMutableTreeNode(objectTypeVector.size()
				+ " object types");
		treeModel.setRoot(topNode);
		for (int i = 0; i < objectTypeVector.size(); i++) {
			AnalyzerObjectType type = objectTypeVector.get(i);
			HashSet<String> objectSet = objectTypeMap.get(type);
			DefaultMutableTreeNode node = new DefaultMutableTreeNode(
					new ToStringWrapper(type.toString() + " ("
							+ objectSet.size() + " objects)", type));
			treeModel.insertNodeInto(node, topNode, topNode.getChildCount());
			addObjectSet(treeModel, node, objectSet);
		}
	}

	void addObjectSet(DefaultTreeModel treeModel, DefaultMutableTreeNode node,
			HashSet<String> objectSet) {
		if ((objectSet == null) || (objectSet.size() <= 0))
			return;
		Object[] objArray = objectSet.toArray();
		for (int i = 0; i < objArray.length; i++) {
			DefaultMutableTreeNode childnode = new DefaultMutableTreeNode(
					new ToStringWrapper((String) objArray[i], objArray[i]));
			treeModel.insertNodeInto(childnode, node, node.getChildCount());
		}
	}
}
