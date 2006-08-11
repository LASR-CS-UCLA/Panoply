package panoply.apps.analyzer;

import java.awt.Dimension;
import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;

public class AnalyzerViewer extends JDialog{
	private PanoplyLogDescriptorList selectedLogDescriptorList = null;
	private JTree selectedLogTree = null;
	
	public static int selectedLogTreeScrollPaneX = 20;
	public static int selectedLogTreeScrollPaneY = 20;
	
	public AnalyzerViewer(Frame owner, boolean modal){
		super(owner, modal);
		setPreferredSize(new Dimension(1300,900));
		// setLayout(new BorderLayout());
		setLayout(null);
		pack();
        
        selectedLogTree = new JTree(new DefaultTreeModel(new DefaultMutableTreeNode(LogViewerFrame.EMPTY_SELECTED_LOG_FILE_ROOT_NODE)));
        JScrollPane selectedLogTreeScrollPane = new JScrollPane(selectedLogTree, 
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, 
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        selectedLogTreeScrollPane.setBounds(selectedLogTreeScrollPaneX, selectedLogTreeScrollPaneY, 
        		500, 300);
        add(selectedLogTreeScrollPane);
	}
	
	public void setLogDescriptorList(PanoplyLogDescriptorList desList){
		selectedLogDescriptorList = desList;
		LogViewerFrame.updateSelectedLogTree(desList, selectedLogTree);
	}
}
