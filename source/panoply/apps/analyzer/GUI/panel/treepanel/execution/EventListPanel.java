package panoply.apps.analyzer.GUI.panel.treepanel.execution;

import javax.swing.tree.*;
import java.util.*;

import analyzer.event.*;
import analyzer.utils.ToStringWrapper;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.treepanel.TreePanel;
import panoply.apps.analyzer.log.PanoplyLogDescriptor;
import panoply.apps.analyzer.log.PanoplyLogFragmentDescriptor;
import panoply.apps.analyzer.log.processor.PanoplyLogProcessor;


/**
 * @author Nam Nguyen
 * 
 * Display events by log files (display result of searching)
 *
 */
public class EventListPanel extends TreePanel{

	/**
	 * 
	 */
	private static final long serialVersionUID = 6081317478015322106L;
	
	long totalEventNumber = 0;
	long totalFragments = 0;

	public EventListPanel(AnalyzerViewer parentdialog) {
		super(parentdialog, EMPTY_EVENT_ROOT_NODE);
	}

	/**
	 * Find all events matched the mask and update the Tree to contain those
	 * (old events contained in the tree are removed)
	 * 
	 * @param logDescriptorList:		events list
	 * @param mask				:		Mask to match the event
	 */
	public void updateEventInstanceTree(
			Vector<PanoplyLogDescriptor> logDescriptorList,
			AnalyzerEventMask mask,
			int sortOption) {
		DefaultTreeModel treeModel = (DefaultTreeModel) getTree().getModel();
		DefaultMutableTreeNode topNode;
		// empty map?
		if ((logDescriptorList == null) || (logDescriptorList.size() == 0)) {
			topNode = new DefaultMutableTreeNode(EMPTY_EVENT_ROOT_NODE);
			treeModel.setRoot(topNode);
			return;
		}
		
		switch (sortOption){
		case AnalyzerEventMask.SORT_OPTION_DES: 
			updateEventInstanceTreeByDescriptor(logDescriptorList, mask);
			break;
		case AnalyzerEventMask.SORT_OPTION_PRECOND_LEN:
		case AnalyzerEventMask.SORT_OPTION_POSTCOND_LEN:
			updateEventInstanceTreeByCausalLength(logDescriptorList, mask, sortOption);
			break;
		}
	}
	
	/**
	 * Update the Panel to display all events match the mask and
	 * sort
	 * 
	 * @param logDescriptorList:	not null and size > 0
	 * @param mask:					the mask
	 * @param sortOption:			option to sort
	 */
	protected void updateEventInstanceTreeByCausalLength(
			Vector<PanoplyLogDescriptor> logDescriptorList,
			AnalyzerEventMask mask,
			int sortOption){
		Vector<AnalyzerEvent> matchedEventList = PanoplyLogProcessor.findEvent(
				logDescriptorList, mask, sortOption);
		
		updateEventInstanceTreeByEventList(matchedEventList);	
	}
	
	/**
	 * Update the Panel to display all events from an eventList
	 * 
	 * @param eventList:	list of all event to be displayed
	 * 
	 */
	public void updateEventInstanceTreeByEventList(Vector<AnalyzerEvent> eventList){
		DefaultTreeModel treeModel = (DefaultTreeModel) getTree().getModel();
		DefaultMutableTreeNode topNode;
		
		if (eventList==null){
			topNode = new DefaultMutableTreeNode(EMPTY_EVENT_ROOT_NODE);
			treeModel.setRoot(topNode);
			return;
		}
		
		topNode = new DefaultMutableTreeNode(eventList.size() + " events");
		treeModel.setRoot(topNode);
		
		// add each event
		for (int i = 0; i<eventList.size(); i++) {
			AnalyzerEvent event = eventList.get(i);
			DefaultMutableTreeNode childnode = new DefaultMutableTreeNode(
					new ToStringWrapper(event.getEventTitle(),event));
			treeModel.insertNodeInto(childnode, topNode, topNode.getChildCount());			
		}
		treeModel.reload();
	}
	
	
	
	/**
	 * Update the Panel to display all events match the mask and
	 * sort by log descriptor
	 * 
	 * @param logDescriptorList:	not null and size > 0
	 * @param mask				:	the mask
	 */
	protected void updateEventInstanceTreeByDescriptor(
			Vector<PanoplyLogDescriptor> logDescriptorList,
			AnalyzerEventMask mask){
		DefaultTreeModel treeModel = (DefaultTreeModel) getTree().getModel();
		DefaultMutableTreeNode topNode;
		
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
			node.setUserObject(new ToStringWrapper(ld.getDisplayTitle() + " ("
					+ ld.getFragmentCount() + " fragments - " 
					+ eventadded + " events)", ld));
			
			if (eventadded==0) topNode.remove(node);
			
			totalEventNumber += eventadded;
			totalFragments += ld.getFragmentCount();
		}
		topNode.setUserObject(logDescriptorList.size() + " descriptors - " + totalEventNumber + " event intances)");
		treeModel.reload();
	}

	/**
	 * Add all event of a descriptor (from a VMID) (that matchs the mask) 
	 * into the tree under a node
	 * 
	 * @param treeModel
	 * @param node		: parent node
	 * @param ld		: log descriptor
	 * @param mask		: which type of events to add
	 * @return			: the number of events added
	 * 
	 */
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
			
			if (eventadded==0) node.remove(childnode);
			
			totaleventadded += eventadded;
		}
		return totaleventadded;
	}

	/**
	 * Add all events inside a fragment (that matchs the mask) 
	 * into a tree under a node
	 * 
	 * @param treeModel
	 * @param node			: parent node
	 * @param lfd			: log fragment descriptor
	 * @param mask			: which type of events to add
	 * @return				: the number of events added
	 * 
	 */
	long addLogFragment(DefaultTreeModel treeModel,
			DefaultMutableTreeNode node, 
			PanoplyLogFragmentDescriptor lfd,
			AnalyzerEventMask mask){
		EnhancedAnalyzerEventList enhancedeventlist = (EnhancedAnalyzerEventList) lfd.getUserContent();
		Vector<AnalyzerEvent> eventList = enhancedeventlist.getEventVector();
		long totaleventadded = 0;
		for (int i=0; i<eventList.size(); i++){
			AnalyzerEvent event = eventList.get(i);
			if (mask.isMatched(event)) {
				DefaultMutableTreeNode childnode = new DefaultMutableTreeNode(
						new ToStringWrapper(event.getEventTitle(),event));
				treeModel.insertNodeInto(childnode, node, node.getChildCount());
				totaleventadded++;
			}
		}
		return totaleventadded;
	}
}
