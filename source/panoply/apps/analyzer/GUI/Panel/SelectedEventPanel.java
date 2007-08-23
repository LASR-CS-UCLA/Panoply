package panoply.apps.analyzer.GUI.Panel;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.*;
import analyzer.event.AnalyzerEvent;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.Constant;
import panoply.apps.analyzer.GUI.Panel.EventDetail.ViewEventDetailPanel;
import panoply.apps.analyzer.PanoplyAnalyzerEvent;

public class SelectedEventPanel extends JPanel implements ActionListener{
	AnalyzerViewer parentDialog;
	AnalyzerEvent selectedAnalyzerEvent = null;
	
	JButton traceBackwardButton = null;
	JButton traceForwardButton = null;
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

		traceBackwardButton = new JButton("Trace Back");
		traceBackwardButton.setActionCommand(Constant.TRACE_EVENT_BACKWARD_CMD);
		traceBackwardButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		traceBackwardButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		traceBackwardButton.addActionListener(this);
		traceBackwardButton.setToolTipText("Click to trace backward the selected events");
		traceBackwardButton.setBounds(firstX, firstY, buttonW, buttonH);
		add(traceBackwardButton);
		
		traceForwardButton = new JButton("Trace Forward");
		traceForwardButton.setActionCommand(Constant.TRACE_EVENT_FORWARD_CMD);
		traceForwardButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		traceForwardButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		traceForwardButton.addActionListener(this);
		traceForwardButton.setToolTipText("Click to trace forward the selected events");
		traceForwardButton.setBounds(traceBackwardButton.getX() + traceBackwardButton.getWidth() + spaceBetweenButton,
				firstY, buttonW, buttonH); 
		add(traceForwardButton);
		
		stackTraceButton = new JButton("Stack Trace");
		stackTraceButton.setActionCommand(STACK_TRACE_CMD);
		stackTraceButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		stackTraceButton.setHorizontalTextPosition(AbstractButton.CENTER);   
		stackTraceButton.setToolTipText("Click to view stack trace of the selected event");
		stackTraceButton.setBounds(traceForwardButton.getX() + traceForwardButton.getWidth() + spaceBetweenButton,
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

		if (Constant.TRACE_EVENT_BACKWARD_CMD.equals(e.getActionCommand())){
			parentDialog.traceEventBackward((PanoplyAnalyzerEvent)selectedAnalyzerEvent);
		} else if (Constant.TRACE_EVENT_FORWARD_CMD.equals(e.getActionCommand())){
			parentDialog.traceEventForward((PanoplyAnalyzerEvent)selectedAnalyzerEvent);
		} else if (STACK_TRACE_CMD.equals(e.getActionCommand())){
			parentDialog.findStackTraceForSelectedEvent(selectedAnalyzerEvent);
		}
		// normal cursor
		setCursor(oldCursor);
	}
}
