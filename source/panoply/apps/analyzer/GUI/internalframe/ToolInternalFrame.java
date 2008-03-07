package panoply.apps.analyzer.GUI.internalframe;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JInternalFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;

import analyzer.UIComponent;
import analyzer.event.AnalyzerEvent;
import analyzer.protocoldef.PlainParameterList;
import analyzer.protocoldef.UICommand;

import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.ToolPanel;
import panoply.apps.analyzer.GUI.panel.eventdetail.InputEventDetailPanel;

public class ToolInternalFrame extends JInternalFrame{
	/**
	 * 
	 */
	private static final long serialVersionUID = -4178989029617703385L;
	AnalyzerViewer parentDialog;
	// UI components
	JMenuBar menuBar;
	JMenu searchMenu;
	JMenuItem searchAnaEventMI;
	JMenuItem searchDefEventMI;
	JMenu argoMenu;
	JMenuItem overrideDefEventMI;
	ActionListener menubaractionlistener;
	
	ToolPanel toolPanel;
	// End of UI components
	
	public ToolInternalFrame(AnalyzerViewer parent){
		super("Tools",
				true,	// resizable
				false,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		parentDialog = parent;	
		
		// setup the menubar
		menuBar = new JMenuBar();
		menubaractionlistener = new MenuBarActionListener();

		argoMenu = new JMenu("Argo");
		argoMenu.getAccessibleContext().setAccessibleDescription(
		        "");
		menuBar.add(argoMenu);
		
		overrideDefEventMI = new JMenuItem("Override P-Event");
		overrideDefEventMI.getAccessibleContext().setAccessibleDescription(
		        "Override a Protocol Event in Argo with current info");
		overrideDefEventMI.addActionListener(menubaractionlistener);
		argoMenu.add(overrideDefEventMI);
		
		searchMenu = new JMenu("Search");
		menuBar.add(searchMenu);
		
		searchAnaEventMI = new JMenuItem("Search E-Event");
		searchAnaEventMI.getAccessibleContext().setAccessibleDescription("Search Execution Event");
		searchAnaEventMI.addActionListener(menubaractionlistener);
		searchMenu.add(searchAnaEventMI);
		
		searchDefEventMI = new JMenuItem("Search P-Event");
		searchDefEventMI.getAccessibleContext().setAccessibleDescription("Search Protocol Event");
		searchDefEventMI.addActionListener(menubaractionlistener);
		searchMenu.add(searchDefEventMI);
		
		setJMenuBar(menuBar);		// put setJMenuBar after finishing setting up all the menuitem
		
		toolPanel = new ToolPanel(parentDialog);		
		JScrollPane scrollPane = new JScrollPane(toolPanel);
        scrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        add(scrollPane);
        Dimension searchPanelPreferredSize = toolPanel.getPreferredSize();
        setSize(searchPanelPreferredSize.width + 30, 
        		searchPanelPreferredSize.height + 45);
	}
	
	public ToolPanel getSearchPanel(){
		return toolPanel;
	}
	
	public void commandToArgoOverrideDefEvent(){
		InputEventDetailPanel inputEventDetailPanel = toolPanel.getInputEventDetailPanel();
		UIComponent uicomp = inputEventDetailPanel.getEventUIComponent();		
		UIComponent protocolidcomp = uicomp.findSubComponent(AnalyzerEvent.UI_ID_PROTOCOL_ID);
		if ((protocolidcomp==null) || (protocolidcomp.getTextFromValueUIObject()==null)){
			JOptionPane.showMessageDialog(this, "No protocol ID is defined");
			return;						
		}
		PlainParameterList plst = uicomp.getAllLeafComponentsFromUI();

		UICommand uicmd = new UICommand(UICommand.ARGO_OVERRIDE_DEF_EVT, plst);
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
			
			if (e.getSource()==overrideDefEventMI){
				commandToArgoOverrideDefEvent();
			} else if (e.getSource()==searchAnaEventMI) toolPanel.searchEvent();
			else if (e.getSource()==searchDefEventMI) toolPanel.searchTransition();
				
			// normal cursor
			setCursor(oldCursor);			
		}
	}
}
