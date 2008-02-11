package panoply.apps.analyzer.GUI.internalframe;

import javax.swing.JInternalFrame;

import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.treepanel.execution.LogFileInfoPanel;
import panoply.apps.analyzer.log.PanoplyLogDescriptorList;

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

	public void setLogFileInfoTree(PanoplyLogDescriptorList ldl){
		logFileInfoPanel.setLogFileInfoTree(ldl);
	}
}
