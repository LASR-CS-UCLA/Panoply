package panoply.apps.analyzer.GUI.InternalFrame;

import java.awt.Dimension;
import javax.swing.JInternalFrame;
import javax.swing.JScrollPane;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.ManipulateEventPanel;

public class ManipulateEventInternalFrame extends JInternalFrame{
	/**
	 * 
	 */
	private static final long serialVersionUID = -6552710967940097260L;
	AnalyzerViewer parentDialog;
	ManipulateEventPanel selectedEventPanel;
	public ManipulateEventInternalFrame(AnalyzerViewer parent){
		super("Event Information Detail",
				true,	// resizable
				false,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		parentDialog = parent;
		
		selectedEventPanel = new ManipulateEventPanel(parentDialog);
		
		JScrollPane scrollPane = new JScrollPane(selectedEventPanel);
        scrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        add(scrollPane);
	}
	
	public ManipulateEventPanel getSelectedEventPanel(){
		return selectedEventPanel;
	}
}
