package analyzer.gui.internalframe;

import java.util.HashSet;

import javax.swing.JInternalFrame;

import analyzer.gui.panel.treepanel.execution.ObjectTypePanel;
import analyzer.object.AnalyzerObjectTypeHashMap;


public class ObjectTypeInternalFrame extends JInternalFrame{

	/**
	 * 
	 */
	private static final long serialVersionUID = -8872288038611727315L;
	
	ObjectTypePanel objectTypePanel;
	
	public ObjectTypeInternalFrame(){
		super("Object Types",
				true,	// resizable
				false,	// closable
				true,	// maximizable
				true	// iconifiable
				);

		objectTypePanel = new ObjectTypePanel();
		add(objectTypePanel);
		setSize(500, 400);
	}
	
	public void setObjectTypeTree(
			AnalyzerObjectTypeHashMap<HashSet<String>> objectTypeMap){
		objectTypePanel.setObjectTypeTree(objectTypeMap);
	}
}
