package panoply.apps.analyzer.GUI.Panel;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.*;
import analyzer.event.AnalyzerEvent;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.Constant;
import panoply.apps.analyzer.GUI.Panel.EventDetail.ViewEventDetailPanel;

public class SelectedEventPanel extends JPanel implements ActionListener{
	AnalyzerViewer parentDialog;
	AnalyzerEvent selectedAnalyzerEvent = null;
	
	JButton traceButton = null;
	JButton stackTraceButton = null;
	ViewEventDetailPanel viewEventDetailPanel = null;

	public static final String STACK_TRACE_CMD = "StkTraCond";
	
	static int firstX = 10;
	static int firstY = 20;
	
	static int buttonW = 100;
	static int buttonH = 25;
	
	static int spaceBetweenButton = 30;
	static int spaceBetweenLine = 10;
	
	static int secondY = firstY + buttonH + spaceBetweenLine;
	
	public SelectedEventPanel(AnalyzerViewer parentdialog){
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
		
		stackTraceButton = new JButton("Stack Trace");
		stackTraceButton.setActionCommand(STACK_TRACE_CMD);
		stackTraceButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		stackTraceButton.setHorizontalTextPosition(AbstractButton.CENTER);   
		stackTraceButton.setToolTipText("Click to view stack trace of the selected event");
		stackTraceButton.setBounds(traceButton.getX() + traceButton.getWidth() + spaceBetweenButton,
				firstY, buttonW, buttonH); 
		stackTraceButton.addActionListener(this);
		add(stackTraceButton);
		
		viewEventDetailPanel = new ViewEventDetailPanel(parentDialog);
		JScrollPane scrollPane = new JScrollPane(viewEventDetailPanel);
        scrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scrollPane.setBounds(firstX, secondY, 700, 350);
        /*
        scrollPane.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                                BorderFactory.createTitledBorder("View Event Detail"),
                                BorderFactory.createEmptyBorder(5,5,5,5)),
                scrollPane.getBorder()));
                */
		add(scrollPane);
	}

	/**
	 * Update the GUI components to display the newly selected event info
	 * 
	 * @param anaevent:		newly selected event
	 */
	public void newEventSelected(AnalyzerEvent anaevent){
		viewEventDetailPanel.newEventSelected(anaevent);
		selectedAnalyzerEvent = anaevent;
	}

	public void actionPerformed(ActionEvent e) {
		// TODO Auto-generated method stub
		// set busy cursor
		Cursor oldCursor = getCursor();				
		setCursor(new Cursor(Cursor.WAIT_CURSOR));

		if (Constant.TRACE_EVENT_CMD.equals(e.getActionCommand())){
			parentDialog.traceEvent(e);
		} else if (STACK_TRACE_CMD.equals(e.getActionCommand())){
			parentDialog.findStackTraceForSelectedEvent(selectedAnalyzerEvent);
		}
		// normal cursor
		setCursor(oldCursor);
	}
}
