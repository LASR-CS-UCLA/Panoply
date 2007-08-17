package panoply.apps.analyzer.GUI.Panel.SearchResult;

import javax.swing.tree.*;
import java.awt.event.*;

import analyzer.utils.ToStringWrapper;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.Constant;

/**
 * @author Nam Nguyen
 * 
 * Panel to diplay tree of events (based class for EventInstancePanel, 
 * EventTracePanel & EventTypePanel  and other
 * tree type panel
 *
 */
public class EventTreePanel extends TreePanel implements ActionListener, MouseListener{
	public static final String EMPTY_EVENT_ROOT_NODE = "0 event";

	public EventTreePanel(AnalyzerViewer parentdialog) { 
		super(parentdialog, EMPTY_EVENT_ROOT_NODE);
		tree.addMouseListener(this);
	}
	
	
	/* (non-Javadoc)
	 * @see java.awt.event.ActionListener#actionPerformed(java.awt.event.ActionEvent)
	 * 
	 * Command:
	 * 		Trace command
	 */
	public void actionPerformed(ActionEvent e) {
		if ((tree==null) || (tree.getSelectionPath()==null)) return;
		DefaultMutableTreeNode node = (DefaultMutableTreeNode) tree.getSelectionPath().getLastPathComponent();
		if (node==null) return;
		if (node.isLeaf()) {
			ToStringWrapper wrapper = (ToStringWrapper) node.getUserObject();
			if (wrapper==null) return;
			PanoplyAnalyzerEvent anaevent = (PanoplyAnalyzerEvent) wrapper.getActualObject();
			if (anaevent == null) return;
			if (Constant.TRACE_EVENT_CMD.equals(e.getActionCommand())) {
				parentDialog.traceEvent(anaevent);
			}					
		}
	}

	public void mouseClicked(MouseEvent e) {
		// TODO Auto-generated method stub
		if (e.getClickCount()==2) {
			// System.out.println("Double click");
			// System.out.println(e.getComponent()+ " - " + e.getSource());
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
}
