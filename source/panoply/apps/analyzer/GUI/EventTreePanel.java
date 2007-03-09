package panoply.apps.analyzer.GUI;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;

import analyzer.event.*;
import analyzer.utils.ToStringWrapper;
import panoply.apps.analyzer.*;
import analyzer.log.*;

/**
 * @author Nam Nguyen
 * 
 * Panel to diplay tree of events
 *
 */
public class EventTreePanel extends JPanel implements ActionListener, MouseListener{
	public static final String EMPTY_EVENT_ROOT_NODE = "0 event";
	JTree eventTree = null;
	AnalyzerViewer parentDialog = null;		// back pointer to the parent dialog

	public EventTreePanel(AnalyzerViewer parentdialog) { 
		super(new GridLayout(1, 1));
		parentDialog = parentdialog;
		
		eventTree = new JTree(new DefaultTreeModel(
				new DefaultMutableTreeNode(EMPTY_EVENT_ROOT_NODE)));
		JScrollPane eventTreeScrollPane = new JScrollPane(eventTree,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		eventTreeScrollPane.setSize(parentDialog.getStatTabbedPane().getWidth()-40, parentDialog.getStatTabbedPane().getHeight()-40);
		add(eventTreeScrollPane);
		eventTree.addTreeSelectionListener(new EventTreeSelectionListener());
		eventTree.addMouseListener(this);
	}
	
	void eventTreeSelectionChanged(TreePath treepath){
		DefaultMutableTreeNode node = (DefaultMutableTreeNode) treepath.getLastPathComponent();
		if (node==null) return;
		Object userobj = node.getUserObject();
		if ((userobj!=null) && (userobj instanceof ToStringWrapper)) {
			ToStringWrapper wrapper = (ToStringWrapper) userobj;
			if (wrapper==null) return;
			Object actualobj = wrapper.getActualObject();
			if ((actualobj!=null) && (actualobj instanceof AnalyzerEvent)) {
				AnalyzerEvent anaevent = (AnalyzerEvent) actualobj;
				if (anaevent == null) return;
				if (parentDialog!=null) {
					parentDialog.printStatus("["+anaevent.getEventLongTitle()+"] ");
					parentDialog.printlnStatus(anaevent.toLogString());
				}
				parentDialog.printlnStatus();
			}
		}
	}
	
	
	/* (non-Javadoc)
	 * @see java.awt.event.ActionListener#actionPerformed(java.awt.event.ActionEvent)
	 * 
	 * Command:
	 * 		Trace command
	 */
	public void actionPerformed(ActionEvent e) {
		if ((eventTree==null) || (eventTree.getSelectionPath()==null)) return;
		DefaultMutableTreeNode node = (DefaultMutableTreeNode) eventTree.getSelectionPath().getLastPathComponent();
		if (node==null) return;
		if (node.isLeaf()) {
			ToStringWrapper wrapper = (ToStringWrapper) node.getUserObject();
			if (wrapper==null) return;
			PanoplyAnalyzerEvent anaevent = (PanoplyAnalyzerEvent) wrapper.getActualObject();
			if (anaevent == null) return;
			if (AnalyzerViewer.TRACE_EVENT_CMD.equals(e.getActionCommand())) {
				parentDialog.traceEvent(anaevent);
			}					
		}
	}

	public void mouseClicked(MouseEvent e) {
		// TODO Auto-generated method stub
		if (e.getClickCount()==2) {
			System.out.println("Double click");
			System.out.println(e.getComponent()+ " - " + e.getSource());
		}
	}

	public void mouseEntered(MouseEvent e) {
		// TODO Auto-generated method stub
		
	}

	public void mouseExited(MouseEvent e) {
		// TODO Auto-generated method stub
		
	}

	public void mousePressed(MouseEvent e) {
		// TODO Auto-generated method stub
		
	}

	public void mouseReleased(MouseEvent e) {
		// TODO Auto-generated method stub
		
	}	
	
	public class EventTreeSelectionListener implements TreeSelectionListener{
		public void valueChanged(TreeSelectionEvent e){
			if (e.getSource() == eventTree) {
				eventTreeSelectionChanged(e.getPath());
			}
		}	// void valueChanged
	}  // public class
}
