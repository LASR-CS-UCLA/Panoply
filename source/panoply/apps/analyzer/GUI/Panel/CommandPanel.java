package panoply.apps.analyzer.GUI.Panel;

import java.awt.*;
import javax.swing.*;
import java.awt.event.*;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.Constant;

public class CommandPanel extends JPanel implements ActionListener{
	AnalyzerViewer parentDialog;
	
	JButton traceButton = null;
	JButton traceAllButton = null;
	JButton loadSpecButton = null;
	
	static int firstX = 10;
	static int firstY = 20;
	
	static int buttonW = 80;
	static int buttonH = 25;
	
	static int spaceBetweenButton = 30;
	
	public CommandPanel(AnalyzerViewer parentdialog){
		setLayout(null);
		parentDialog = parentdialog;
		
		traceButton = new JButton("Trace");
		traceButton.setActionCommand(Constant.TRACE_EVENT_CMD);
		traceButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		traceButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		traceButton.addActionListener(this);
		traceButton.setToolTipText("Click to trace back selected events");
		traceButton.setBounds(firstX, firstY, buttonW, buttonH);
		add(traceButton);
		
		traceAllButton = new JButton("Trace All");
		traceAllButton.setActionCommand(Constant.TRACE_ALL_EVENT_CMD);
		traceAllButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		traceAllButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		traceAllButton.addActionListener(this);
		traceAllButton.setToolTipText("Click to trace back all events");
		traceAllButton.setBounds(traceButton.getX() + traceButton.getWidth() + spaceBetweenButton, traceButton.getY(), buttonW + 20, buttonH);
		add(traceAllButton);
		
		loadSpecButton = new JButton("Load Spec");
		loadSpecButton.setActionCommand(Constant.LOAD_SPEC_CMD);
		loadSpecButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		loadSpecButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		loadSpecButton.addActionListener(this);
		loadSpecButton.setToolTipText("Click to load protocol specifications");
		loadSpecButton.setBounds(traceAllButton.getX() + traceAllButton.getWidth() + spaceBetweenButton, traceButton.getY(), buttonW + 20, buttonH);
		add(loadSpecButton);
	}
	
	/* (non-Javadoc)
	 * @see java.awt.event.ActionListener#actionPerformed(java.awt.event.ActionEvent)
	 */
	public void actionPerformed(ActionEvent e) {
		// TODO Auto-generated method stub
		// set busy cursor
		Cursor oldCursor = getCursor();				
		setCursor(new Cursor(Cursor.WAIT_CURSOR));
		
		if (Constant.TRACE_EVENT_CMD.equals(e.getActionCommand())){
			parentDialog.traceEvent(e);
		} else if (Constant.TRACE_ALL_EVENT_CMD.equals(e.getActionCommand())){			
			parentDialog.traceAllEvent();
		} else if (Constant.LOAD_SPEC_CMD.equals(e.getActionCommand())){
			parentDialog.loadSpecFile();
		}
		
		// normal cursor
		setCursor(oldCursor);
	}
}
