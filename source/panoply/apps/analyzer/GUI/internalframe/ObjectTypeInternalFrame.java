package panoply.apps.analyzer.GUI.internalframe;

import java.util.HashSet;

import javax.swing.JInternalFrame;

import analyzer.object.AnalyzerObjectTypeHashMap;

import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.treepanel.execution.ObjectTypePanel;

public class ObjectTypeInternalFrame extends JInternalFrame{

	/**
	 * 
	 */
	private static final long serialVersionUID = -8872288038611727315L;
	AnalyzerViewer parentDialog = null;
	
	ObjectTypePanel objectTypePanel;
	
	public ObjectTypeInternalFrame(AnalyzerViewer parentdialog){
		super("Object Types",
				true,	// resizable
				false,	// closable
				true,	// maximizable
				true	// iconifiable
				);
		parentDialog = parentdialog;

		objectTypePanel = new ObjectTypePanel(parentDialog);
		add(objectTypePanel);
	}
	
	public void setObjectTypeTree(
			AnalyzerObjectTypeHashMap<HashSet<String>> objectTypeMap){
		objectTypePanel.setObjectTypeTree(objectTypeMap);
	}
}
