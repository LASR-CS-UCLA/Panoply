package panoply.apps.analyzer.GUI.internalframe;

import java.awt.Dimension;

import javax.swing.JInternalFrame;
import javax.swing.JScrollPane;

import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.ToolPanel;

public class ToolInternalFrame extends JInternalFrame{
	/**
	 * 
	 */
	private static final long serialVersionUID = -4178989029617703385L;
	AnalyzerViewer parentDialog;
	ToolPanel searchPanel;
	public ToolInternalFrame(AnalyzerViewer parent){
		super("Event Search/Debug",
				true,	// resizable
				false,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		parentDialog = parent;		
		searchPanel = new ToolPanel(parentDialog);		
		JScrollPane scrollPane = new JScrollPane(searchPanel);
        scrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        add(scrollPane);
        Dimension searchPanelPreferredSize = searchPanel.getPreferredSize();
        setSize(searchPanelPreferredSize.width + 30, 
        		searchPanelPreferredSize.height + 45);
	}
	
	public ToolPanel getSearchPanel(){
		return searchPanel;
	}
}
