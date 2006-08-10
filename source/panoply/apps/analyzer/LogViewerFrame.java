package panoply.apps.analyzer;

import java.io.File;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.*;
import javax.swing.filechooser.*;
import javax.swing.event.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JFrame;
import java.util.*;

import analyzer.trace.*;
import analyzer.utils.MultiColumnListCellRenderer;

public class LogViewerFrame extends JFrame {
	/**
	 * 
	 */
	private static final long serialVersionUID = 4372724351576363462L;
	
	static String CHANGE_LOG_DIR_CMD = "ChangeLogDirCmd";
	static String ADD_LOG_FILE_CMD = "AddLogFileCmd";
	static String ADD_LOG_FRAGMENT_CMD = "AddLogFragCmd";
	static String SELECTED_LOG_FILE_ROOT_NODE = "Selected Log";
	
	static String ModuleName = "LogViewerFrame";
	static String frameName = "Log Viewer";
	
	String logDirName = "";
	File logDirFile;

	JButton logDirButton;
	static int logDirButtonX = 10;
	static int logDirButtonY = 10;
	static int logDirButtonW = 150;
	static int logDirButtonH = 25;
	JTextField logDirTextField;	
	
	JFileChooser logDirFileDialog;
	
	JList logFileList;
	PanoplyLogDescriptorList logDescriptorList = null;
	JList logFragmentList;
	
	JTextArea logDescriptorTextArea;
	
	JButton addLogFileButton, addLogFragmentButton;
	
	PanoplyLogDescriptorList selectedLogDescriptorList = null;
	JTree selectedLogTree = null;
	
	/**
	 * Constructor
	 */
	public LogViewerFrame(){
		super(frameName);
		setPreferredSize(new Dimension(1250,900));
		// setLayout(new BorderLayout());
		setLayout(null);
		pack();
        setVisible(true);
        
        // Button for Change directory
        logDirButton = new JButton("Change Log Dir");
        logDirButton.setBounds(logDirButtonX, logDirButtonY, logDirButtonW, logDirButtonH);
        logDirButton.setActionCommand(CHANGE_LOG_DIR_CMD);
        logDirButton.addActionListener(new Action());
        add(logDirButton);
        
        // Textfield to display current directory
        logDirTextField = new JTextField(logDirName);
        logDirTextField.setBounds(logDirButtonX + logDirButtonW + 10, logDirButtonY, logDirButtonW, logDirButtonH);
        logDirTextField.setEditable(false);
        add(logDirTextField);
        
        // Dialogbox to for user to choose log directory
        logDirFileDialog = new JFileChooser();
        logDirFileDialog.setDialogTitle("Choose directory");
        logDirFileDialog.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);        
        logDirFile = null;
        
