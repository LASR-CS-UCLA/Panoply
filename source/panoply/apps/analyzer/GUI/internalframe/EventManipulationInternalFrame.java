package panoply.apps.analyzer.GUI.internalframe;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JInternalFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JScrollPane;

import org.omg.uml.behavioralelements.statemachines.Transition;

import analyzer.event.AnalyzerEvent;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.EventManipulationPanel;
import panoply.apps.analyzer.GUI.panel.eventdetail.ViewEventDetailPanel;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;

public class EventManipulationInternalFrame extends JInternalFrame{
	/**
	 * 
	 */
	private static final long serialVersionUID = -6552710967940097260L;
	AnalyzerViewer parentDialog;
	AnalyzerEvent selectedAnalyzerEvent = null;
	
	JMenuBar menuBar;
	JMenu traceMenu;
	JMenuItem traceBackwardOneLevel, traceBackwardAllLevel;
	JMenuItem traceForwardOneLevel, traceForwardAllLevel;
	JMenu viewMenu;
	JMenuItem viewBackwardHierarchy, viewForwardHierarchy;
	JMenuItem viewStackTrace;
	JMenu protocolMenu;
	JMenuItem viewTransition;
	ViewEventDetailPanel viewEventDetailPanel;
	ActionListener menubaractionlistener;
	
