package analyzer.gui.panel.treepanel.execution;

import java.util.Date;
import java.util.Vector;

import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;

import analyzer.gui.panel.treepanel.TreePanel;
import analyzer.log.LogDescriptor;
import analyzer.log.LogFragmentDescriptor;
import analyzer.utils.ToStringWrapper;

public class LogFileInfoPanel extends TreePanel {
	/**
	 * 
	 */
	private static final long serialVersionUID = 1404591094338254291L;
	static public final String ROOT_NODE = "Selected Log";
	static public final String EMPTY_ROOT_NODE = "Selected Log (Empty)";

	public LogFileInfoPanel() {
		super(EMPTY_ROOT_NODE);
	}

	/**
	 * 
	 * Creating a tree representation of the log files in ldl
	 * 
	 * @param ldl: (input) DescriptorList of files 
	 * @param logTree: (output) tree representation of those files
	 */
	public void setLogFileInfoTree(Vector<LogDescriptor> ldv) {
		DefaultTreeModel treeModel = (DefaultTreeModel) getTree().getModel();
		DefaultMutableTreeNode topNode;
		if ((ldv == null) || (ldv.size() == 0)) {
			topNode = new DefaultMutableTreeNode(EMPTY_ROOT_NODE);
			treeModel.setRoot(topNode);
			return;
		}
		String str = "";
		if (ldv.get(0).getFirstEntry() != null) {
			str = str + (new Date(ldv.get(0).getFirstEntry().getTimestamps()));
		}
		topNode = new DefaultMutableTreeNode(ROOT_NODE + " ("
				+ ldv.size() + " logs) " + str);
		treeModel.setRoot(topNode);
		if (ldv != null) {
			for (int i = 0; i < ldv.size(); i++) {
				LogDescriptor ld = ldv.get(i);
				DefaultMutableTreeNode node = new DefaultMutableTreeNode(
						new ToStringWrapper(ld.getDisplayTitle() + " ("
								+ ld.getFragmentCount() + " - "
								+ ld.getEntryCount() + ")", ld));
				treeModel.insertNodeInto(node, topNode, topNode.getChildCount());
				for (int j = 0; j < ld.getFragmentCount(); j++) {
					LogFragmentDescriptor lfd = ld.getFragmentAt(j);
					DefaultMutableTreeNode childnode = new DefaultMutableTreeNode(
							new ToStringWrapper("Fragment "
									+ lfd.headerFile.partIndex + " ("
									+ lfd.getEntryCount() + ")", lfd));
					treeModel.insertNodeInto(childnode, node,
							node.getChildCount());
				}
			}
		} // if
		treeModel.reload();
	}
}
