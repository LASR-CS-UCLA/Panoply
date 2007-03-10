package panoply.apps.analyzer.GUI;

import java.awt.event.ActionListener;
import java.awt.event.MouseListener;
import javax.swing.JPanel;

public class LogTreePanel extends TreePanel{
	public static final String EMPTY_EVENT_ROOT_NODE = "0 event";

	public LogTreePanel(AnalyzerViewer parentdialog) { 
		super(parentdialog, Constant.EMPTY_SELECTED_LOG_FILE_ROOT_NODE);
	}
	
}
