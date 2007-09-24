package panoply.apps.analyzer.GUI.panel.tabtree;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.tree.*;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import java.awt.*;

import analyzer.event.*;
import analyzer.utils.ToStringWrapper;


/**
 * @author Nam Nguyen
 * 
 * Base class for EventTreePanel
 *
 */
public class TreePanel extends JPanel implements TreeSelectionListener{
	public static final String EMPTY_EVENT_ROOT_NODE = "0 event";
	JTree tree = null;
	AnalyzerViewer parentDialog = null;		// back pointer to the parent dialog

	public TreePanel(AnalyzerViewer parentdialog, String rootnode) { 
		super(new GridLayout(1, 1));
		parentDialog = parentdialog;
		
		tree = new JTree(new DefaultTreeModel(
				new DefaultMutableTreeNode(rootnode)));
		JScrollPane treeScrollPane = new JScrollPane(tree,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		// treeScrollPane.setSize(width, height);
		add(treeScrollPane);
		tree.addTreeSelectionListener(this);
	}
	
	void treeSelectionChanged(TreePath treepath){
		DefaultMutableTreeNode node = (DefaultMutableTreeNode) treepath.getLastPathComponent();
		if (node==null) return;
		Object userobj = node.getUserObject();
		if ((userobj!=null) && (userobj instanceof ToStringWrapper)) {
			ToStringWrapper wrapper = (ToStringWrapper) userobj;
			if (wrapper==null) return;
			Object actualobj = wrapper.getActualObject();
			if (actualobj!=null) parentDialog.objectSelected(actualobj);
			/*
			if ((actualobj!=null) && (actualobj instanceof AnalyzerEvent)) {
				AnalyzerEvent anaevent = (AnalyzerEvent) actualobj;
				if (anaevent == null) return;
				if (parentDialog!=null) parentDialog.objectSelected(anaevent);
			}
			*/
		}
	}

	public void valueChanged(TreeSelectionEvent e) {
		// TODO Auto-generated method stub

		if (e.getSource() == tree) {
			treeSelectionChanged(e.getPath());
		}
	}
	
	public JTree getTree(){
		return tree;
	}
}
