package panoply.apps.analyzer;

import java.awt.Dimension;
import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;

public class AnalyzerViewer extends JDialog{
	PanoplyLogProcessor logProcessor = null;
	
	private PanoplyLogDescriptorList selectedLogDescriptorList = null;
	private JTree selectedLogTree = null;
	
	ObjectTypePanel objectTypePanel = null;
	EventTypePanel eventTypePanel = null;
	
	public static int selectedLogTreeScrollPaneX = 20;
	public static int selectedLogTreeScrollPaneY = 20;
	
	public AnalyzerViewer(Frame owner, boolean modal){
		super(owner, modal);
		setPreferredSize(new Dimension(1300,900));
		// setLayout(new BorderLayout());
		setLayout(null);
		pack();
		
		logProcessor = new PanoplyLogProcessor();
        
        selectedLogTree = new JTree(new DefaultTreeModel(new DefaultMutableTreeNode(LogViewerFrame.EMPTY_SELECTED_LOG_FILE_ROOT_NODE)));
        JScrollPane selectedLogTreeScrollPane = new JScrollPane(selectedLogTree, 
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, 
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        selectedLogTreeScrollPane.setBounds(selectedLogTreeScrollPaneX, selectedLogTreeScrollPaneY, 
        		500, 300);
        add(selectedLogTreeScrollPane);
        
        JTabbedPane statTabbedPane = new JTabbedPane();
        statTabbedPane.setBounds(selectedLogTreeScrollPane.getX(), 
        		selectedLogTreeScrollPane.getY()+selectedLogTreeScrollPane.getHeight()+30,
        		1200, 500);
        add(statTabbedPane);
        
        objectTypePanel = new ObjectTypePanel();
        statTabbedPane.addTab("Object Type", objectTypePanel);
        eventTypePanel = new EventTypePanel();
        statTabbedPane.addTab("Event Type", eventTypePanel);
	}
	
	public void setLogDescriptorList(PanoplyLogDescriptorList desList){
		selectedLogDescriptorList = desList;
		LogViewerFrame.updateSelectedLogTree(desList, selectedLogTree);
		logProcessor = new PanoplyLogProcessor();
		updateLogProcessor(desList);
	}
	
	public void updateLogProcessor(PanoplyLogDescriptorList desList){
		logProcessor.add(desList);
		objectTypePanel.updateObjectTypeTree(logProcessor.getObjectTypeMap());
		eventTypePanel.updateEventTypeTree(logProcessor.getEventTypeMap());
	}
}