	public EventManipulationInternalFrame(AnalyzerViewer parent){
		super("Event Information Detail",
				true,	// resizable
				false,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		parentDialog = parent;
		
		menuBar = new JMenuBar();
		menubaractionlistener = new MenuBarActionListener();

		traceMenu = new JMenu("Trace");
		traceMenu.getAccessibleContext().setAccessibleDescription(
		        "Trace causal relationship");
		menuBar.add(traceMenu);
		
		traceBackwardOneLevel = new JMenuItem("Trace Back 1 Level");
		traceBackwardOneLevel.getAccessibleContext().setAccessibleDescription(
		        "Trace backward the causal chain up to 1 level");
		traceBackwardOneLevel.addActionListener(menubaractionlistener);
		traceMenu.add(traceBackwardOneLevel);
		
		traceBackwardAllLevel = new JMenuItem("Trace Back All Level");
		traceBackwardAllLevel.getAccessibleContext().setAccessibleDescription(
		        "Trace backward the causal chain for all levels");
		traceBackwardAllLevel.addActionListener(menubaractionlistener);
		traceMenu.add(traceBackwardAllLevel);
		
		traceForwardOneLevel = new JMenuItem("Trace Forward 1 Level");
		traceForwardOneLevel.getAccessibleContext().setAccessibleDescription(
		        "Trace forward the causal chain up to 1 level");
		traceForwardOneLevel.addActionListener(menubaractionlistener);
		traceMenu.add(traceForwardOneLevel);
		
		traceForwardAllLevel = new JMenuItem("Trace Forward All Level");
		traceForwardAllLevel.getAccessibleContext().setAccessibleDescription(
		        "Trace forward the causal chain for all levels");
		traceForwardAllLevel.addActionListener(menubaractionlistener);
		traceMenu.add(traceForwardAllLevel);
		
		viewMenu = new JMenu("View");
		menuBar.add(viewMenu);
		
		viewBackwardHierarchy = new JMenuItem("View Backward Hierarchy");
		viewBackwardHierarchy.getAccessibleContext().setAccessibleDescription(
        		"View the backward causal hierarchy");
		viewBackwardHierarchy.addActionListener(menubaractionlistener);
		viewMenu.add(viewBackwardHierarchy);
		
		viewForwardHierarchy = new JMenuItem("View Forward Hierarchy");
		viewForwardHierarchy.getAccessibleContext().setAccessibleDescription(
        		"View the forward causal hierarchy");
		viewForwardHierarchy.addActionListener(menubaractionlistener);
		viewMenu.add(viewForwardHierarchy);
		
		viewStackTrace = new JMenuItem("View Event's Stacktrace");
		viewStackTrace.getAccessibleContext().setAccessibleDescription(
        		"View the stacktrace of this event");
		viewStackTrace.addActionListener(menubaractionlistener);
		viewMenu.add(viewStackTrace);
		
		protocolMenu = new JMenu("Protocol");
		menuBar.add(protocolMenu);
		
		viewTransition = new JMenuItem("Find Corresponding Protocol Event");
		viewTransition.getAccessibleContext().setAccessibleDescription(
				"The corresponding protocol event of this execution event");
		viewTransition.addActionListener(menubaractionlistener);
		protocolMenu.add(viewTransition);		
		
		setJMenuBar(menuBar);		// put setJMenuBar after finishing setting up all the menuitem
		
		viewEventDetailPanel = new ViewEventDetailPanel(parentDialog);
		
		JScrollPane scrollPane = new JScrollPane(viewEventDetailPanel);
        scrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        add(scrollPane);
        setSize(700, viewEventDetailPanel.getPreferredSize().height + 45);
		enableEventMenu(false);
		enableProtocolMenu(false);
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
		enableEventMenu(true);
		enableProtocolMenu(false);
		viewEventDetailPanel.revalidate();
		/*
		viewEventDetailPanel.setSize(viewEventDetailPanelWidth, 
				viewEventDetailPanel.getPreferredSize().height);
        setPreferredSize(new Dimension(viewEventDetailPanel.getX()+viewEventDetailPanel.getWidth()+5,
        		viewEventDetailPanel.getY()+viewEventDetailPanel.getHeight()+5));
        		*/
	}

	/**
	 * Update the GUI components to display the newly selected event info
	 * 
	 * @param anaevent:		newly selected event
	 */
	public void newTransitionSelected(Transition transition){
		selectedAnalyzerEvent = null;
		enableEventMenu(false);
		enableProtocolMenu(true);
		viewEventDetailPanel.newTransitionSelected(transition);
		viewEventDetailPanel.revalidate();
		/*
		viewEventDetailPanel.setSize(viewEventDetailPanelWidth, 
				viewEventDetailPanel.getPreferredSize().height);
        setPreferredSize(new Dimension(viewEventDetailPanel.getX()+viewEventDetailPanel.getWidth()+5,
        		viewEventDetailPanel.getY()+viewEventDetailPanel.getHeight()+5));
        		*/
	}
	
	public void enableEventMenu(boolean flag){
		traceMenu.setEnabled(flag);
		viewMenu.setEnabled(flag);		
	}
	
	public void enableProtocolMenu(boolean flag){
		protocolMenu.setEnabled(flag);
	}
	
	public class MenuBarActionListener implements ActionListener{

		/* (non-Javadoc)
		 * @see java.awt.event.ActionListener#actionPerformed(java.awt.event.ActionEvent)
		 */
		public void actionPerformed(ActionEvent e) {
			// set busy cursor
			Cursor oldCursor = getCursor();				
			setCursor(new Cursor(Cursor.WAIT_CURSOR));
			
			if (e.getSource()==traceBackwardOneLevel){
				parentDialog.traceEventBackward(
						(PanoplyAnalyzerEvent)selectedAnalyzerEvent,
						EventManipulationPanel.TRACE_COMBO_1_LEVEL);
			} else if (e.getSource()==traceBackwardAllLevel){
				parentDialog.traceEventBackward(
						(PanoplyAnalyzerEvent)selectedAnalyzerEvent,
						EventManipulationPanel.TRACE_COMBO_ALL_LEVEL);
			} else if (e.getSource()==traceForwardOneLevel){
				parentDialog.traceEventForward(
						(PanoplyAnalyzerEvent)selectedAnalyzerEvent,
						EventManipulationPanel.TRACE_COMBO_1_LEVEL);				
			} else if (e.getSource()==traceForwardAllLevel){
				parentDialog.traceEventForward(
						(PanoplyAnalyzerEvent)selectedAnalyzerEvent,
						EventManipulationPanel.TRACE_COMBO_ALL_LEVEL);				
			} else if (e.getSource()==viewBackwardHierarchy){
				parentDialog.viewConditionHierachyForSelectedEvent(selectedAnalyzerEvent, 
						EventManipulationPanel.DIRECTION_COMBO_BACKWARD);
			} else if (e.getSource()==viewForwardHierarchy){
				parentDialog.viewConditionHierachyForSelectedEvent(selectedAnalyzerEvent, 
						EventManipulationPanel.DIRECTION_COMBO_FORWARD);
			} else if (e.getSource()==viewStackTrace){
				parentDialog.findStackTraceForSelectedEvent(selectedAnalyzerEvent);
			} else if (e.getSource()==viewTransition){
				parentDialog.commandToArgoShowTransition(selectedAnalyzerEvent);				
			}				
				
			// normal cursor
			setCursor(oldCursor);			
		}
	}
}
