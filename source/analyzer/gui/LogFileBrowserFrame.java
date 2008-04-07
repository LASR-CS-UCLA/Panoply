package analyzer.gui;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.io.File;
import java.util.Date;
import java.util.Vector;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;


import analyzer.event.AnalyzerEvent;
import analyzer.gui.panel.treepanel.execution.LogFileInfoPanel;
import analyzer.log.LogDescriptor;
import analyzer.log.LogDescriptorList;
import analyzer.log.LogFragmentDescriptor;
import analyzer.log.io.TraceLogger;
import analyzer.utils.MultiColumnListCellRenderer;
import analyzer.utils.ToStringWrapper;

public class LogFileBrowserFrame extends JFrame implements ItemListener {
	/**
	 * 
	 */
	private static final long serialVersionUID = 4372724351576363462L;
	static String ModuleName = "LogViewerFrame";
	static String frameName = "Log Viewer";
	static int logDirButtonX = 10;
	static int logDirButtonY = 10;
	static int logDirButtonW = 150;
	static int logDirButtonH = 25;

	AnalyzerFrame parentFrame = null;
	
	String logDirName = "";
	File logDirFile;
	JTextField logDirTextField;
	JFileChooser logDirFileDialog;
	JList logFileWrapperList;
	JList logFragmentWrapperList;
	JTextArea logDescriptorTextArea;
	
	String[] buttonTitle = {"Change Dir", 
							"Refresh", 
							"Select All",
							"Add Log", 
							"Add Fragment",
							"Remove",
							"Done Import"
							};
	String[] buttonCommand = {"ChangeLogDirCmd",
								"RefreshLogDirCmd",
								"SelectAllCmd",
								"AddLogFileCmd",
								"AddLogFragCmd",
								"RemoveSelectedLogCmd",
								"DoneImportLogCmd"
							};
	JButton[] button = new JButton[buttonTitle.length];
	
	JCheckBox checkSubDir = null;
	LogDescriptorList logDescriptorList = null;
	LogDescriptorList selectedLogDescriptorList = null;
	LogFileInfoPanel selectedLogPanel = null;

