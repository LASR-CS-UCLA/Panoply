package panoply.apps.analyzer.GUI.internalframe;

import java.awt.Dimension;
import javax.swing.JInternalFrame;
import javax.swing.JScrollPane;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.EventManipulationPanel;

public class EventManipulationInternalFrame extends JInternalFrame{
	/**
	 * 
	 */
	private static final long serialVersionUID = -6552710967940097260L;
	AnalyzerViewer parentDialog;
	EventManipulationPanel eventManipulationPanel;
	public EventManipulationInternalFrame(AnalyzerViewer parent){
		super("Event Information Detail",
				true,	// resizable
				false,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		parentDialog = parent;
		
		eventManipulationPanel = new EventManipulationPanel(parentDialog);
		
		JScrollPane scrollPane = new JScrollPane(eventManipulationPanel);
        scrollPane.setVerticalScrollBarPolicy(
                        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        add(scrollPane);
        Dimension preferredSize = scrollPane.getPreferredSize();
        setSize(preferredSize.width + 30, 
        		preferredSize.height + 45);
	}
	
	public EventManipulationPanel getEventManipulationPanel(){
		return eventManipulationPanel;
	}
}
