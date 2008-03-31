package panoply.apps.analyzer.GUI;

import java.awt.event.*;
import panoply.apps.analyzer.log.PanoplyLogDescriptorList;

import analyzer.gui.LogFileBrowserFrame;
import analyzer.log.LogDescriptorList;

/**
 * @author Nam Nguyen
 * 
 * LogViewerFrame: view log directory
 * 		_ launch AnalyzerViewer for statistical number on selected files/fragments
 *
 */
public class PanoplyLogFileBrowserFrame extends LogFileBrowserFrame implements ItemListener {
	
	/**
	 * Constructor
	 */
	public PanoplyLogFileBrowserFrame(PanoplyAnalyzerFrame parent) {
		super(parent);
	}
	
	/* (non-Javadoc)
	 * @see analyzer.gui.LogFileBrowser#createNewLogDescriptorList()
	 */
	public LogDescriptorList createNewLogDescriptorList(){
		return new PanoplyLogDescriptorList();
	}

	/**
	 * 
	 * Creating a tree representation of the log files in ldl
	 * 
	 * @param ldl: (input) DescriptorList of files 
	 * @param logTree: (output) tree representation of those files
	 */
	/*
	protected static void updateSelectedLogTree(PanoplyLogDescriptorList ldl,
			JTree logTree) {
		DefaultTreeModel treeModel = (DefaultTreeModel) logTree.getModel();
		Vector<PanoplyLogDescriptor> ldv = ldl.toVector();
		DefaultMutableTreeNode topNode;
		if ((ldv == null) || (ldv.size() == 0)) {
			topNode = new DefaultMutableTreeNode(
					Constant.EMPTY_SELECTED_LOG_FILE_ROOT_NODE);
			treeModel.setRoot(topNode);
			return;
		}
		String str = "";
		if (ldv.get(0).getFirstEntry() != null) {
			str = str + (new Date(ldv.get(0).getFirstEntry().getTimestamps()));
		}
		topNode = new DefaultMutableTreeNode(SELECTED_LOG_FILE_ROOT_NODE + " ("
				+ ldv.size() + " logs) " + str);
		treeModel.setRoot(topNode);
		if (ldv != null) {
			for (int i = 0; i < ldv.size(); i++) {
				PanoplyLogDescriptor ld = ldv.get(i);
				DefaultMutableTreeNode node = new DefaultMutableTreeNode(
						new ToStringWrapper(ld.getDisplayTitle() + " ("
								+ ld.getFragmentCount() + " - "
								+ ld.getEntryCount() + ")", ld));
				treeModel.insertNodeInto(node, topNode, topNode.getChildCount());
				for (int j = 0; j < ld.getFragmentCount(); j++) {
					PanoplyLogFragmentDescriptor lfd = ld.getFragmentAt(j);
					DefaultMutableTreeNode childnode = new DefaultMutableTreeNode(
							new ToStringWrapper("Fragment "
									+ lfd.headerFile.partIndex + " ("
									+ lfd.getEntryCount() + ")", lfd));
					treeModel.insertNodeInto(childnode, node,
							node.getChildCount());
				}
			}
		} // if
	}
	*/
}
