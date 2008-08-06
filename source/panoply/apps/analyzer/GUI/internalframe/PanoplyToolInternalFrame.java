package panoply.apps.analyzer.GUI.internalframe;

import java.awt.Cursor;
import java.awt.event.ActionEvent;

import javax.swing.JMenu;
import javax.swing.JMenuItem;

import analyzer.event.AnalyzerEventConditionMask;
import analyzer.event.AnalyzerEventMask;
import analyzer.gui.AnalyzerFrame;
import analyzer.gui.internalframe.ToolInternalFrame;
import analyzer.gui.panel.ToolPanel;

import panoply.apps.analyzer.PanoplyApplicationSpecificModule;
import panoply.apps.analyzer.event.EventToDrop;

public class PanoplyToolInternalFrame extends ToolInternalFrame{
	/**
	 * 
	 */
	private static final long serialVersionUID = -4178989029617703385L;
	PanoplyApplicationSpecificModule panoplyModule = null;
	
	// UI components
	JMenu panoplyMenu;
	JMenuItem dropEventMI;
	JMenuItem undropEventMI;
	
	ToolPanel toolPanel;
	// End of UI components
	
	public PanoplyToolInternalFrame(AnalyzerFrame parent, PanoplyApplicationSpecificModule panoplymodule){
		super(parent);	
		
		panoplyModule = panoplymodule;
			
		// add Panoply menu bar
		panoplyMenu = new JMenu("Panoply");
		menuBar.add(panoplyMenu);
		
		dropEventMI = new JMenuItem("Drop Panoply Event");
		dropEventMI.getAccessibleContext().setAccessibleDescription("Request panoply to drop an event");
		dropEventMI.addActionListener(this);
		panoplyMenu.add(dropEventMI);
		
		undropEventMI = new JMenuItem("UnDrop Panoply Event");
		undropEventMI.getAccessibleContext().setAccessibleDescription("Request panoply to undrop an event");
		undropEventMI.addActionListener(this);
		panoplyMenu.add(undropEventMI);
		
		// may need to repaint here
		
		// setJMenuBar(menuBar);		// put setJMenuBar after finishing setting up all the menuitem		
	}

	/* (non-Javadoc)
	 * @see analyzer.gui.internalframe.ToolInternalFrame#actionPerformed(java.awt.event.ActionEvent)
	 */
	public void actionPerformed(ActionEvent e) {
		super.actionPerformed(e);
		// set busy cursor
		Cursor oldCursor = parentDialog.getCursor();				
		parentDialog.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
		
		if (e.getSource()==dropEventMI){
			AnalyzerEventConditionMask eventMask = toolPanel.getAnalyzerEventMask();
			parentDialog.printStatus("Send request to drop events...");
			panoplyModule.dropEvent(new EventToDrop(eventMask));
			parentDialog.printlnStatus("Done");	
		} else if (e.getSource()==undropEventMI){
			AnalyzerEventConditionMask eventMask = toolPanel.getAnalyzerEventMask();
			parentDialog.printStatus("Send request to UNdrop events...");
			panoplyModule.undropEvent(new EventToDrop(eventMask));
			parentDialog.printlnStatus("Done");			
		}
			
		// normal cursor		
		parentDialog.setCursor(oldCursor);
	}
}