	/**
	 * Constructor
	 */
	public LogFileBrowserFrame(AnalyzerFrame parent) {
		super(frameName);
		parentFrame = parent;
		setPreferredSize(new Dimension(1300, 900));
		// setLayout(new BorderLayout());
		setLayout(null);
		pack();
		setVisible(true);
		// Textfield to display current directory
		logDirTextField = new JTextField(logDirName);
		logDirTextField.setBounds(logDirButtonX, logDirButtonY, 300,
				logDirButtonH);
		logDirTextField.setEditable(false);
		add(logDirTextField);
		// Dialogbox to for user to choose log directory
		logDirFileDialog = new JFileChooser();
		logDirFileDialog.setDialogTitle("Choose directory");
		logDirFileDialog.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
		logDirFile = null;	// to be initialized by caller
		// list of log files in the current log dir
		logFileWrapperList = new JList();
		logFileWrapperList.addListSelectionListener(new LogFileListSelectionListener());
		logFileWrapperList.setCellRenderer(new MultiColumnListCellRenderer(2));
		JScrollPane logFileScrollPane = new JScrollPane(logFileWrapperList,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		logFileScrollPane.setBounds(logDirButtonX, logDirButtonY
				+ logDirButtonH + 40, 600, 200);
		add(logFileScrollPane);
		// list of fragments of the current selected logfile
		logFragmentWrapperList = new JList();
		logFragmentWrapperList.addListSelectionListener(new LogFileListSelectionListener());
		logFragmentWrapperList.setCellRenderer(new MultiColumnListCellRenderer(
				3));
		JScrollPane logFragmentScrollPane = new JScrollPane(
				logFragmentWrapperList,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		logFragmentScrollPane.setBounds(logFileScrollPane.getX(),
				logFileScrollPane.getY() + logFileScrollPane.getHeight() + 30,
				600, 200);
		logFragmentWrapperList.setListData(new Vector(0));
		add(logFragmentScrollPane);
		// description of the log file
		logDescriptorTextArea = new JTextArea();
		logDescriptorTextArea.setBounds(logFragmentScrollPane.getX(),
				logFragmentScrollPane.getY()
						+ logFragmentScrollPane.getHeight() + 10, 600, 200);
		logDescriptorTextArea.setEditable(false);
		logDescriptorTextArea.setName("Description");
		logDescriptorTextArea.setText("");
		add(logDescriptorTextArea);
		
		// Setting up buttons
		Action buttonaction = new Action();
		for (int i=0; i<button.length; i++){
			button[i] = new JButton(buttonTitle[i]);
			button[i].setBounds(logFileScrollPane.getX() + logFileScrollPane.getWidth() + 20, 
					100 + (logDirButtonH + 30)*i,
					logDirButtonW,
					logDirButtonH);
			button[i].setActionCommand(buttonCommand[i]);
			button[i].addActionListener(buttonaction);
			add(button[i]);
		}
		
		checkSubDir = new JCheckBox("Scan sub directory");
		checkSubDir.setSelected(false);
		checkSubDir.setBounds(logFileScrollPane.getX() + logFileScrollPane.getWidth() + 20,
				button[button.length-1].getY() + logDirButtonH + 30,
				logDirButtonW, 
				logDirButtonH);
		add(checkSubDir);
		checkSubDir.addItemListener(this);		// Register a listener for the check boxes.
	
		selectedLogPanel = new LogFileInfoPanel();
		JScrollPane selectedLogTreeScrollPane = new JScrollPane(
				selectedLogPanel, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		selectedLogTreeScrollPane.setBounds(checkSubDir.getX()
				+ checkSubDir.getWidth() + 30, logFileScrollPane.getY(),
				500, 300);
		add(selectedLogTreeScrollPane);
		repaint();
		selectedLogDescriptorList = createNewLogDescriptorList();
	}

	/**
	 * Create a new instance of LogDescriptorList.  Should be
	 * overidden by subclass to create specific instance (such as PanoplyLogDescriptorList) 
	 * @return
	 */
	public LogDescriptorList createNewLogDescriptorList(){
		return new LogDescriptorList();
	}

	public void changeLogDirCommand(ActionEvent event) {
		// int returnVal = logDirFileDialog.showOpenDialog(this);
		logDirFileDialog.setCurrentDirectory(logDirFile);
		int returnVal = logDirFileDialog.showDialog(this, "Open");
		if (returnVal == logDirFileDialog.APPROVE_OPTION) {
			setLogDirName(logDirFileDialog.getSelectedFile(), checkSubDir.isSelected());
		}
	}

	public void setLogDirName(String newLogDirName){
		setLogDirName(new File(newLogDirName), checkSubDir.isSelected());
	}

	public void setLogDirName(String newLogDirName, boolean includesubdir) {
		setLogDirName(new File(newLogDirName), includesubdir);
	}
	
	public void setLogDirName(File newLogDir){
		setLogDirName(newLogDir, checkSubDir.isSelected());
	}

	
	/**
	 * @param newLogDir: the new directory that hold the log files
	 * Updating current log directory and read description of all log files in that directory
	 * and update the list box
	 */
	public void setLogDirName(File newLogDir, boolean includesubdir) {
		// busy cursor
		Cursor oldCursor = getCursor();
		setCursor(new Cursor(Cursor.WAIT_CURSOR));
		
		logDirFile = newLogDir;
		if ((logDirFile == null) || !logDirFile.isDirectory())
			logDirFile = logDirFileDialog.getCurrentDirectory();
		logDirName = logDirFile.getName();
		logDirTextField.setText("Log Directory: " + logDirName);
		updateLogFileList(logDirFile, logFileWrapperList, includesubdir);
		
		setCursor(oldCursor);
	}

	protected void updateLogFileList(File theLogDirFile,
			JList theLogFileWrapperList,
			boolean includesubdir) {
		logDescriptorList = createNewLogDescriptorList();
		if (!TraceLogger.loadAllLogDescriptorInDirectory(
				logDescriptorList, theLogDirFile, true, includesubdir)) logDescriptorList = null;
		updateLogFileList(logDescriptorList, theLogFileWrapperList);
	}

	protected void updateLogFileList(LogDescriptorList ldl,
			JList theLogFileWrapperList) {
		if ((ldl == null) || (ldl.getLogCount() <= 0)) {
			theLogFileWrapperList.setListData(new Vector());
			return;
		}
		Vector<LogDescriptor> origList = ldl.toVector();
		Vector<ToStringWrapper> wrapperList = new Vector<ToStringWrapper>(
				origList.size());
		for (int i = 0; i < ldl.getLogCount(); i++) {
			LogDescriptor ld = origList.get(i); 
			String firstEventTimestamp = "Unknown";
			AnalyzerEvent firstEvent = (AnalyzerEvent) ld.getFirstEntry();
			if (firstEvent != null)
				firstEventTimestamp = (new Date(firstEvent.getTimestamps())).toString();
			ToStringWrapper wrapper = new ToStringWrapper(new String[] {
					firstEventTimestamp, ld.getDisplayTitle() }, ld);
			wrapperList.add(wrapper);
		}
		theLogFileWrapperList.setListData(wrapperList);
	}

	protected void updateLogFileDetail() {
		logDescriptorTextArea.setText("");
		ToStringWrapper wrapper = (ToStringWrapper) logFileWrapperList.getSelectedValue();
		if (wrapper == null)
			return;
		LogDescriptor ld = (LogDescriptor) wrapper.getActualObject();
		if (ld == null)
			return;
		logDescriptorTextArea.append("Total Fragement = "
				+ ld.getFragmentCount() + "\n");
		for (int i = 0; i < ld.getFragmentCount(); i++) {
			LogFragmentDescriptor lfd = ld.getFragmentAt(i);
			logDescriptorTextArea.append("Fragment " + lfd.headerFile.partIndex
					+ ": " + lfd.headerFile.numEntryWrittenBefore + " ("
					+ lfd.startEntryIndex + " to " + lfd.endEntryIndex + ")\n");
		}
	}

	protected void updateLogFragmentList() {
		logFragmentWrapperList.setListData(new Vector());
		ToStringWrapper wrapper = (ToStringWrapper) logFileWrapperList.getSelectedValue();
		if (wrapper == null)
			return;
		LogDescriptor ld = (LogDescriptor) wrapper.getActualObject();
		if ((ld == null) || (ld.getFragmentCount() == 0))
			return;
		Vector<ToStringWrapper> logFragmentDescriptorWrapperList = new Vector<ToStringWrapper>(
				(int) ld.getFragmentCount());
		for (int i = 0; i < ld.getFragmentCount(); i++) {
			LogFragmentDescriptor lfd = ld.getFragmentAt(i);
			String firstEventTimestamp = lfd.getFirstEntryTimestampString();
			if (firstEventTimestamp == null)
				firstEventTimestamp = "Unknown";
			String lastEventTimestamp = lfd.getLastEntryTimestampString();
			if (lastEventTimestamp == null)
				lastEventTimestamp = "Unknown";
			wrapper = new ToStringWrapper(new String[] {
					"Fragment " + lfd.headerFile.partIndex,
					firstEventTimestamp, lastEventTimestamp }, lfd);
			logFragmentDescriptorWrapperList.add(wrapper);
		}
		logFragmentWrapperList.setListData(logFragmentDescriptorWrapperList);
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
	
	public void updateSelectedLogList(LogDescriptorList newldl,
					LogDescriptorList oldldl){
		Vector<LogDescriptor> oldldlvector = oldldl.toVector();
		if ((oldldlvector==null) || (oldldlvector.size()<=0)) return;
		
		for (int i=0; i<oldldlvector.size(); i++){
			LogDescriptor oldld = oldldlvector.get(i);
			if (oldld==null) continue;
			LogDescriptor newld = newldl.findDescriptor(oldld.getID());
			if (newld!=null){
				oldldl.addLogDescriptor(newld);
			} else {
				System.out.println("Warning, can't find the appropriate log descriptor for "+oldld.getID());
			}
		}
	}
	
	public void refreshLogFileCommand(ActionEvent event){
		setLogDirName(logDirFile, checkSubDir.isSelected());
		updateSelectedLogList(logDescriptorList, selectedLogDescriptorList);
		// updateSelectedLogTree(selectedLogDescriptorList, selectedLogTree);
		selectedLogPanel.setLogFileInfoTree((Vector)selectedLogDescriptorList.toVector());
	}
	
	public void selectAllCommand(ActionEvent event){
		if (logFileWrapperList.getModel().getSize()>0){
			logFileWrapperList.setSelectionInterval(0, logFileWrapperList.getModel().getSize()-1);
		}
	}

	public void addLogFileCommand(ActionEvent event) {
		Object[] wrapperArray = logFileWrapperList.getSelectedValues();
		if ((wrapperArray == null) || (wrapperArray.length == 0))
			return;
		for (int i = 0; i < wrapperArray.length; i++) {
			LogDescriptor ld = (LogDescriptor) ((ToStringWrapper) wrapperArray[i]).getActualObject();
			if (ld == null)
				continue;
			selectedLogDescriptorList.addLogDescriptor(ld);
		}
		// updateSelectedLogTree(selectedLogDescriptorList, selectedLogTree);
		selectedLogPanel.setLogFileInfoTree((Vector) selectedLogDescriptorList.toVector());
	}

	public void addLogFragmentCommand(ActionEvent event) {
		Object[] wrapperArray = logFragmentWrapperList.getSelectedValues();
		if ((wrapperArray == null) || (wrapperArray.length == 0))
			return;
		for (int i = 0; i < wrapperArray.length; i++) {
			LogFragmentDescriptor lfd = (LogFragmentDescriptor) ((ToStringWrapper) wrapperArray[i]).getActualObject();
			if (lfd == null)
				continue;
			selectedLogDescriptorList.addFragment(lfd);
		}
		// updateSelectedLogTree(selectedLogDescriptorList, selectedLogTree);
		selectedLogPanel.setLogFileInfoTree((Vector)selectedLogDescriptorList.toVector());
	}

	public void removeSelectedLogCommand(ActionEvent event) {
		TreePath[] treePath = selectedLogPanel.getSelectionPaths();
		if ((treePath == null) || (treePath.length == 0))
			return;
		for (int i = 0; i < treePath.length; i++) {
			DefaultMutableTreeNode node = (DefaultMutableTreeNode) treePath[i].getLastPathComponent();
			if (node.isRoot()) {
				selectedLogDescriptorList.removeAll();
				break;
			}
			if (node.getUserObject() instanceof ToStringWrapper) {
				Object actualObject = ((ToStringWrapper) node.getUserObject()).getActualObject();
				if (actualObject instanceof LogDescriptor) {
					selectedLogDescriptorList.remove((LogDescriptor) actualObject);
				} else if (actualObject instanceof LogFragmentDescriptor) {
					selectedLogDescriptorList.remove((LogFragmentDescriptor) actualObject);
				}
			}
		}
		// updateSelectedLogTree(selectedLogDescriptorList, selectedLogTree);
		selectedLogPanel.setLogFileInfoTree(selectedLogDescriptorList.toVector());
	}

	public void doneImportLogCommand(ActionEvent event) {
		// set busy cursor
		Cursor oldCursor = getCursor();
		setCursor(new Cursor(Cursor.WAIT_CURSOR));
		
		// analyzed them
		/*
		analyzerDialog.setLogDescriptorList(new PanoplyLogDescriptorList());
		analyzerDialog.repaint();
		
		analyzerDialog.setLogDescriptorList(selectedLogDescriptorList);
		// normal cursor
		setCursor(oldCursor);
		analyzerDialog.repaint();
		analyzerDialog.setVisible(true);
		*/
		
		parentFrame.setLogDescriptorList(selectedLogDescriptorList.toVector());
		// parentFrame.repaint();
		this.setVisible(false);
		// System.gc();
	}
	
    public void itemStateChanged(ItemEvent e) {        
        Object source = e.getItemSelectable();

        if (source == checkSubDir) {
        	setLogDirName(logDirFile, (e.getStateChange() == ItemEvent.SELECTED));            	
        } 
    }

	class Action implements ActionListener {
		public void actionPerformed(ActionEvent event) {
			if (buttonCommand[0].equals(event.getActionCommand())) {
				changeLogDirCommand(event);
			} else if (buttonCommand[1].equals(event.getActionCommand())) {
				refreshLogFileCommand(event);
			} else if (buttonCommand[2].equals(event.getActionCommand())) {
				selectAllCommand(event);
			} else if (buttonCommand[3].equals(event.getActionCommand())) {
				addLogFileCommand(event);
			} else if (buttonCommand[4].equals(event.getActionCommand())) {
				addLogFragmentCommand(event);
			} else if (buttonCommand[5].equals(event.getActionCommand())) {
				removeSelectedLogCommand(event);
			} else if (buttonCommand[6].equals(event.getActionCommand())) {
				doneImportLogCommand(event);
			}
		}
	}
	class LogFileListSelectionListener implements ListSelectionListener {
		public void valueChanged(ListSelectionEvent e) {
			if (e.getSource() == logFileWrapperList) {
				updateLogFileDetail();
				updateLogFragmentList();
			} else if (e.getSource() == logFragmentWrapperList) {
				/*
				 * LogFragmentDescriptor lfd = (LogFragmentDescriptor)
				 * logFragmentWrapperList.getSelectedValue(); Cursor oldCursor =
				 * getCursor(); setCursor(new Cursor(Cursor.WAIT_CURSOR));
				 * parseTraceFile(lfd); setCursor(oldCursor);
				 */
			}
		}
	}
}
