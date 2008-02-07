package panoply.apps.analyzer.GUI.panel.treepanel;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.tree.*;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.beans.PropertyChangeListener;

import analyzer.event.*;
import analyzer.utils.ToStringWrapper;


/**
 * @author Nam Nguyen
 * 
 * Base class for EventTreePanel
 *
 */
public class TreePanel extends JPanel implements TreeSelectionListener, KeyListener{
	public static final String EMPTY_EVENT_ROOT_NODE = "0 event";
	protected JTree tree = null;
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
		tree.addKeyListener(this);

	}
	
	public JTree getTree(){
		return tree;
	}
	
	public void expandAll(){		
		int row=0;
		while (row<tree.getRowCount()){
			tree.expandRow(row);
			row++;
		}
		repaint();
	}
	
	public void collapseAll(){		
		int row=tree.getRowCount()-1;
		while (row>=0){
			tree.collapseRow(row);
			row--;
		}
		repaint();
	}

	/* (non-Javadoc)
	 * @see javax.swing.event.TreeSelectionListener#valueChanged(javax.swing.event.TreeSelectionEvent)
	 */
	public void valueChanged(TreeSelectionEvent e) {
		// TODO Auto-generated method stub

		if (e.getSource() == tree) {
			treeSelectionChanged(e.getPath());
		}
	}
	
	/**
	 * @param treepath
	 */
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
				AnalyzerEvent anaevent = (AnalyzerEvent) actualobj;KeyListener
				if (anaevent == null) return;
				if (parentDialog!=null) parentDialog.objectSelected(anaevent);
			}
			*/
		}
	}

	public void keyPressed(KeyEvent e) {
		// TODO Auto-generated method stub
		if (e.getKeyCode()==KeyEvent.VK_F6) expandAll();	
		if (e.getKeyCode()==KeyEvent.VK_F7) collapseAll();		
	}

	public void keyReleased(KeyEvent e) {
		// TODO Auto-generated method stub	
	}

	public void keyTyped(KeyEvent e) {
		// TODO Auto-generated method stub		
	}
}
