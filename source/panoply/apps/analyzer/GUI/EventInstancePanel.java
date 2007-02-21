package panoply.apps.analyzer.GUI;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.tree.*;
import panoply.apps.analyzer.*;
import java.awt.*;
import java.util.*;
import analyzer.*;
import analyzer.event.*;
import analyzer.utils.ToStringWrapper;


/**
 * @author Nam Nguyen
 * 
 * Display events by log files
 *
 */
public class EventInstancePanel extends JPanel{

	/**
	 * 
	 */
	private static final long serialVersionUID = 6081317478015322106L;
	public static final String EMPTY_EVENT_INSTANCE_ROOT_NODE = "0 event";
	long totalEventNumber = 0;
	long totalFragments = 0;
	JTree eventInstanceTree = null;
	AnalyzerViewer parentDialog = null;		// back pointer to the parent dialog

	public EventInstancePanel(AnalyzerViewer parentdialog) {
		super(new GridLayout(1, 1));
		parentDialog = parentdialog;
		
		eventInstanceTree = new JTree(new DefaultTreeModel(
				new DefaultMutableTreeNode(EMPTY_EVENT_INSTANCE_ROOT_NODE)));
		JScrollPane eventInstanceTreeScrollPane = new JScrollPane(eventInstanceTree,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		add(eventInstanceTreeScrollPane);
		eventInstanceTree.addTreeSelectionListener(new EventInstanceTreeSelectionListener());
	}

	public void updateEventInstanceTree(
			Vector<PanoplyLogDescriptor> logDescriptorList,
			AnalyzerEventMask mask) {
		DefaultTreeModel treeModel = (DefaultTreeModel) eventInstanceTree.getModel();
		DefaultMutableTreeNode topNode;
		// empty map?
		if ((logDescriptorList == null) || (logDescriptorList.size() == 0)) {
			topNode = new DefaultMutableTreeNode(EMPTY_EVENT_INSTANCE_ROOT_NODE);
			treeModel.setRoot(topNode);
			return;
		}
		
		topNode = new DefaultMutableTreeNode();
		treeModel.setRoot(topNode);
		
		totalEventNumber = 0;	// reset the total number of events
		totalFragments = 0;		// reset the total number of fragments
		
		// add each log descriptors
		for (int i = 0; i < logDescriptorList.size(); i++) {
			PanoplyLogDescriptor ld = logDescriptorList.get(i);

			DefaultMutableTreeNode node = new DefaultMutableTreeNode();
			treeModel.insertNodeInto(node, topNode, topNode.getChildCount());
			long eventadded = addLogDescriptor(treeModel, node, ld, mask);
			node.setUserObject(new ToStringWrapper(ld.getVMID() + " ("
					+ ld.getFragmentCount() + " fragments - " 
					+ eventadded + " events)", ld));
			
			totalEventNumber += eventadded;
			totalFragments += ld.getFragmentCount();
		}
		topNode.setUserObject(logDescriptorList.size() + " descriptors - " + totalEventNumber + " event intances)");
		treeModel.reload();
	}

	long addLogDescriptor(DefaultTreeModel treeModel,
			DefaultMutableTreeNode node, 
			PanoplyLogDescriptor ld,
			AnalyzerEventMask mask){
		long totaleventadded = 0;
		for (int i=0; i<ld.getFragmentCount(); i++){
			PanoplyLogFragmentDescriptor lfd = ld.getFragmentAt(i);
			
			DefaultMutableTreeNode childnode = new DefaultMutableTreeNode();
			treeModel.insertNodeInto(childnode, node, node.getChildCount());
			long eventadded = addLogFragment(treeModel, childnode, lfd, mask);
			childnode.setUserObject(new ToStringWrapper(lfd.fileName + " ("
					+ eventadded + " events)", lfd));
			totaleventadded += eventadded;
		}
		return totaleventadded;
	}

	long addLogFragment(DefaultTreeModel treeModel,
			DefaultMutableTreeNode node, 
			PanoplyLogFragmentDescriptor lfd,
			AnalyzerEventMask mask){
		Vector<PanoplyAnalyzerEvent> eventList = (Vector<PanoplyAnalyzerEvent>) lfd.getUserContent();
		long totaleventadded = 0;
		for (int i=0; i<eventList.size(); i++){
			PanoplyAnalyzerEvent event = eventList.get(i);
			if (mask.isMatched(event)) {
				DefaultMutableTreeNode childnode = new DefaultMutableTreeNode(
						new ToStringWrapper(event.getEventType().toString(),
								eventList.get(i)));
				treeModel.insertNodeInto(childnode, node, node.getChildCount());
				totaleventadded++;
			}
		}
		return totaleventadded;
	}
	
	void eventTreeSelectionChanged(TreePath treepath){
		DefaultMutableTreeNode node = (DefaultMutableTreeNode) treepath.getLastPathComponent();
		if (node==null) return;
		if (node.isLeaf()) {
			ToStringWrapper wrapper = (ToStringWrapper) node.getUserObject();
			if (wrapper==null) return;
			AnalyzerEvent anaevent = (AnalyzerEvent) wrapper.getActualObject();
			if (anaevent == null) return;
			parentDialog.printlnStatus(anaevent.toLogString());	
			parentDialog.printlnStatus();		
		}
	}
	
	public class EventInstanceTreeSelectionListener implements TreeSelectionListener{
		public void valueChanged(TreeSelectionEvent e){
			if (e.getSource() == eventInstanceTree) {
				eventTreeSelectionChanged(e.getPath());
			}
		}	// void valueChanged
	}  // public class
}