        // list of log files in the current log dir
        logFileList = new JList();
        logFileList.addListSelectionListener(new LogFileListSelectionListener());
        logFileList.setCellRenderer(new LogViewerCellMultiListRenderer(2));
        JScrollPane logFileScrollPane = new JScrollPane(logFileList, 
        								JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, 
        								JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        logFileScrollPane.setBounds(logDirButtonX, logDirButtonY + logDirButtonH + 100, 600, 200);
        add(logFileScrollPane);
        
        // list of fragments of the current selected logfile
        logFragmentList = new JList();
        logFragmentList.addListSelectionListener(new LogFileListSelectionListener());
        logFragmentList.setCellRenderer(new LogViewerCellMultiListRenderer(3));
        JScrollPane logFragmentScrollPane = new JScrollPane(logFragmentList, 
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, 
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        logFragmentScrollPane.setBounds(logFileScrollPane.getX(), 
        		logFileScrollPane.getY()+logFileScrollPane.getHeight()+30,
        		600, 200);
        logFragmentList.setListData(new Vector(0));
        add(logFragmentScrollPane);
        
        // description of the log file
        logDescriptorTextArea = new JTextArea();
        logDescriptorTextArea.setBounds(logFragmentScrollPane.getX(), 
        		logFragmentScrollPane.getY()+logFragmentScrollPane.getHeight()+10, 600, 200);
        logDescriptorTextArea.setEditable(false);
        logDescriptorTextArea.setName("Description");
        logDescriptorTextArea.setText("");        
        add(logDescriptorTextArea);
        
        // Button for adding log
        addLogFileButton = new JButton("Add Log");
        addLogFileButton.setBounds(logFileScrollPane.getX()+logFileScrollPane.getWidth()+20,
        		200, logDirButtonW, logDirButtonH);
        addLogFileButton.setActionCommand(ADD_LOG_FILE_CMD);
        addLogFileButton.addActionListener(new Action());
        add(addLogFileButton);
        
        addLogFragmentButton = new JButton("Add Fragment");
        addLogFragmentButton.setBounds(addLogFileButton.getX(),
        		addLogFileButton.getY()+addLogFileButton.getHeight()+30, logDirButtonW, logDirButtonH);
        addLogFragmentButton.setActionCommand(ADD_LOG_FRAGMENT_CMD);
        addLogFragmentButton.addActionListener(new Action());
        add(addLogFragmentButton);
        
        selectedLogTree = new JTree(new DefaultTreeModel(new DefaultMutableTreeNode(SELECTED_LOG_FILE_ROOT_NODE)));
        JScrollPane selectedLogTreeScrollPane = new JScrollPane(selectedLogTree, 
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, 
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        selectedLogTreeScrollPane.setBounds(addLogFileButton.getX()+addLogFileButton.getWidth()+30, 
        		logFileScrollPane.getY(), 400, 300);
        add(selectedLogTreeScrollPane);
        
        selectedLogDescriptorList = new PanoplyLogDescriptorList();
        
        repaint();
        
	}
	
	public void changeLogDirCommand(ActionEvent event){
		// int returnVal = logDirFileDialog.showOpenDialog(this);
		logDirFileDialog.setCurrentDirectory(logDirFile);
		int returnVal = logDirFileDialog.showDialog(this, "Open");
		if (returnVal == logDirFileDialog.APPROVE_OPTION) {
			setLogDirName(logDirFileDialog.getSelectedFile());
		}
	}
	
	public void setLogDirName(String newLogDirName){
		Cursor oldCursor = getCursor();
		setCursor(new Cursor(Cursor.WAIT_CURSOR));
		setLogDirName(new File(newLogDirName));
		setCursor(oldCursor);
	}
	
	public void setLogDirName(File newLogDir){
		logDirFile = newLogDir;
		if ((logDirFile==null) || !logDirFile.isDirectory()) 
			logDirFile = logDirFileDialog.getCurrentDirectory();
		
		logDirName = logDirFile.getName();
		logDirTextField.setText(logDirName);
		updateLogFileList(logDirFile, logFileList);
	}
	
	protected void updateLogFileList(File theLogDirFile, JList theLogFileList){
		logDescriptorList = PanoplyTraceLogger.getAllLogDescriptor(theLogDirFile, true);
		updateLogFileList(logDescriptorList, theLogFileList);
	}
	
	protected void updateLogFileList(PanoplyLogDescriptorList ldl, JList theLogFileList){
		if ((ldl==null) || (ldl.getLogCount()<=0)) {
			theLogFileList.setListData(new Vector());
			return;
		}
		theLogFileList.setListData(ldl.toVector());
	}
	
	protected void updateLogFileDetail(){
		PanoplyLogDescriptor ld = (PanoplyLogDescriptor) logFileList.getSelectedValue();
		logDescriptorTextArea.setText(null);
		
		if (ld==null) return;
		
		logDescriptorTextArea.append("Total Fragement = "+ld.getFragmentCount()+"\n");
		for (int i=0; i<ld.getFragmentCount(); i++){
			PanoplyLogFragmentDescriptor lfd = ld.getFragmentAt(i);
			logDescriptorTextArea.append("Fragment "+lfd.headerFile.partIndex+": "+lfd.headerFile.numEntryWrittenBefore+" ("+lfd.startEntryIndex+" to "+lfd.endEntryIndex+")\n");
		}
	}
	
	protected void updateLogFragmentList(){
		PanoplyLogDescriptor ld = (PanoplyLogDescriptor) logFileList.getSelectedValue();
		logFragmentList.setListData(new Vector());
		
		if (ld==null) return;
		logFragmentList.setListData(ld.logFragmentDescriptorList);		
	}
	
	protected void updateSelectedLogTree(PanoplyLogDescriptorList ldl){
		DefaultTreeModel treeModel = (DefaultTreeModel) selectedLogTree.getModel();
		
		DefaultMutableTreeNode topNode = new DefaultMutableTreeNode(SELECTED_LOG_FILE_ROOT_NODE);
		treeModel.setRoot(topNode);		
		
        Vector<PanoplyLogDescriptor> ldv = ldl.toVector();
        if (ldv!=null) {
	        for (int i=0; i<ldv.size();i++){
	        	PanoplyLogDescriptor ld = ldv.get(i);
	        	DefaultMutableTreeNode node = new DefaultMutableTreeNode(ld.getVMID());
	        	treeModel.insertNodeInto(node, topNode, topNode.getChildCount());
	        	for (int j=0; j<ld.getFragmentCount();j++){
	        		PanoplyLogFragmentDescriptor lfd = ld.getFragmentAt(j);
	        		DefaultMutableTreeNode childnode = new DefaultMutableTreeNode("Fragment "+lfd.headerFile.partIndex);
	        		treeModel.insertNodeInto(childnode, node, node.getChildCount());
	        	}
	        }
        }	// if
	}
	
	protected void parseTraceFile(LogFragmentDescriptor lfd){
		if (lfd==null) return;
		Log log = new Log();
		File logFile = TraceLogger.getFile2Read(lfd.dirName, lfd.fileName, false);
		if (logFile==null) return;
		PanoplyLogFragmentContent lfc = new PanoplyLogFragmentContent();
		if (!PanoplyTraceLogger.parseFile(logFile, 0, log, lfc, -1)) {
			System.out.println("Parsing error");
		} else {
			log.print();
		}		
	}
	
	public void addLogFileCommand(ActionEvent event){
		PanoplyLogDescriptor ld = (PanoplyLogDescriptor) logFileList.getSelectedValue();
		if (ld==null) return;
		selectedLogDescriptorList.addLogDescriptor(ld);
		updateSelectedLogTree(selectedLogDescriptorList);
	}
	
	public void addLogFragmentCommand(ActionEvent event){
		PanoplyLogFragmentDescriptor lfd = (PanoplyLogFragmentDescriptor) logFragmentList.getSelectedValue();
		if (lfd==null) return;
		selectedLogDescriptorList.addFragment(lfd);
		updateSelectedLogTree(selectedLogDescriptorList);
	}
	
	class Action implements ActionListener {
		public void actionPerformed(ActionEvent event){
			if (CHANGE_LOG_DIR_CMD.equals(event.getActionCommand())) {
				changeLogDirCommand(event);
			} else if (ADD_LOG_FILE_CMD.equals(event.getActionCommand())){
				addLogFileCommand(event);
			} else if (ADD_LOG_FRAGMENT_CMD.equals(event.getActionCommand())){
				addLogFragmentCommand(event);
			}
		}
	}
	
	class LogFileListSelectionListener implements ListSelectionListener {
		public void valueChanged(ListSelectionEvent e){
			if (e.getSource()==logFileList) {
				updateLogFileDetail();
				updateLogFragmentList();
			} else if (e.getSource()==logFragmentList) {
				LogFragmentDescriptor lfd = (LogFragmentDescriptor) logFragmentList.getSelectedValue();
				Cursor oldCursor = getCursor();
				setCursor(new Cursor(Cursor.WAIT_CURSOR));
				parseTraceFile(lfd);
				setCursor(oldCursor);
			}
		}
	}
	
	class CellListRenderer extends JLabel implements ListCellRenderer{
		public Component getListCellRendererComponent(
				JList list,
				Object value,
				int index,
				boolean isSelected,
				boolean cellHasFocus)
		{
			if (value instanceof PanoplyLogFragmentDescriptor) {
				PanoplyLogFragmentDescriptor lfd = (PanoplyLogFragmentDescriptor) value;
				setText("Fragment "+lfd.headerFile.partIndex);
			} else if (value instanceof PanoplyLogDescriptor){
				PanoplyLogDescriptor ld = (PanoplyLogDescriptor) value;
				setText(ld.getVMID());				
			} else {
				setText(value.toString());
			}
			
			if (isSelected){
				setBackground(list.getSelectionBackground());
				setForeground(list.getSelectionForeground());
			} else {
				setBackground(list.getBackground());
				setForeground(list.getForeground());
			}
			setEnabled(list.isEnabled());
			setFont(list.getFont());
			setOpaque(true);
			return this;
		}
	}
	
	class LogViewerCellMultiListRenderer extends MultiColumnListCellRenderer {
		public LogViewerCellMultiListRenderer(int numColumn){
			super(numColumn);
		}
		
		public Component getListCellRendererComponent(
				JList list,
				Object value,
				int index,
				boolean isSelected,
				boolean cellHasFocus){
			if (value instanceof PanoplyLogDescriptor){
				PanoplyLogDescriptor ld = (PanoplyLogDescriptor) value;
				PanoplyAnalyzerEvent firstEvent = (PanoplyAnalyzerEvent) ld.getFirstEntry();
				if (firstEvent!=null) getColumnLabel(0).setText((new Date(firstEvent.physicalTimestamp)).toString());
				getColumnLabel(1).setText(ld.getVMID());				
			} else if (value instanceof PanoplyLogFragmentDescriptor) {
				PanoplyLogFragmentDescriptor lfd = (PanoplyLogFragmentDescriptor) value;
				getColumnLabel(0).setText("Fragment "+lfd.headerFile.partIndex);
				PanoplyAnalyzerEvent firstEvent = (PanoplyAnalyzerEvent) lfd.firstEntry;
				if (firstEvent!=null) getColumnLabel(1).setText((new Date(firstEvent.physicalTimestamp)).toString());
				// System.out.println(firstEvent.physicalTimestamp);
				PanoplyAnalyzerEvent lastEvent = (PanoplyAnalyzerEvent) lfd.lastEntry;
				if (lastEvent!=null) getColumnLabel(2).setText((new Date(lastEvent.physicalTimestamp)).toString());
				// System.out.println(lastEvent.physicalTimestamp);
			} 
			super.drawCell(list, isSelected);
			return this;
		}
	}
}
