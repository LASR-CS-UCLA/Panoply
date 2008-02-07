package panoply.apps.analyzer.GUI.panel.treepanel.execution;

import javax.swing.tree.*;
import java.util.*;

import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.*;
import panoply.apps.analyzer.GUI.panel.treepanel.TreePanel;
import analyzer.*;
import analyzer.event.*;
import analyzer.object.AnalyzerConditionWrapperObject;
import analyzer.object.AnalyzerObject;
import analyzer.utils.ToStringWrapper;

public class EventCausalHierarchyPanel extends TreePanel{
	/**
	 * 
	 */
	private static final long serialVersionUID = 4288339415144338990L;

	public EventCausalHierarchyPanel(AnalyzerViewer parentdialog) {
		super(parentdialog, EMPTY_EVENT_ROOT_NODE);
	}    
	
	public void updateEventInstanceTree(AnalyzerEvent anaevent,
			int direction){

		Vector<AnalyzerConditionWrapperObject> conditionlst = null;
		
		switch (direction){
		case ManipulateEventPanel.DIRECTION_COMBO_BACKWARD:
			HierachyAnalyzerConditionWrapperList hierachywrapperlst = anaevent.getHierachyDirectPreCondEventWrapperList();
			if (hierachywrapperlst!=null) conditionlst = hierachywrapperlst.getHighestLevelConditionWrapper();
			break;
		case ManipulateEventPanel.DIRECTION_COMBO_FORWARD:
			hierachywrapperlst = anaevent.getHierachyDirectPostCondEventWrapperList();
			if (hierachywrapperlst!=null) conditionlst = hierachywrapperlst.getHighestLevelConditionWrapper();
			break;
		}
		
		DefaultTreeModel treeModel = (DefaultTreeModel) getTree().getModel();
		DefaultMutableTreeNode topnode;
		
		Vector<AnalyzerObject> topobjlst = new Vector<AnalyzerObject>();
		topobjlst.add(anaevent);
		
		topnode = new DefaultMutableTreeNode();
		topnode.setUserObject(new ToStringWrapper(anaevent.getDisplayTitle(), anaevent));		
		treeModel.setRoot(topnode);
		
		if (conditionlst!=null){
			for (int i=0; i<conditionlst.size(); i++){
				DefaultMutableTreeNode childnode = createNode(conditionlst.get(i), treeModel);
				treeModel.insertNodeInto(childnode, topnode, topnode.getChildCount());
			}
		}
		
		treeModel.reload();
	}
	
	public DefaultMutableTreeNode createNode(AnalyzerConditionWrapperObject conditionWrapper,
			DefaultTreeModel treeModel){
		DefaultMutableTreeNode curnode = new DefaultMutableTreeNode();
		AnalyzerObject realConditionObject = conditionWrapper.getConditionObject(); 
		if (realConditionObject!=null){
			curnode.setUserObject(new ToStringWrapper(realConditionObject.getDisplayTitle(), realConditionObject));
		} else {
			curnode.setUserObject(new ToStringWrapper("Missing condition - " + conditionWrapper.toLogString(), null));
		}
		
		Vector<AnalyzerConditionWrapperObject> lowerlevelcondlst = conditionWrapper.getLowerLevelConditionList();
		if ((lowerlevelcondlst==null) || (lowerlevelcondlst.size()==0)) return curnode;
		
		for (int i=0; i<lowerlevelcondlst.size(); i++){
			DefaultMutableTreeNode childnode = createNode(lowerlevelcondlst.get(i), treeModel);
			treeModel.insertNodeInto(childnode, curnode, curnode.getChildCount());			
		}	
		
		return curnode;
	} // createNode
}
