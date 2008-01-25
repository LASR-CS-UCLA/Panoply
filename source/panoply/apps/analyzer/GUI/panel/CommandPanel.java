package panoply.apps.analyzer.GUI.panel;

import java.awt.*;
import javax.swing.*;
import java.awt.event.*;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.Constant;

public class CommandPanel extends JPanel implements ActionListener{
	AnalyzerViewer parentDialog;
	
	JButton traceAllButton = null;
	JButton loadSpecButton = null;
	JButton importLogButton = null;
	JButton switchToArgoButton = null;
	
	static int firstX = 10;
	static int firstY = 20;
	
	static int buttonW = 80;
	static int buttonH = 25;
	
	static int spaceBetweenButton = 30;
	
	public CommandPanel(AnalyzerViewer parentdialog){
		setLayout(null);
		parentDialog = parentdialog;
				
		traceAllButton = new JButton("Trace All");
		traceAllButton.setActionCommand(Constant.TRACE_ALL_EVENT_CMD);
		traceAllButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		traceAllButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		traceAllButton.addActionListener(this);
		traceAllButton.setToolTipText("Click to trace back all events");
		traceAllButton.setBounds(firstX, firstY, buttonW + 20, buttonH);
		add(traceAllButton);
		
		loadSpecButton = new JButton("Load Spec");
		loadSpecButton.setActionCommand(Constant.LOAD_SPEC_CMD);
		loadSpecButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		loadSpecButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		loadSpecButton.addActionListener(this);
		loadSpecButton.setToolTipText("Click to load protocol specifications");
		loadSpecButton.setBounds(traceAllButton.getX() + traceAllButton.getWidth() + spaceBetweenButton, firstY, buttonW + 20, buttonH);
		add(loadSpecButton);
		
		importLogButton = new JButton("Import Log");
		importLogButton.setActionCommand(Constant.IMPORT_LOG_CMD);
		importLogButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		importLogButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		importLogButton.addActionListener(this);
		importLogButton.setToolTipText("Click to add log files");
		importLogButton.setBounds(loadSpecButton.getX() + loadSpecButton.getWidth() + spaceBetweenButton, firstY, buttonW + 20, buttonH);
		add(importLogButton);
		
		switchToArgoButton = new JButton("Argo");
		switchToArgoButton.setActionCommand(Constant.SWITCH_TO_ARGO);
		switchToArgoButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		switchToArgoButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		switchToArgoButton.addActionListener(this);
		switchToArgoButton.setToolTipText("Switch to Argo");
		switchToArgoButton.setBounds(importLogButton.getX() + importLogButton.getWidth() + spaceBetweenButton, firstY, buttonW + 20, buttonH);
		add(switchToArgoButton);
		
	}
	
	/* (non-Javadoc)
	 * @see java.awt.event.ActionListener#actionPerformed(java.awt.event.ActionEvent)
	 */
	public void actionPerformed(ActionEvent e) {
		// TODO Auto-generated method stub
		// set busy cursor
		Cursor oldCursor = getCursor();				
		setCursor(new Cursor(Cursor.WAIT_CURSOR));
		
		if (Constant.TRACE_ALL_EVENT_CMD.equals(e.getActionCommand())){			
			parentDialog.traceAllEvent();
			traceAllButton.setEnabled(false);
		} else if (Constant.LOAD_SPEC_CMD.equals(e.getActionCommand())){
			parentDialog.loadSpecFile();
		} else if (Constant.IMPORT_LOG_CMD.equals(e.getActionCommand())){
			parentDialog.importLog();
		} else if (Constant.SWITCH_TO_ARGO.equals(e.getActionCommand())){
			parentDialog.commandToArgoAppToFront();
		}
		
		// normal cursor
		setCursor(oldCursor);
	}
	
	public void enableTraceAll(){
		traceAllButton.setEnabled(true);
	}
}
