package panoply.apps.analyzer.GUI.panel;

import java.awt.*;
import javax.swing.*;
import java.awt.event.*;
import analyzer.event.AnalyzerEventMask;
import panoply.apps.analyzer.event.*;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.eventdetail.SearchEventDetailPanel;
import panoply.apps.analyzer.GUI.panel.eventdetail.ViewEventDetailPanel;


public class ToolPanel extends JPanel implements ActionListener{
	AnalyzerViewer parentDialog;
	AnalyzerEventMask eventMask = null;
	
	// UI components
	JComboBox preCondComboBox = null;
	JComboBox postCondComboBox = null;
	JComboBox sortComboBox = null;
	JButton resetButton = null;
	JButton searchButton = null;
	JButton whyNotButton = null;
	JButton dropEventButton = null;
	JButton undropEventButton = null;
	JButton viewProtocolButton = null;
	JButton copyButton = null;
	
	SearchEventDetailPanel eventMaskPanel;
	// end of UI Components
	
	// constant
	static int firstX = 10;
	static int firstY = 20;	
	static int buttonW = 80;
	static int buttonH = 25;	
	static int spaceBetweenLine = 10;
	static int eventMaskPanelwidth = 600;
	static int secondX = firstX + eventMaskPanelwidth + 10;
	static int secondY = firstY + buttonH + spaceBetweenLine;
	
