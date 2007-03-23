package panoply.apps.analyzer.GUI;

import javax.swing.*;
import javax.swing.tree.*;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.util.*;
import java.awt.event.*;

import panoply.apps.analyzer.*;
import analyzer.*;
import analyzer.event.*;
import analyzer.utils.ToStringWrapper;

/**
/**
 * @author Nam Nguyen
 *
 */
public class EventTraceAllPanel extends EventTreePanel{

	/**
	 * 
	 */
	private static final long serialVersionUID = 8230620227442003357L;

	public EventTraceAllPanel(AnalyzerViewer parentdialog) {
		super(parentdialog);
	}    
	
	public void updateEventTree(Vector<PanoplyLogDescriptor> logdescriptorlst){
		DefaultTreeModel treeModel = (DefaultTreeModel) tree.getModel();
		DefaultMutableTreeNode topNode;
		// empty map?
		if ((logdescriptorlst == null) || (logdescriptorlst.size() == 0)) {
			topNode = new DefaultMutableTreeNode(EMPTY_EVENT_ROOT_NODE);
			treeModel.setRoot(topNode);
			return;
		}
		
		topNode = new DefaultMutableTreeNode();
		treeModel.setRoot(topNode);
		
		long totalEventNumber = 0;	// reset the total number of events
		long totalFragments = 0;		// reset the total number of fragments
		
		// add each log descriptors
		for (int i = 0; i < logdescriptorlst.size(); i++) {
			PanoplyLogDescriptor ld = logdescriptorlst.get(i);

			DefaultMutableTreeNode node = new DefaultMutableTreeNode();
			treeModel.insertNodeInto(node, topNode, topNode.getChildCount());
			long eventadded = updateEventTree(treeModel, node, ld);
			node.setUserObject(new ToStringWrapper(ld.getDisplayTitle() + " ("
					+ ld.getFragmentCount() + " fragments - " 
					+ eventadded + " events)", ld));
			
			if (eventadded==0) topNode.remove(node);
			
			totalEventNumber += eventadded;
			totalFragments += ld.getFragmentCount();
		}
		topNode.setUserObject(logdescriptorlst.size() + " descriptors - " + totalEventNumber + " event intances)");
		treeModel.reload();
	}
	
	public long updateEventTree(DefaultTreeModel treemodel, DefaultMutableTreeNode node,
				PanoplyLogDescriptor ld){
		long totaleventadded = 0;
		for (int i=0; i<ld.getFragmentCount(); i++){
			PanoplyLogFragmentDescriptor lfd = ld.getFragmentAt(i);
			
			DefaultMutableTreeNode childnode = new DefaultMutableTreeNode();
			treemodel.insertNodeInto(childnode, node, node.getChildCount());
			long eventadded = updateEventTree(treemodel, childnode, lfd);
			childnode.setUserObject(new ToStringWrapper(lfd.fileName + " ("
					+ eventadded + " events)", lfd));
			
			if (eventadded==0) node.remove(childnode);
			
			totaleventadded += eventadded;
		}
		return totaleventadded;
	}
	
	public long updateEventTree(DefaultTreeModel treemodel, DefaultMutableTreeNode node,
			PanoplyLogFragmentDescriptor lfd){
		
		EnhancedAnalyzerEventList enhancedeventlist = (EnhancedAnalyzerEventList) lfd.getUserContent();
		Vector<AnalyzerEvent> eventList = enhancedeventlist.getEventVector();
		long totaleventadded = 0;
		for (int i=0; i<eventList.size(); i++){
			PanoplyAnalyzerEvent event = (PanoplyAnalyzerEvent) eventList.get(i);
			
			if (event.isContainedPreCond() && !event.isContainedPostCond()){
				DefaultMutableTreeNode childnode = new DefaultMutableTreeNode(
						new ToStringWrapper(event.getEventTitle(),
								event));
				treemodel.insertNodeInto(childnode, node, node.getChildCount());
				totaleventadded++;
			}
		}
		return totaleventadded;		
	}
}
