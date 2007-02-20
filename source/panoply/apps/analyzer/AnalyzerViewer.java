package panoply.apps.analyzer;

import java.awt.Dimension;
import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;

/**
 * @author Nam Nguyen
 * 
 * AnalyzerViewer:
 * 		launched by LogViewerFrame 
 * 		view and display statistic numbers of selected log files/fragments
 * 					_ Object types
 * 					_ Event types
 * 
 */
public class AnalyzerViewer extends JDialog {
	PanoplyLogProcessor logProcessor = null;	// main processor, to capture object & event sumary of log files
	private PanoplyLogDescriptorList selectedLogDescriptorList = null;	// description of log/ fragment files anlyzed
	private JTree selectedLogTree = null;		// description of log/ fragment files anlyzed (view box - displayed)
	ObjectTypePanel objectTypePanel = null;		// tab pannel of object view of the analyzed files
	EventTypePanel eventTypePanel = null;		// tab pannel of event type view of the analyzed files
	EventInstancePanel eventInstancePanel = null;	// tab pannel of event view of the analyzed files
	public static int selectedLogTreeScrollPaneX = 20;
	public static int selectedLogTreeScrollPaneY = 20;

	public AnalyzerViewer(Frame owner, boolean modal) {
		super(owner, modal);
		setPreferredSize(new Dimension(1300, 900));
		// setLayout(new BorderLayout());
		setLayout(null);
		pack();
		logProcessor = new PanoplyLogProcessor();
		selectedLogTree = new JTree(new DefaultTreeModel(
				new DefaultMutableTreeNode(
						LogViewerFrame.EMPTY_SELECTED_LOG_FILE_ROOT_NODE)));
		JScrollPane selectedLogTreeScrollPane = new JScrollPane(
				selectedLogTree, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		selectedLogTreeScrollPane.setBounds(selectedLogTreeScrollPaneX,
				selectedLogTreeScrollPaneY, 500, 300);
		add(selectedLogTreeScrollPane);
		JTabbedPane statTabbedPane = new JTabbedPane();
		statTabbedPane.setBounds(selectedLogTreeScrollPane.getX(),
				selectedLogTreeScrollPane.getY()
						+ selectedLogTreeScrollPane.getHeight() + 30, 600, 500);
		add(statTabbedPane);
		objectTypePanel = new ObjectTypePanel();
		statTabbedPane.addTab("Object Type", objectTypePanel);
		eventTypePanel = new EventTypePanel();
		statTabbedPane.addTab("Event Type", eventTypePanel);
		eventInstancePanel = new EventInstancePanel();
		statTabbedPane.addTab("Event Instance", eventInstancePanel);
	}

	/**
	 * @param desList: descriptor of all the fragments to be processed
	 * Get descriptor of all log files/fragments and processed sumary of all the 
	 * log/fragment files: read and sort by object/event views.
	 */
	public void setLogDescriptorList(PanoplyLogDescriptorList desList) {
		selectedLogDescriptorList = desList;
		
		// update the tree listing the log files to be analyzed
		LogViewerFrame.updateSelectedLogTree(desList, selectedLogTree);
		
		logProcessor = new PanoplyLogProcessor();
		// processed the log files in the desList
		updateLogProcessor(desList);
	}

	/**
	 * update the objects and events statistical analysis from files specified in desList
	 * 
	 * @param desList: files to be analyzed
	 */
	public void updateLogProcessor(PanoplyLogDescriptorList desList) {
		logProcessor.add(desList);
		objectTypePanel.updateObjectTypeTree(logProcessor.getObjectTypeMap());
		eventTypePanel.updateEventTypeTree(logProcessor.getEventTypeMap());
		eventInstancePanel.updateEventInstanceTree(logProcessor.getLogDescriptorList());
	}
}
