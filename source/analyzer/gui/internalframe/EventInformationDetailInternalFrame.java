package analyzer.gui.internalframe;

import java.awt.Cursor;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Vector;

import javax.swing.JInternalFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;

import org.omg.uml.behavioralelements.statemachines.Transition;

import analyzer.ScanProtocolAndExecution;
import analyzer.event.AnalyzerEvent;
import analyzer.event.AnalyzerEventMask;
import analyzer.gui.AnalyzerFrame;
import analyzer.gui.UIComponent;
import analyzer.gui.panel.eventdetail.ViewEventDetailPanel;
import analyzer.protocoldef.UICommand;

/**
 * @author Nam Nguyen
 * Trace e-event backward/forward
 *
 */
public class EventInformationDetailInternalFrame extends JInternalFrame{
	/**
	 * 
	 */
	private static final long serialVersionUID = -6552710967940097260L;
	AnalyzerFrame parentDialog;
	AnalyzerEvent selectedAnalyzerEvent = null;
	Transition selectedTransition = null;
	

	public static final int TRACE_COMBO_ALL_LEVEL= 0;
	public static final int TRACE_COMBO_1_LEVEL = 1;
	public static final int DIRECTION_COMBO_BACKWARD = 0;
	public static final int DIRECTION_COMBO_FORWARD = 1;
	
	// UI components
	JMenuBar menuBar;
	JMenu traceMenu;
	JMenuItem traceBackwardOneLevel, traceBackwardAllLevel;
	JMenuItem traceForwardOneLevel, traceForwardAllLevel;
	JMenu viewMenu;
	JMenuItem viewBackwardHierarchy, viewForwardHierarchy;
	JMenuItem viewStackTrace;
	JMenuItem viewMatchedAnalyzerEvent;
	JMenuItem viewMatchedTransition;
	JMenuItem showMatchedTransitionInArgo;
	JMenuItem copy2ToolPanel;
	JMenu windowMenu;
	JMenuItem cloneWindow;
	ViewEventDetailPanel viewEventDetailPanel;
	ActionListener menubaractionlistener;
	// end of UI components
	
	public EventInformationDetailInternalFrame(AnalyzerFrame parent){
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
		
		viewMatchedAnalyzerEvent = new JMenuItem("View Matched Execution Event");
		viewMatchedAnalyzerEvent.getAccessibleContext().setAccessibleDescription(
				"View corresponding execution event of this protocol event");
		viewMatchedAnalyzerEvent.addActionListener(menubaractionlistener);
		viewMenu.add(viewMatchedAnalyzerEvent);
		
		viewMatchedTransition = new JMenuItem("View Matched Protocol Event");
		viewMatchedTransition.getAccessibleContext().setAccessibleDescription(
				"View corresponding protocol event of this execution event");
		viewMatchedTransition.addActionListener(menubaractionlistener);
		viewMenu.add(viewMatchedTransition);
		
		showMatchedTransitionInArgo = new JMenuItem("Show Matched Protocol Event in Argo");
		showMatchedTransitionInArgo.getAccessibleContext().setAccessibleDescription(
				"Show corresponding protocol event of this execution event in Argo");
		showMatchedTransitionInArgo.addActionListener(menubaractionlistener);
		viewMenu.add(showMatchedTransitionInArgo);		
		
		copy2ToolPanel = new JMenuItem("Copy to Tool Panel");
		copy2ToolPanel.getAccessibleContext().setAccessibleDescription(
			"Copy fields into the Tool Panel");
		copy2ToolPanel.addActionListener(menubaractionlistener);
		viewMenu.add(copy2ToolPanel);
		
		windowMenu = new JMenu("Window");
		menuBar.add(windowMenu);
		
		cloneWindow = new JMenuItem("Clone");
		cloneWindow.getAccessibleContext().setAccessibleDescription(
        		"Clone this window");
		cloneWindow.addActionListener(menubaractionlistener);
		windowMenu.add(cloneWindow);
		
		setJMenuBar(menuBar);		// put setJMenuBar after finishing setting up all the menuitem
		
		viewEventDetailPanel = new ViewEventDetailPanel(parentDialog);
		
		JScrollPane scrollPane = new JScrollPane(viewEventDetailPanel);
        scrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        add(scrollPane);
        setSize(700, viewEventDetailPanel.getPreferredSize().height + 45);
		reset();
	}
	
	public ViewEventDetailPanel getViewEventDetailPanel(){
		return viewEventDetailPanel;
	}
	
	public void reset(){
		enableEventMenu(false);
		enableProtocolMenu(false);
		cloneWindow.setEnabled(false);
		viewEventDetailPanel.reset();
	}

	/**
	 * Update the GUI components to display the newly selected event info
	 * 
	 * @param anaevent:		newly selected event
	 */
	public void newEventSelected(AnalyzerEvent anaevent){
		viewEventDetailPanel.newEventSelected(anaevent);
		selectedAnalyzerEvent = anaevent;
		selectedTransition = null;
		enableProtocolMenu(false);
		enableEventMenu(true);
		if (anaevent.hasCausalMatchedTransition()){
			viewMatchedTransition.setEnabled(true);
			showMatchedTransitionInArgo.setEnabled(true);
		}
		else{
			viewMatchedTransition.setEnabled(false);
			showMatchedTransitionInArgo.setEnabled(false);
		}
		viewEventDetailPanel.revalidate();
		cloneWindow.setEnabled(true);
	}

