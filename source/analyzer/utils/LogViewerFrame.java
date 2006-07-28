package analyzer.utils;

import java.io.File;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.*;
import javax.swing.filechooser.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JFrame;

public class LogViewerFrame extends JFrame {
	/**
	 * 
	 */
	private static final long serialVersionUID = 4372724351576363462L;
	
	static String ModuleName = "LogViewerFrame";
	static String frameName = "Log Viewer";
	
	String logDirName = "";
	File logDirFile;
	
	JTextField logDirTextField;
	
	JButton logDirButton;
	static int logDirButtonX = 10;
	static int logDirButtonY = 10;
	static int logDirButtonW = 150;
	static int logDirButtonH = 25;
	
	JFileChooser logDirFileDialog;
	JList logFileList;
	
	
	public LogViewerFrame(){
		super(frameName);
		setPreferredSize(new Dimension(1250,800));
		// setLayout(new BorderLayout());
		setLayout(null);
		pack();
        setVisible(true);
        
        logDirButton = new JButton("Change Log Dir");
        logDirButton.setBounds(logDirButtonX, logDirButtonY, logDirButtonW, logDirButtonH);
        add(logDirButton);
        
        logDirTextField = new JTextField(logDirName);
        logDirTextField.setBounds(logDirButtonX + logDirButtonW + 10, logDirButtonY, logDirButtonW, logDirButtonH);
        logDirTextField.setEditable(false);
        add(logDirTextField);
        
        logDirFileDialog = new JFileChooser();
        logDirFileDialog.setDialogTitle("Choose directory");
        logDirFileDialog.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        
        logDirButton.addActionListener(new Action());
        
        logFileList = new JList();
        
        JScrollPane logFileScrollPane = new JScrollPane(logFileList);
        logFileScrollPane.setBounds(logDirButtonX, logDirButtonY + logDirButtonH + 100, 400, 600);
        add(logFileScrollPane);
        
        logDirFile = null;
        
        // logDirButton.setPreferredSize(new Dimension(25,25));
        // add(logDirButton, BorderLayout.PAGE_START);
	}
	
	public void setLogDirName(String newLogDirName){
		logDirFile = new File(newLogDirName);
		setLogDirName(logDirFile);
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
		
	}
	
	public void logDirButtonClicked(ActionEvent event){
		// int returnVal = logDirFileDialog.showOpenDialog(this);
		int returnVal = logDirFileDialog.showDialog(this, "Open");
		setLogDirName(logDirFileDialog.getSelectedFile());
	}
	
	class Action implements ActionListener {
		public void actionPerformed(ActionEvent event){
			Object obj = event.getSource();
			if (obj == logDirButton) {
				logDirButtonClicked(event);
			}
		}
	}
}
