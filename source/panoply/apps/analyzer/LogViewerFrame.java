package panoply.apps.analyzer;

import java.io.File;
import java.awt.Dimension;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JFrame;
import java.util.*;

import analyzer.trace.*;
import analyzer.utils.*;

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
	
	JList logFileWrapperList;
	PanoplyLogDescriptorList logDescriptorList = null;
	JList logFragmentWrapperList;
	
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
        logFileWrapperList = new JList();
        logFileWrapperList.addListSelectionListener(new LogFileListSelectionListener());
        logFileWrapperList.setCellRenderer(new MultiColumnListCellRenderer(2));
        JScrollPane logFileScrollPane = new JScrollPane(logFileWrapperList, 
        								JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, 
        								JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        logFileScrollPane.setBounds(logDirButtonX, logDirButtonY + logDirButtonH + 100, 600, 200);
        add(logFileScrollPane);
        
        // list of fragments of the current selected logfile
        logFragmentWrapperList = new JList();
        logFragmentWrapperList.addListSelectionListener(new LogFileListSelectionListener());
        logFragmentWrapperList.setCellRenderer(new MultiColumnListCellRenderer(3));
        JScrollPane logFragmentScrollPane = new JScrollPane(logFragmentWrapperList, 
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, 
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        logFragmentScrollPane.setBounds(logFileScrollPane.getX(), 
        		logFileScrollPane.getY()+logFileScrollPane.getHeight()+30,
        		600, 200);
        logFragmentWrapperList.setListData(new Vector(0));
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
		updateLogFileList(logDirFile, logFileWrapperList);
	}
	
	protected void updateLogFileList(File theLogDirFile, JList theLogFileWrapperList){
		logDescriptorList = PanoplyTraceLogger.getAllLogDescriptor(theLogDirFile, true);
		updateLogFileList(logDescriptorList, theLogFileWrapperList);
	}
	
	protected void updateLogFileList(PanoplyLogDescriptorList ldl, JList theLogFileWrapperList){
		if ((ldl==null) || (ldl.getLogCount()<=0)) {
			theLogFileWrapperList.setListData(new Vector());
			return;
		}
		Vector<PanoplyLogDescriptor> origList = ldl.toVector();
		Vector<ToStringWrapper> wrapperList = new Vector<ToStringWrapper>(origList.size());
		for (int i=0; i<ldl.getLogCount(); i++){
			PanoplyLogDescriptor ld = origList.get(i);
			String firstEventTimestamp = "Unknown";
			PanoplyAnalyzerEvent firstEvent = (PanoplyAnalyzerEvent) ld.getFirstEntry();
			if (firstEvent!=null) firstEventTimestamp = (new Date(firstEvent.physicalTimestamp)).toString();
			ToStringWrapper wrapper = new ToStringWrapper(new String[]{
					firstEventTimestamp,
					ld.getVMID()
					},
					ld
				);
			wrapperList.add(wrapper);
		}		
		theLogFileWrapperList.setListData(wrapperList);	
	}
	
	protected void updateLogFileDetail(){
		logDescriptorTextArea.setText("");
		ToStringWrapper wrapper = (ToStringWrapper) logFileWrapperList.getSelectedValue();
		if (wrapper==null) return;
		PanoplyLogDescriptor ld = (PanoplyLogDescriptor) wrapper.getActualObject();		
		if (ld==null) return;
		
		logDescriptorTextArea.append("Total Fragement = "+ld.getFragmentCount()+"\n");
		for (int i=0; i<ld.getFragmentCount(); i++){
			PanoplyLogFragmentDescriptor lfd = ld.getFragmentAt(i);
			logDescriptorTextArea.append("Fragment "+lfd.headerFile.partIndex+": "+lfd.headerFile.numEntryWrittenBefore+" ("+lfd.startEntryIndex+" to "+lfd.endEntryIndex+")\n");
		}
	}
	
	protected void updateLogFragmentList(){
		logFragmentWrapperList.setListData(new Vector());
		ToStringWrapper wrapper = (ToStringWrapper) logFileWrapperList.getSelectedValue();
		if (wrapper==null) return;
		PanoplyLogDescriptor ld = (PanoplyLogDescriptor) wrapper.getActualObject();
		
		if ((ld==null) || (ld.getFragmentCount()==0)) return;
		Vector<ToStringWrapper> logFragmentDescriptorWrapperList= new Vector<ToStringWrapper>((int)ld.getFragmentCount());
		for (int i=0; i<ld.getFragmentCount(); i++){
			PanoplyLogFragmentDescriptor lfd = ld.getFragmentAt(i);
			String firstEventTimestamp = "Unknown";
			String lastEventTimestamp = "Unknown";
			PanoplyAnalyzerEvent firstEvent = (PanoplyAnalyzerEvent) lfd.firstEntry;
			if (firstEvent!=null) firstEventTimestamp = (new Date(firstEvent.physicalTimestamp)).toString();
			PanoplyAnalyzerEvent lastEvent = (PanoplyAnalyzerEvent) lfd.lastEntry;
			if (lastEvent!=null) lastEventTimestamp = (new Date(lastEvent.physicalTimestamp)).toString();
			wrapper = new ToStringWrapper(new String[]{
					"Fragment "+lfd.headerFile.partIndex,
					firstEventTimestamp,
					lastEventTimestamp
					},
					lfd
				);
			logFragmentDescriptorWrapperList.add(wrapper);
		}
		logFragmentWrapperList.setListData(logFragmentDescriptorWrapperList);	
	}
	
	protected void updateSelectedLogTree(PanoplyLogDescriptorList ldl){
		DefaultTreeModel treeModel = (DefaultTreeModel) selectedLogTree.getModel();
		
		DefaultMutableTreeNode topNode = new DefaultMutableTreeNode(SELECTED_LOG_FILE_ROOT_NODE);
		treeModel.setRoot(topNode);		
		
        Vector<PanoplyLogDescriptor> ldv = ldl.toVector();
        if (ldv!=null) {
	        for (int i=0; i<ldv.size();i++){
	        	PanoplyLogDescriptor ld = ldv.get(i);
	        	DefaultMutableTreeNode node = new DefaultMutableTreeNode(new ToStringWrapper(ld.getVMID(), ld));
	        	treeModel.insertNodeInto(node, topNode, topNode.getChildCount());
	        	for (int j=0; j<ld.getFragmentCount();j++){
	        		PanoplyLogFragmentDescriptor lfd = ld.getFragmentAt(j);
	        		DefaultMutableTreeNode childnode = new DefaultMutableTreeNode(new ToStringWrapper("Fragment "+lfd.headerFile.partIndex, lfd));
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
		ToStringWrapper wrapper = (ToStringWrapper) logFileWrapperList.getSelectedValue();
		if (wrapper==null) return;
		PanoplyLogDescriptor ld = (PanoplyLogDescriptor) wrapper.getActualObject();
		if (ld==null) return;
		selectedLogDescriptorList.addLogDescriptor(ld);
		updateSelectedLogTree(selectedLogDescriptorList);
	}
	
	public void addLogFragmentCommand(ActionEvent event){
		ToStringWrapper wrapper = (ToStringWrapper) logFragmentWrapperList.getSelectedValue();
		if (wrapper==null) return;
		PanoplyLogFragmentDescriptor lfd = (PanoplyLogFragmentDescriptor) wrapper.getActualObject();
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
			if (e.getSource()==logFileWrapperList) {
				updateLogFileDetail();
				updateLogFragmentList();
			} else if (e.getSource()==logFragmentWrapperList) {
				/*
				LogFragmentDescriptor lfd = (LogFragmentDescriptor) logFragmentWrapperList.getSelectedValue();
				Cursor oldCursor = getCursor();
				setCursor(new Cursor(Cursor.WAIT_CURSOR));
				parseTraceFile(lfd);
				setCursor(oldCursor);
				*/
			}
		}
	}
}