	/**
	 * Update the GUI components to display the newly selected event info
	 * 
	 * @param anaevent:		newly selected event
	 */
	public void newTransitionSelected(Transition transition){
		viewEventDetailPanel.newTransitionSelected(transition);
		selectedTransition = transition;
		selectedAnalyzerEvent = null;
		enableEventMenu(false);
		enableProtocolMenu(true);
		viewEventDetailPanel.revalidate();
		cloneWindow.setEnabled(true);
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
		viewBackwardHierarchy.setEnabled(flag);
		viewForwardHierarchy.setEnabled(flag);
		viewStackTrace.setEnabled(flag);
		viewMatchedTransition.setEnabled(flag);
		showMatchedTransitionInArgo.setEnabled(flag);
		copy2ToolPanel.setEnabled(flag);
	}
	
	public void enableProtocolMenu(boolean flag){
		viewMenu.setEnabled(flag);
		viewMatchedAnalyzerEvent.setEnabled(flag);
		showMatchedTransitionInArgo.setEnabled(flag);		
	}
	
	public void commandToArgoShowTransition(){		
		if ((selectedTransition==null) && (selectedAnalyzerEvent==null)){
			JOptionPane.showMessageDialog(this, "Please select an E-Event or P-Event first");
			return;
		}
		
		String[] refidlst = null;
		if (selectedTransition!=null){
			refidlst = new String[]{selectedTransition.getRefid()};
			UICommand uicmd = new UICommand(UICommand.SHOW_TRANSITION_EVENT, refidlst);
			parentDialog.sendCommandToArgo(uicmd);
			return;
		}
		
		if (!selectedAnalyzerEvent.hasCausalMatchedTransition()){
			JOptionPane.showMessageDialog(this, "This event doesn't have a matching Protocol event");
			return;			
		}
		
		Vector<Transition> translst = selectedAnalyzerEvent.getCausalMatchedTransitions();
		refidlst = new String[translst.size()];
		for (int i=0; i<translst.size(); i++){
			refidlst[i] = translst.get(i).getRefid();
		}
		
		UICommand uicmd = new UICommand(UICommand.SHOW_TRANSITION_EVENT, refidlst);
		parentDialog.sendCommandToArgo(uicmd);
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
						selectedAnalyzerEvent,
						TRACE_COMBO_1_LEVEL);
			} else if (e.getSource()==traceBackwardAllLevel){
				parentDialog.traceEventBackward(
						selectedAnalyzerEvent,
						TRACE_COMBO_ALL_LEVEL);
			} else if (e.getSource()==traceForwardOneLevel){
				parentDialog.traceEventForward(
						selectedAnalyzerEvent,
						TRACE_COMBO_1_LEVEL);				
			} else if (e.getSource()==traceForwardAllLevel){
				parentDialog.traceEventForward(
						selectedAnalyzerEvent,
						TRACE_COMBO_ALL_LEVEL);				
			} else if (e.getSource()==viewBackwardHierarchy){
				parentDialog.viewConditionHierachyForSelectedEvent(selectedAnalyzerEvent, 
						DIRECTION_COMBO_BACKWARD);
			} else if (e.getSource()==viewForwardHierarchy){
				parentDialog.viewConditionHierachyForSelectedEvent(selectedAnalyzerEvent, 
						DIRECTION_COMBO_FORWARD);
			} else if (e.getSource()==viewStackTrace){
				parentDialog.findStackTraceForSelectedEvent(selectedAnalyzerEvent);
			} else if (e.getSource()==viewMatchedAnalyzerEvent){
				parentDialog.searchEventMatchTransition(selectedTransition, ScanProtocolAndExecution.MATCH_MODE_CAUSAL);
			} else if (e.getSource()==viewMatchedTransition){
				Vector<Transition> translst = selectedAnalyzerEvent.getCausalMatchedTransitions();
				for (int i=0; i<translst.size(); i++){
					parentDialog.showTransitionDetailInNewFrame(translst.get(i));					
				}				
			} else if (e.getSource()==showMatchedTransitionInArgo){
				commandToArgoShowTransition();							
			} else if (e.getSource()==copy2ToolPanel){
				UIComponent evtuicomp = viewEventDetailPanel.getEventUIComponent();
				// parentDialog.getToolInternalFrame().copyEventUIComponent(evtuicomp);				
			} else if (e.getSource()==cloneWindow){
				if (selectedAnalyzerEvent!=null) {
					parentDialog.showAnalyzerEventDetailInNewFrame(selectedAnalyzerEvent);				
				} else if (selectedTransition!=null){
					parentDialog.showTransitionDetailInNewFrame(selectedTransition);						
				}
			}				
				
			// normal cursor
			setCursor(oldCursor);			
		}
	}
}
