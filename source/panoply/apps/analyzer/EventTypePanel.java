package panoply.apps.analyzer;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.tree.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;
import java.util.*;
import analyzer.*;
import analyzer.event.*;
import analyzer.utils.ToStringWrapper;

/**
 * @author Nam Nguyen
 * 
 * Display the events by types (tree form)
 *
 */
public class EventTypePanel extends JPanel {
	/**
	 * 
	 */
	private static final long serialVersionUID = -6140182455881861293L;
	public static final String EMPTY_EVENT_TYPE_ROOT_NODE = "0 event";
	long totalEventNumber = 0;
	JTree eventTypeTree = null;
	AnalyzerViewer parentDialog = null;		// back pointer to the parent dialog

	public EventTypePanel(AnalyzerViewer parentdialog) {
		super(new GridLayout(1, 1));
		parentDialog = parentdialog;
		
		eventTypeTree = new JTree(new DefaultTreeModel(
				new DefaultMutableTreeNode(EMPTY_EVENT_TYPE_ROOT_NODE)));
		JScrollPane eventTypeTreeScrollPane = new JScrollPane(eventTypeTree,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		add(eventTypeTreeScrollPane);
		eventTypeTree.addTreeSelectionListener(new EventTypeTreeSelectionListener());
	}

	public void updateEventTypeTree(
			AnalyzerEventTypeHashMap<Vector<AnalyzerEvent>> eventTypeMap) {
		DefaultTreeModel treeModel = (DefaultTreeModel) eventTypeTree.getModel();
		DefaultMutableTreeNode topNode;
		// empty map?
		if ((eventTypeMap == null) || (eventTypeMap.size() == 0)) {
			topNode = new DefaultMutableTreeNode(EMPTY_EVENT_TYPE_ROOT_NODE);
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
	
	void eventTreeSelectionChanged(TreePath treepath){
		DefaultMutableTreeNode node = (DefaultMutableTreeNode) treepath.getLastPathComponent();
		if (node==null) return;
		if (node.isLeaf()) {
			ToStringWrapper wrapper = (ToStringWrapper) node.getUserObject();
			if (wrapper==null) return;
			AnalyzerEvent anaevent = (AnalyzerEvent) wrapper.getActualObject();
			if (anaevent == null) return;
			if (parentDialog!=null) parentDialog.printlnStatus(anaevent.toLogString());
			parentDialog.printlnStatus();					
		}
	}
	
	public class EventTypeTreeSelectionListener implements TreeSelectionListener{
		public void valueChanged(TreeSelectionEvent e){
			if (e.getSource() == eventTypeTree) {
				eventTreeSelectionChanged(e.getPath());
			}
		}	// void valueChanged
	}  // public class
}
