package panoply.apps.analyzer.GUI.Panel;

import java.awt.*;
import javax.swing.*;
import java.awt.event.*;
import analyzer.event.AnalyzerEventMask;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.Panel.EventDetail.SearchEventDetailPanel;
import panoply.apps.analyzer.GUI.Panel.SearchResult.EventInstancePanel;


public class SearchPanel extends JPanel implements ActionListener{
	AnalyzerViewer parentDialog;
	AnalyzerEventMask eventMask = null;
	
	// UI interface
	JComboBox preCondComboBox = null;
	JComboBox postCondComboBox = null;
	JComboBox sortComboBox = null;
	JButton searchButton = null;
	JButton resetButton = null;
	
	SearchEventDetailPanel eventMaskPanel;
	
	// constant
	static int firstX = 10;
	static int firstY = 20;	
	static int buttonW = 80;
	static int buttonH = 25;	
	static int spaceBetweenLine = 10;
	static int secondY = firstY + buttonH + spaceBetweenLine;
	
	static final String PRE_COND_SELECTION_CMD = "PRECONDSELCMD";
	static final String POST_COND_SELECTION_CMD = "POSTCONDSELCMD";
	static final String SORT_SELECTION_CMD = "SORTSELCMD";
	static final String RESET_EVENT_CMD = "RSTEVTCMD";
	static final String SEARCH_EVENT_CMD = "SRCHEVTCMD";
	
	
	public SearchPanel(AnalyzerViewer parentdialog){
		setLayout(null);
		parentDialog = parentdialog;
		
		eventMask = new AnalyzerEventMask();
		
		JLabel preCondLabel = new JLabel("Pre-condition:");
		preCondLabel.setBounds(firstX, firstY, 100, buttonH);
		add(preCondLabel);
		
		preCondComboBox = new JComboBox(AnalyzerEventMask.OPTION_STRING);
		preCondComboBox.setActionCommand(PRE_COND_SELECTION_CMD);
		preCondComboBox.setSelectedIndex(AnalyzerEventMask.OPTION_NOT_CARE);
		preCondComboBox.addActionListener(this);
		preCondComboBox.setBounds(preCondLabel.getX() + preCondLabel.getWidth() + 5, 
				firstY, 65, buttonH);
		add(preCondComboBox);
		
		JLabel postCondLabel = new JLabel("Post-condition:");
		postCondLabel.setBounds(preCondComboBox.getX() + preCondComboBox.getWidth() + 10,
				firstY, 100, buttonH);
		add(postCondLabel);
		
		postCondComboBox = new JComboBox(AnalyzerEventMask.OPTION_STRING);
		postCondComboBox.setActionCommand(POST_COND_SELECTION_CMD);
		postCondComboBox.setSelectedIndex(AnalyzerEventMask.OPTION_NOT_CARE);
		postCondComboBox.addActionListener(this);
		postCondComboBox.setBounds(postCondLabel.getX() + postCondLabel.getWidth() + 5, 
				firstY, 65, buttonH);
		add(postCondComboBox);
		
		JLabel sortLabel = new JLabel("Sort:");
		sortLabel.setBounds(postCondComboBox.getX() + postCondComboBox.getWidth() + 10, 
				postCondComboBox.getY(), 30, buttonH);
		add(sortLabel);
		
		sortComboBox = new JComboBox(AnalyzerEventMask.SORT_OPTION_STRING);
		sortComboBox.setActionCommand(SORT_SELECTION_CMD);
		sortComboBox.setSelectedIndex(AnalyzerEventMask.SORT_OPTION_DES);
		sortComboBox.addActionListener(this);
		sortComboBox.setBounds(sortLabel.getX() + sortLabel.getWidth() + 5, 
				firstY, 85, buttonH);
		add(sortComboBox);
		
		resetButton = new JButton("Reset");
		resetButton.setActionCommand(RESET_EVENT_CMD);
		resetButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		resetButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		resetButton.addActionListener(this);
		resetButton.setToolTipText("Click to reset events search field");
		resetButton.setBounds(sortComboBox.getX() + sortComboBox.getWidth() + 10, 
				sortComboBox.getY(), buttonW, buttonH);
		add(resetButton);
		
		searchButton = new JButton("Search");
		searchButton.setActionCommand(SEARCH_EVENT_CMD);
		searchButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		searchButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		searchButton.addActionListener(this);
		searchButton.setToolTipText("Click to search events");
		searchButton.setBounds(resetButton.getX() + resetButton.getWidth() + 10, 
				postCondComboBox.getY(), buttonW, buttonH);
		add(searchButton);
    	
		
		eventMaskPanel = new SearchEventDetailPanel(500, 300);

        
		JScrollPane scrollPane = new JScrollPane(eventMaskPanel);
        scrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scrollPane.setBounds(firstX, secondY,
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
	
	/* (non-Javadoc)
	 * @see java.awt.event.ActionListener#actionPerformed(java.awt.event.ActionEvent)
	 */
	public void actionPerformed(ActionEvent e) {
		// TODO Auto-generated method stub
		// set busy cursor
		Cursor oldCursor = getCursor();				
		setCursor(new Cursor(Cursor.WAIT_CURSOR));
		
		if (SEARCH_EVENT_CMD.equals(e.getActionCommand())){			
			int[] eventcompindices = eventMaskPanel.getEventComponentIndices();
			String[] eventcompval = eventMaskPanel.getEventComponentValues();
			eventMask.setMask(eventcompindices, eventcompval);
			eventMask.setMask(eventMaskPanel.getPreConditionComponentList());
			parentDialog.searchEvent(eventMask, sortComboBox.getSelectedIndex());
		} else if (RESET_EVENT_CMD.equals(e.getActionCommand())){
			eventMaskPanel.reset();
			eventMask.reset();
		} else if (PRE_COND_SELECTION_CMD.equals(e.getActionCommand())){
			eventMask.setIncludePreCond(preCondComboBox.getSelectedIndex());
			System.out.println(preCondComboBox.getSelectedIndex());
		} else if (POST_COND_SELECTION_CMD.equals(e.getActionCommand())){
			eventMask.setIncludePostCond(postCondComboBox.getSelectedIndex());
		}  
		
		// normal cursor
		setCursor(oldCursor);
	}
}
