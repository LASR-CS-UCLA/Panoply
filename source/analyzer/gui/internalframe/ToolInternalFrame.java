package analyzer.gui.internalframe;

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

import analyzer.event.AnalyzerEventMask;
import analyzer.gui.AnalyzerFrame;
import analyzer.gui.UIComponent;
import analyzer.gui.panel.ToolPanel;
import analyzer.gui.panel.eventdetail.InputEventDetailPanel;
import analyzer.protocoldef.EventTemplateHelper;
import analyzer.protocoldef.PlainParameterList;
import analyzer.protocoldef.UICommand;

public class ToolInternalFrame extends JInternalFrame implements ActionListener{
	/**
	 * 
	 */
	private static final long serialVersionUID = -4178989029617703385L;
	protected AnalyzerFrame parentDialog;
	// UI components
	protected JMenuBar menuBar;
	JMenu searchMenu;
	JMenuItem resetMI;
	JMenuItem searchAnaEventMI;
	JMenuItem searchDefEventMI;
	JMenu queryMenu;
	JMenuItem whyNotEventMI;
	JMenu argoMenu;
	JMenuItem overrideDefEventMI;
	
	ToolPanel toolPanel;
	// End of UI components
	
	public ToolInternalFrame(AnalyzerFrame parent){
		super("Tools",
				true,	// resizable
				false,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		parentDialog = parent;	
		
		// setup the menubar
		menuBar = new JMenuBar();
		
		searchMenu = new JMenu("Search");
		menuBar.add(searchMenu);
		
		resetMI = new JMenuItem("Reset Event Detail");
		resetMI.getAccessibleContext().setAccessibleDescription("Reset Event Detail");
		resetMI.addActionListener(this);
		searchMenu.add(resetMI);
		
		searchAnaEventMI = new JMenuItem("Search E-Event");
		searchAnaEventMI.getAccessibleContext().setAccessibleDescription("Search Execution Event");
		searchAnaEventMI.addActionListener(this);
		searchMenu.add(searchAnaEventMI);
		
		searchDefEventMI = new JMenuItem("Search P-Event");
		searchDefEventMI.getAccessibleContext().setAccessibleDescription("Search Protocol Event");
		searchDefEventMI.addActionListener(this);
		searchMenu.add(searchDefEventMI);
		
		queryMenu = new JMenu("Query");
		menuBar.add(queryMenu);
		
		whyNotEventMI = new JMenuItem("Why Not");
		whyNotEventMI.getAccessibleContext().setAccessibleDescription("Why Event does not happen?");
		whyNotEventMI.addActionListener(this);
		queryMenu.add(whyNotEventMI);

		argoMenu = new JMenu("Argo");
		argoMenu.getAccessibleContext().setAccessibleDescription(
		        "");
		menuBar.add(argoMenu);
		
		overrideDefEventMI = new JMenuItem("Override P-Event");
		overrideDefEventMI.getAccessibleContext().setAccessibleDescription(
		        "Override a Protocol Event in Argo with current info");
		overrideDefEventMI.addActionListener(this);
		argoMenu.add(overrideDefEventMI);
		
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
		UIComponent evttempidcomp = uicomp.findSubComponent(EventTemplateHelper.UI_ID_EVENT_TEMPLATE_ID);
		if ((evttempidcomp==null) || (evttempidcomp.getTextFromValueUIObject()==null)){
			JOptionPane.showMessageDialog(this, "No event template ID is defined");
			return;						
		}
		PlainParameterList plst = uicomp.getAllLeafComponentsFromUI();

		UICommand uicmd = new UICommand(UICommand.ARGO_OVERRIDE_EVT_TEMPLATE, plst);
		parentDialog.sendCommandToArgo(uicmd);		
	}
	
	public void copyEventUIComponent(UIComponent evtuicomp){		
		toolPanel.getInputEventDetailPanel().reset();		
		toolPanel.getInputEventDetailPanel().copyEventUIComponent(evtuicomp);		
	}

	/* (non-Javadoc)
	 * @see java.awt.event.ActionListener#actionPerformed(java.awt.event.ActionEvent)
	 */
	public void actionPerformed(ActionEvent e) {
		// set busy cursor
		Cursor oldCursor = parentDialog.getCursor();				
		parentDialog.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
		
		if (e.getSource()==overrideDefEventMI){
			commandToArgoOverrideDefEvent();
		} else if (e.getSource()==searchAnaEventMI){
			AnalyzerEventMask eventMask = toolPanel.getAnalyzerEventMask();
			parentDialog.searchEvent(eventMask, toolPanel.getSortIndex());
		} else if (e.getSource()==searchDefEventMI){
			parentDialog.searchTransition(
					toolPanel.getInputEventDetailPanel().getEventUIComponent().getAllLeafComponentsFromUI());
		}
		else if (e.getSource()==whyNotEventMI){ 
			AnalyzerEventMask eventMask = toolPanel.getAnalyzerEventMask();
			parentDialog.whyNotEvent(eventMask);
		} else if (e.getSource()==resetMI) toolPanel.reset();
			
		// normal cursor		
		parentDialog.setCursor(oldCursor);
	}
}
