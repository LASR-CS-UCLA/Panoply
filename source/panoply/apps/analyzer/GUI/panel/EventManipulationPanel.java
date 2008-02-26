package panoply.apps.analyzer.GUI.panel;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.*;
import analyzer.event.AnalyzerEvent;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.Constant;
import panoply.apps.analyzer.GUI.panel.eventdetail.ViewEventDetailPanel;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;

import org.omg.uml.behavioralelements.statemachines.*;

public class EventManipulationPanel extends JPanel implements ActionListener{
	AnalyzerViewer parentDialog;
	AnalyzerEvent selectedAnalyzerEvent = null;
	
	JButton traceButton = null;
	JButton viewEventConditionHierachyButton = null;
	JButton stackTraceButton = null;
	JButton prototypeButton = null;
	
	JComboBox directionComboBox = null;
	JComboBox traceComboBox = null;
	
	ViewEventDetailPanel viewEventDetailPanel = null;

	public static final String STACK_TRACE_CMD = "StkTraCondCmd";
	public static final String PROTOTYPE_CMD = "ProtoCmd";
	// public static final String DIRECTION_CMD = "DIRCMD";
	
	public static final String[] DIRECTION_COMBO_STRING = {"Backward", "Forward"};
	public static final int DIRECTION_COMBO_BACKWARD = 0;
	public static final int DIRECTION_COMBO_FORWARD = 1;
	
	public static final String[] TRACE_COMBO_STRING = {"All level", "1-level"};
	public static final int TRACE_COMBO_ALL_LEVEL= 0;
	public static final int TRACE_COMBO_1_LEVEL = 1;
	
	static int firstX = 10;
	static int firstY = 20;
	
	static int buttonW = 100;
	static int buttonH = 25;
	
	static int spaceBetweenButton = 30;
	static int spaceBetweenLine = 10;
	
	static int secondY = firstY + buttonH + spaceBetweenLine;
	static int viewEventDetailPanelWidth = 680;
	
	public EventManipulationPanel(AnalyzerViewer parentdialog){
		setLayout(null);
		parentDialog = parentdialog;

		traceButton = new JButton("Trace Event");
		traceButton.setActionCommand(Constant.TRACE_EVENT_CMD);
		traceButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		traceButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		traceButton.addActionListener(this);
		traceButton.setToolTipText("Click to trace backward the selected events");
		traceButton.setBounds(firstX, firstY, buttonW, buttonH);
		add(traceButton);
		
		viewEventConditionHierachyButton = new JButton("View Hierachy");
		viewEventConditionHierachyButton.setActionCommand(Constant.VIEW_EVENT_COND_HIERACHY_CMD);
		viewEventConditionHierachyButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		viewEventConditionHierachyButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		viewEventConditionHierachyButton.addActionListener(this);
		viewEventConditionHierachyButton.setToolTipText("Click to trace forward the selected events");
		viewEventConditionHierachyButton.setBounds(traceButton.getX() + traceButton.getWidth() + spaceBetweenButton,
				firstY, buttonW, buttonH); 
		add(viewEventConditionHierachyButton);
		
		stackTraceButton = new JButton("Stack Trace");
		stackTraceButton.setActionCommand(STACK_TRACE_CMD);
		stackTraceButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		stackTraceButton.setHorizontalTextPosition(AbstractButton.CENTER);   
		stackTraceButton.setToolTipText("Click to view stack trace of the selected event");
		stackTraceButton.setBounds(viewEventConditionHierachyButton.getX() + viewEventConditionHierachyButton.getWidth() + spaceBetweenButton,
				firstY, buttonW, buttonH); 
		stackTraceButton.addActionListener(this);
		add(stackTraceButton);
		
		directionComboBox = new JComboBox(DIRECTION_COMBO_STRING);
		// directionComboBox.setActionCommand(DIRECTION_CMD);
		directionComboBox.setSelectedIndex(DIRECTION_COMBO_BACKWARD);
		directionComboBox.addActionListener(this);
		directionComboBox.setBounds(stackTraceButton.getX() + stackTraceButton.getWidth() + 5, 
				firstY, buttonW, buttonH);
		add(directionComboBox);
		
		traceComboBox = new JComboBox(TRACE_COMBO_STRING);
		// traceComboBox.setActionCommand(DIRECTION_CMD);
		traceComboBox.setSelectedIndex(TRACE_COMBO_ALL_LEVEL);
		traceComboBox.addActionListener(this);
		traceComboBox.setBounds(directionComboBox.getX() + directionComboBox.getWidth() + 5, 
				firstY, buttonW, buttonH);
		add(traceComboBox);
		
		prototypeButton = new JButton("Prototype");
		prototypeButton.setActionCommand(PROTOTYPE_CMD);
		prototypeButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		prototypeButton.setHorizontalTextPosition(AbstractButton.CENTER);   
		prototypeButton.setToolTipText("Click to view prototype event that matches selected event");
		prototypeButton.setBounds(traceComboBox.getX() + traceComboBox.getWidth() + spaceBetweenButton,
				firstY, buttonW, buttonH); 
		prototypeButton.addActionListener(this);
		add(prototypeButton);
		
		viewEventDetailPanel = new ViewEventDetailPanel(parentDialog);
		viewEventDetailPanel.setBounds(firstX, secondY, 650, 350);
		viewEventDetailPanel.setSize(viewEventDetailPanelWidth, 
				viewEventDetailPanel.getPreferredSize().height);
		add(viewEventDetailPanel);

        setPreferredSize(new Dimension(viewEventDetailPanel.getX()+viewEventDetailPanel.getWidth()+5,
        		viewEventDetailPanel.getY()+viewEventDetailPanel.getHeight()+5));
        
		/*
		JScrollPane scrollPane = new JScrollPane(viewEventDetailPanel);
        scrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scrollPane.setBounds(firstX, secondY, 700, 350);
        
        scrollPane.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                                BorderFactory.createTitledBorder("View Event Detail"),
                                BorderFactory.createEmptyBorder(5,5,5,5)),
                scrollPane.getBorder()));
                */
		// add(scrollPane);
		enableEventButton(false);        
	}
	