	static final String PRE_COND_SELECTION_CMD = "PRECONDSELCMD";
	static final String POST_COND_SELECTION_CMD = "POSTCONDSELCMD";
	static final String SORT_SELECTION_CMD = "SORTSELCMD";
	static final String RESET_EVENT_CMD = "RSTEVTCMD";
	static final String SEARCH_EVENT_CMD = "SRCHEVTCMD";
	static final String WHY_NOT_EVENT_CMD = "WHYNOTEVTCMD";
	static final String DROP_EVENT_CMD = "DROPEVTCMD";
	static final String UNDROP_EVENT_CMD = "UNDROPEVTCMD";
	static final String VIEW_PROTOCOL_CMD = "VIEWPROTOCMD";
	static final String COPY_CMD = "COPYCMD";
	
	
	public ToolPanel(AnalyzerViewer parentdialog){
		setLayout(null);
		parentDialog = parentdialog;
		
		eventMask = new AnalyzerEventMask();
		
		JLabel preCondLabel = new JLabel("Pre:");
		preCondLabel.setBounds(firstX, firstY, 40, buttonH);
		add(preCondLabel);
		
		preCondComboBox = new JComboBox(AnalyzerEventMask.OPTION_STRING);
		preCondComboBox.setActionCommand(PRE_COND_SELECTION_CMD);
		preCondComboBox.setSelectedIndex(AnalyzerEventMask.OPTION_NOT_CARE);
		preCondComboBox.addActionListener(this);
		preCondComboBox.setBounds(preCondLabel.getX() + preCondLabel.getWidth() + 5, 
				firstY, 65, buttonH);
		add(preCondComboBox);
		
		JLabel postCondLabel = new JLabel("Post:");
		postCondLabel.setBounds(preCondComboBox.getX() + preCondComboBox.getWidth() + 10,
				firstY, 40, buttonH);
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
		resetButton.setBounds(secondX, secondY, buttonW, buttonH);
		add(resetButton);
		
		searchButton = new JButton("Search");
		searchButton.setActionCommand(SEARCH_EVENT_CMD);
		searchButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		searchButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		searchButton.addActionListener(this);
		searchButton.setToolTipText("Click to search events");
		searchButton.setBounds(secondX,
				resetButton.getY() + resetButton.getHeight() + spaceBetweenLine, 
				buttonW, buttonH);
		add(searchButton);
		
		whyNotButton = new JButton("WhyNot");
		whyNotButton.setActionCommand(WHY_NOT_EVENT_CMD);
		whyNotButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		whyNotButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		whyNotButton.addActionListener(this);
		whyNotButton.setToolTipText("Click to find why event not occurs");
		whyNotButton.setBounds(secondX,
				searchButton.getY() + searchButton.getHeight() + spaceBetweenLine, 
				buttonW, buttonH);
		add(whyNotButton);
		
		dropEventButton = new JButton("Drop");
		dropEventButton.setActionCommand(DROP_EVENT_CMD);
		dropEventButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		dropEventButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		dropEventButton.addActionListener(this);
		dropEventButton.setToolTipText("Click to ask panoply to drop event");
		dropEventButton.setBounds(secondX,
				whyNotButton.getY() + whyNotButton.getHeight() + spaceBetweenLine, 
				buttonW, buttonH);
		add(dropEventButton);
		
		undropEventButton = new JButton("UnDrop");
		undropEventButton.setActionCommand(UNDROP_EVENT_CMD);
		undropEventButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		undropEventButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		undropEventButton.addActionListener(this);
		undropEventButton.setToolTipText("Click to ask panoply to undrop event");
		undropEventButton.setBounds(secondX,
				dropEventButton.getY() + dropEventButton.getHeight() + spaceBetweenLine, 
				buttonW, buttonH);
		add(undropEventButton);
		
		viewProtocolButton = new JButton("View Proto");
		viewProtocolButton.setActionCommand(VIEW_PROTOCOL_CMD);
		viewProtocolButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		viewProtocolButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		viewProtocolButton.addActionListener(this);
		viewProtocolButton.setToolTipText("Click to view all protocol events");
		viewProtocolButton.setBounds(secondX,
				undropEventButton.getY() + undropEventButton.getHeight() + spaceBetweenLine, 
				buttonW, buttonH);
		add(viewProtocolButton);
		
		copyButton = new JButton("Copy");
		copyButton.setActionCommand(COPY_CMD);
		copyButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		copyButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		copyButton.addActionListener(this);
		copyButton.setToolTipText("Copy from below");
		copyButton.setBounds(secondX,
				viewProtocolButton.getY() + viewProtocolButton.getHeight() + spaceBetweenLine, 
				buttonW, buttonH);
		add(copyButton);
    			
		eventMaskPanel = new SearchEventDetailPanel(500, 300);
       
		JScrollPane scrollPane = new JScrollPane(eventMaskPanel);
        scrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scrollPane.setBounds(firstX, secondY,
        		eventMaskPanelwidth, 350);
        scrollPane.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                                BorderFactory.createTitledBorder("Detail"),
                                BorderFactory.createEmptyBorder(5,5,5,5)),
                scrollPane.getBorder()));
        eventMaskPanel.setParentDialog(this);
		add(scrollPane);

        setPreferredSize(new Dimension(secondX + buttonW + 5,
        		scrollPane.getY() + scrollPane.getHeight()+5));
	}
	
	public void setEventDetail(int componentidx, String value){
		eventMaskPanel.setEventComponentValue(componentidx, value);
	}
	
	public void reset(){
		eventMaskPanel.reset();
		eventMask.reset();
		postCondComboBox.setSelectedIndex(eventMask.getIncludePostCond());
		preCondComboBox.setSelectedIndex(eventMask.getIncludePreCond());
		sortComboBox.setSelectedIndex(AnalyzerEventMask.SORT_OPTION_DES);
	}
	
	/* (non-Javadoc)
	 * @see java.awt.event.ActionListener#actionPerformed(java.awt.event.ActionEvent)
	 */
	public void actionPerformed(ActionEvent e) {
		// TODO Auto-generated method stub
		// set busy cursor
		Cursor oldCursor = getCursor();				
		setCursor(new Cursor(Cursor.WAIT_CURSOR));

		if (POST_COND_SELECTION_CMD.equals(e.getActionCommand())){
			eventMask.setIncludePostCond(postCondComboBox.getSelectedIndex());
		}  else if (PRE_COND_SELECTION_CMD.equals(e.getActionCommand())){
			eventMask.setIncludePreCond(preCondComboBox.getSelectedIndex());
		} else if (RESET_EVENT_CMD.equals(e.getActionCommand())){
			reset();
		} else if (SEARCH_EVENT_CMD.equals(e.getActionCommand())){			
			int[] eventcompindices = eventMaskPanel.getEventComponentIndices();
			String[] eventcompval = eventMaskPanel.getEventComponentValues();
			eventMask.setMask(eventcompindices, eventcompval);
			eventMask.setMask(eventMaskPanel.getPreConditionComponentList());	
			parentDialog.searchEvent(eventMask, sortComboBox.getSelectedIndex());
		} else if (WHY_NOT_EVENT_CMD.equals(e.getActionCommand())){			
			int[] eventcompindices = eventMaskPanel.getEventComponentIndices();
			String[] eventcompval = eventMaskPanel.getEventComponentValues();
			eventMask.setMask(eventcompindices, eventcompval);
			eventMask.setMask(eventMaskPanel.getPreConditionComponentList());
			parentDialog.whyNotEvent(eventMask);
		} else if (DROP_EVENT_CMD.equals(e.getActionCommand())){	
			int[] eventcompindices = eventMaskPanel.getEventComponentIndices();
			String[] eventcompval = eventMaskPanel.getEventComponentValues();
			eventMask.setMask(eventcompindices, eventcompval);
			eventMask.setMask(eventMaskPanel.getPreConditionComponentList());
			parentDialog.printStatus("Send request to drop events...");
			parentDialog.dropEvent(new EventToDrop(eventMask));
			parentDialog.printlnStatus("Done");			
		} else if (UNDROP_EVENT_CMD.equals(e.getActionCommand())){	
			int[] eventcompindices = eventMaskPanel.getEventComponentIndices();
			String[] eventcompval = eventMaskPanel.getEventComponentValues();
			eventMask.setMask(eventcompindices, eventcompval);
			eventMask.setMask(eventMaskPanel.getPreConditionComponentList());
			parentDialog.printStatus("Send request to drop events...");
			parentDialog.undropEvent(new EventToDrop(eventMask));
			parentDialog.printlnStatus("Done");			
		} else if (VIEW_PROTOCOL_CMD.equals(e.getActionCommand())){
			parentDialog.displayAllTransitions();
		} else if (COPY_CMD.equals(e.getActionCommand())){
			copyEventDetail();
		}
		
		// normal cursor
		setCursor(oldCursor);
	}
	
	public void copyEventDetail(){
		ViewEventDetailPanel viewevtpnl = parentDialog.getEventManipulationInternalFrame().getViewEventDetailPanel();
		

		for (int i=0; i<viewevtpnl.eventTagLabels.length; i++){	
			setEventDetail(viewevtpnl.eventComponentIndices[i], viewevtpnl.eventFields[i].getText());
		}
	}
}
