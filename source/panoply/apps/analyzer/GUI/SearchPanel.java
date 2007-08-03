package panoply.apps.analyzer.GUI;

import java.awt.*;
import javax.swing.*;
import java.awt.event.*;
import analyzer.event.AnalyzerEventMask;
import panoply.apps.analyzer.GUI.EventDetail.*;


public class SearchPanel extends JPanel implements ItemListener, ActionListener{
	AnalyzerViewer parentDialog;
	AnalyzerEventMask eventMask = null;
	
	JCheckBox withPreCondCheckbox = null;
	JCheckBox withNoPreCondCheckbox = null;
	JButton searchButton = null;
	JButton resetButton = null;
	JButton traceButton = null;
	JButton traceAllButton = null;
	JButton loadSpecButton = null;
	
	SearchEventDetailPanel eventMaskPanel;
	
	static int firstX = 10;
	static int firstY = 20;
	
	static int buttonW = 80;
	static int buttonH = 25;
	
	static int spaceBetweenLine = 30;
	

	static int secondY = firstY + buttonH + spaceBetweenLine;
	static int thirdY = secondY + buttonH + 15;
	
	
	public SearchPanel(AnalyzerViewer parentdialog){
		setLayout(null);
		parentDialog = parentdialog;
		
		eventMask = new AnalyzerEventMask();
		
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
		traceAllButton.setBounds(traceButton.getX() + buttonW + spaceBetweenLine, traceButton.getY(), buttonW + 20, buttonH);
		add(traceAllButton);
		
		loadSpecButton = new JButton("Load Spec");
		loadSpecButton.setActionCommand(Constant.LOAD_SPEC_CMD);
		loadSpecButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		loadSpecButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		loadSpecButton.addActionListener(this);
		loadSpecButton.setToolTipText("Click to load protocol specifications");
		loadSpecButton.setBounds(traceAllButton.getX() + buttonW + spaceBetweenLine, traceButton.getY(), buttonW + 20, buttonH);
		add(loadSpecButton);
		
		withPreCondCheckbox = new JCheckBox("Contained Pre-condition");
		withPreCondCheckbox.setSelected(eventMask.includePreCond);
		withPreCondCheckbox.setBounds(firstX, secondY, 200, buttonH);
		
		withNoPreCondCheckbox = new JCheckBox("Contained NO Pre-condition");
		withNoPreCondCheckbox.setSelected(eventMask.includeNoPreCond);
		withNoPreCondCheckbox.setBounds(withPreCondCheckbox.getX() + withPreCondCheckbox.getWidth()  + 10, secondY, 200, buttonH);
		add(withPreCondCheckbox);
		withPreCondCheckbox.addItemListener(this);		// Register a listener for the check boxes.
		add(withNoPreCondCheckbox);
		withNoPreCondCheckbox.addItemListener(this);	// Register a listener for the check boxes.
		
		resetButton = new JButton("Reset");
		resetButton.setActionCommand(Constant.RESET_EVENT_CMD);
		resetButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		resetButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		resetButton.addActionListener(this);
		resetButton.setToolTipText("Click to reset events search field");
		resetButton.setBounds(withNoPreCondCheckbox.getX() + withNoPreCondCheckbox.getWidth() + 10, secondY, buttonW, buttonH);
		add(resetButton);
		
		searchButton = new JButton("Search");
		searchButton.setActionCommand(Constant.SEARCH_EVENT_CMD);
		searchButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		searchButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		searchButton.addActionListener(this);
		searchButton.setToolTipText("Click to search events");
		searchButton.setBounds(resetButton.getX() + resetButton.getWidth() + 10, secondY, buttonW, buttonH);
		add(searchButton);
    	
		
		eventMaskPanel = new SearchEventDetailPanel(500, 300);

        
		JScrollPane scrollPane = new JScrollPane(eventMaskPanel);
        scrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scrollPane.setBounds(firstX, thirdY,
        			650, 350);
        scrollPane.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                                BorderFactory.createTitledBorder("Detail"),
                                BorderFactory.createEmptyBorder(5,5,5,5)),
                scrollPane.getBorder()));
        eventMaskPanel.setParentDialog(this);
		add(scrollPane);
	}
	
	public void setEventDetail(int componentidx, String value){
		eventMaskPanel.setEventComponentValue(componentidx, value);
	}
	
    public void itemStateChanged(ItemEvent e) {        
    	Object source = e.getItemSelectable();
        if (source == withPreCondCheckbox) {
          	eventMask.includePreCond = (e.getStateChange() == ItemEvent.SELECTED);
        } else if (source == withNoPreCondCheckbox) {
          	eventMask.includeNoPreCond = (e.getStateChange() == ItemEvent.SELECTED);            	
        } 
    }
	
	public void actionPerformed(ActionEvent e) {
		// TODO Auto-generated method stub
		// set busy cursor
		Cursor oldCursor = getCursor();				
		setCursor(new Cursor(Cursor.WAIT_CURSOR));
		
		if (Constant.SEARCH_EVENT_CMD.equals(e.getActionCommand())){			
			int[] eventcompindices = eventMaskPanel.getEventComponentIndices();
			String[] eventcompval = eventMaskPanel.getEventComponentValues();
			eventMask.reset();
			eventMask.setMask(eventcompindices, eventcompval);
			eventMask.setMask(eventMaskPanel.getPreConditionComponentList());
			parentDialog.searchEvent(eventMask);
		} else if (Constant.TRACE_EVENT_CMD.equals(e.getActionCommand())){
			parentDialog.traceEvent(e);
		} else if (Constant.TRACE_ALL_EVENT_CMD.equals(e.getActionCommand())){			
			parentDialog.traceAllEvent();
		} else if (Constant.RESET_EVENT_CMD.equals(e.getActionCommand())){
			eventMaskPanel.reset();
			eventMask.reset();
		} else if (Constant.LOAD_SPEC_CMD.equals(e.getActionCommand())){
			parentDialog.loadSpecFile();
		}
		
		// normal cursor
		setCursor(oldCursor);
	}
}