	public ViewEventDetailPanel getViewEventDetailPanel(){
		return viewEventDetailPanel;
	}

	/**
	 * Update the GUI components to display the newly selected event info
	 * 
	 * @param anaevent:		newly selected event
	 */
	public void newEventSelected(AnalyzerEvent anaevent){
		viewEventDetailPanel.newEventSelected(anaevent);
		selectedAnalyzerEvent = anaevent;
		enableEventButton(true);
		viewEventDetailPanel.setSize(viewEventDetailPanelWidth, 
				viewEventDetailPanel.getPreferredSize().height);
        setPreferredSize(new Dimension(viewEventDetailPanel.getX()+viewEventDetailPanel.getWidth()+5,
        		viewEventDetailPanel.getY()+viewEventDetailPanel.getHeight()+5));
	}

	/**
	 * Update the GUI components to display the newly selected event info
	 * 
	 * @param anaevent:		newly selected event
	 */
	public void newTransitionSelected(Transition transition){
		selectedAnalyzerEvent = null;
		enableEventButton(false);
		viewEventDetailPanel.newTransitionSelected(transition);
		viewEventDetailPanel.setSize(viewEventDetailPanelWidth, 
				viewEventDetailPanel.getPreferredSize().height);
        setPreferredSize(new Dimension(viewEventDetailPanel.getX()+viewEventDetailPanel.getWidth()+5,
        		viewEventDetailPanel.getY()+viewEventDetailPanel.getHeight()+5));
	}
	
	public void enableEventButton(boolean flag){
		traceButton.setEnabled(flag);
		viewEventConditionHierachyButton.setEnabled(flag);
		stackTraceButton.setEnabled(flag);
		prototypeButton.setEnabled(flag);
	}

	public void actionPerformed(ActionEvent e) {
		// TODO Auto-generated method stub
		// set busy cursor
		Cursor oldCursor = getCursor();				
		setCursor(new Cursor(Cursor.WAIT_CURSOR));

		if (Constant.TRACE_EVENT_CMD.equals(e.getActionCommand())){
			switch (directionComboBox.getSelectedIndex()){
			case DIRECTION_COMBO_BACKWARD:
				parentDialog.traceEventBackward(
						(PanoplyAnalyzerEvent)selectedAnalyzerEvent,
						traceComboBox.getSelectedIndex());
				break;
			case DIRECTION_COMBO_FORWARD:
				parentDialog.traceEventForward(
						(PanoplyAnalyzerEvent)selectedAnalyzerEvent,
						traceComboBox.getSelectedIndex());
				break;
			}			
		} else if (Constant.VIEW_EVENT_COND_HIERACHY_CMD.equals(e.getActionCommand())){
			parentDialog.viewConditionHierachyForSelectedEvent(selectedAnalyzerEvent, 
					directionComboBox.getSelectedIndex());
		} else if (STACK_TRACE_CMD.equals(e.getActionCommand())){
			parentDialog.findStackTraceForSelectedEvent(selectedAnalyzerEvent);
		} else if (PROTOTYPE_CMD.equals(e.getActionCommand())){
			// parentDialog.commandToArgoShowTransition(selectedAnalyzerEvent);
		}
		// normal cursor
		setCursor(oldCursor);
	}
}
