package analyzer.gui.internalframe;

import java.util.Vector;

import javax.swing.JInternalFrame;

import analyzer.gui.panel.treepanel.execution.LogFileInfoPanel;
import analyzer.log.LogDescriptor;

public class LogFileInfoInternalFrame extends JInternalFrame{
	/**
	 * 
	 */
	private static final long serialVersionUID = 1698117991197407592L;
	
	LogFileInfoPanel logFileInfoPanel;
	
	public LogFileInfoInternalFrame(){
		super("Log Files",
				true,	// resizable
				false,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		logFileInfoPanel = new LogFileInfoPanel();
		add(logFileInfoPanel);
		setSize(500, 400);
	}

	public void setLogFileInfoTree(Vector<LogDescriptor> ldv){
		logFileInfoPanel.setLogFileInfoTree(ldv);
	}
}
