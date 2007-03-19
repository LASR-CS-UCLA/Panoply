package panoply.apps.analyzer.GUI;

import java.awt.Cursor;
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
	
	EventDetailPanel eventMaskPanel;
	
	public SearchPanel(AnalyzerViewer parentdialog){
		parentDialog = parentdialog;
		
		eventMask = new AnalyzerEventMask();
				
		withPreCondCheckbox = new JCheckBox("Contained Pre-condition");
		withPreCondCheckbox.setSelected(eventMask.includePreCond);
		withNoPreCondCheckbox = new JCheckBox("Contained NO Pre-condition");
		withNoPreCondCheckbox.setSelected(eventMask.includeNoPreCond);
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
		add(resetButton);
		
		searchButton = new JButton("Search");
		searchButton.setActionCommand(Constant.SEARCH_EVENT_CMD);
		searchButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		searchButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		searchButton.addActionListener(this);
		searchButton.setToolTipText("Click to search events");
		add(searchButton);
		
		traceButton = new JButton("Trace");
		traceButton.setActionCommand(Constant.TRACE_EVENT_CMD);
		traceButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		traceButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		traceButton.addActionListener(this);
		traceButton.setToolTipText("Click to trace back events");
		add(traceButton);
		
		eventMaskPanel = new EventDetailPanel();
		eventMaskPanel.setSize(600, eventMaskPanel.getHeight());
		add(eventMaskPanel);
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
			eventMask.setMask(eventcompindices, eventcompval);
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
			eventMaskPanel.resetEventDetail();
		}
	}
}
