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
	
	SearchEventDetailPanel eventMaskPanel;
	
	static int firstX = 10;
	static int firstY = 20;
	
	static int buttonW = 80;
	static int buttonH = 25;
	
	public SearchPanel(AnalyzerViewer parentdialog){
		/*
        GridBagLayout gridbag = new GridBagLayout();
        GridBagConstraints c = new GridBagConstraints();
        setLayout(gridbag);
        */
		setLayout(null);
		parentDialog = parentdialog;
		
		eventMask = new AnalyzerEventMask();
				
		withPreCondCheckbox = new JCheckBox("Contained Pre-condition");
		withPreCondCheckbox.setSelected(eventMask.includePreCond);
		withPreCondCheckbox.setBounds(firstX, firstY, 200, buttonH);
		
		withNoPreCondCheckbox = new JCheckBox("Contained NO Pre-condition");
		withNoPreCondCheckbox.setSelected(eventMask.includeNoPreCond);
		withNoPreCondCheckbox.setBounds(withPreCondCheckbox.getX() + withPreCondCheckbox.getWidth()  + 10, firstY, 200, buttonH);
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
		resetButton.setBounds(withNoPreCondCheckbox.getX() + withNoPreCondCheckbox.getWidth() + 10, firstY, buttonW, buttonH);
		add(resetButton);
		
		searchButton = new JButton("Search");
		searchButton.setActionCommand(Constant.SEARCH_EVENT_CMD);
		searchButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		searchButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		searchButton.addActionListener(this);
		searchButton.setToolTipText("Click to search events");
		searchButton.setBounds(resetButton.getX() + resetButton.getWidth() + 10, firstY, buttonW, buttonH);
		add(searchButton);
		
    	//c.gridwidth = GridBagConstraints.REMAINDER;     //end row
    	//c.fill = GridBagConstraints.HORIZONTAL;
    	//c.weightx = 1.0;
    	
		traceButton = new JButton("Trace");
		traceButton.setActionCommand(Constant.TRACE_EVENT_CMD);
		traceButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		traceButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		traceButton.addActionListener(this);
		traceButton.setToolTipText("Click to trace back events");
		traceButton.setBounds(searchButton.getX() + searchButton.getWidth() + 10, firstY, buttonW, buttonH);
		add(traceButton);
		
		eventMaskPanel = new SearchEventDetailPanel(500, 300);

        
		JScrollPane scrollPane = new JScrollPane(eventMaskPanel);
        scrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scrollPane.setBounds(withPreCondCheckbox.getX(), withPreCondCheckbox.getY() + buttonH + 30,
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
		if (Constant.SEARCH_EVENT_CMD.equals(e.getActionCommand())){
			// set busy cursor
			Cursor oldCursor = getCursor();				
			setCursor(new Cursor(Cursor.WAIT_CURSOR));
			
			int[] eventcompindices = eventMaskPanel.getEventComponentIndices();
			String[] eventcompval = eventMaskPanel.getEventComponentValues();
			eventMask.reset();
			eventMask.setMask(eventcompindices, eventcompval);
			eventMask.setMask(eventMaskPanel.getComponentIndicesAndValues());
			parentDialog.searchEvent(eventMask);
			
			// normal cursor
			setCursor(oldCursor);
		} else if (Constant.TRACE_EVENT_CMD.equals(e.getActionCommand())){
			// set busy cursor
			Cursor oldCursor = getCursor();				
			setCursor(new Cursor(Cursor.WAIT_CURSOR));
			
			parentDialog.traceEvent(e);
			
			// normal cursor
			setCursor(oldCursor);
		} else if (Constant.RESET_EVENT_CMD.equals(e.getActionCommand())){
			eventMaskPanel.reset();
			eventMask.reset();
		}
	}
}
