package panoply.apps.analyzer.GUI.panel.tabtree.execution;

import javax.swing.tree.*;
import java.util.*;

import panoply.apps.analyzer.GUI.AnalyzerViewer;
import panoply.apps.analyzer.GUI.panel.*;
import panoply.apps.analyzer.GUI.panel.tabtree.TreePanel;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import analyzer.*;
import analyzer.event.*;
import analyzer.object.AnalyzerConditionWrapperObject;
import analyzer.object.AnalyzerObject;
import analyzer.utils.ToStringWrapper;

/**
/**
 * @author Nam Nguyen
 * 
 * Display trace of an event as links to the original path (in tree form)
 *
 */
public class EventTracePanel extends TreePanel{

	/**
	 * 
	 */
	private static final long serialVersionUID = 8230620227442003357L;

	public EventTracePanel(AnalyzerViewer parentdialog) {
		super(parentdialog, EMPTY_EVENT_ROOT_NODE);
	}    
	
	public void updateEventInstanceTree(PanoplyAnalyzerEvent tracedanaevent,
			boolean isprecond,
			int traceLevelOption){
		DefaultTreeModel treeModel = (DefaultTreeModel) getTree().getModel();
		DefaultMutableTreeNode topnode;
		
		Vector<AnalyzerObject> topobjlst = new Vector<AnalyzerObject>();
		topobjlst.add(tracedanaevent);
		Vector<AnalyzerObject> processedobjlst = new Vector<AnalyzerObject>();
		HashMap<AnalyzerObject, DefaultMutableTreeNode> implicitcreatormap = new HashMap();
		processedobjlst.add(tracedanaevent);
		
		topnode = new DefaultMutableTreeNode();
		treeModel.setRoot(topnode);
		
		while (topobjlst.size()>0){
			AnalyzerObject anaobj = topobjlst.remove(0);
			addObjectRecursively (anaobj, processedobjlst, treeModel, 
					topnode, isprecond, traceLevelOption, implicitcreatormap);
		} // while
		

		topnode.setUserObject(processedobjlst.size()-1 + " conditional objects");
		treeModel.reload();
	}
	
	public void addObjectRecursively(AnalyzerObject anaobj,
			Vector<AnalyzerObject> processedobjlst, 
			DefaultTreeModel treeModel, DefaultMutableTreeNode parentnode,
			boolean isprecond, int traceLevelOption, 
			HashMap<AnalyzerObject, DefaultMutableTreeNode> implicitcreatormap){
		DefaultMutableTreeNode curnode = new DefaultMutableTreeNode();
		curnode.setUserObject(new ToStringWrapper(anaobj.getDisplayTitle(), anaobj));
		
		treeModel.insertNodeInto(curnode, parentnode, parentnode.getChildCount());
		if (anaobj instanceof AnalyzerEvent){
			AnalyzerEvent causedanaevent = (AnalyzerEvent) anaobj;
			// if trace precond then check if contained precond
			// else if trace postcond then check if contained postcond
			if ((isprecond && causedanaevent.isContainedAnyDirectPreCondEvent())  ||
					(!isprecond && causedanaevent.isContainedAnyDirectPostCondEvent())){
				Vector<AnalyzerConditionWrapperObject> condlst = null;
				if (isprecond){
					switch (traceLevelOption){
					case SelectedEventPanel.TRACE_COMBO_ALL_LEVEL:
						condlst = causedanaevent.getDirectPreCondEventWrapperList();
						break;
					case SelectedEventPanel.TRACE_COMBO_1_LEVEL:
						HierachyAnalyzerConditionWrapperList hierachywrapperlst = causedanaevent.getHierachyDirectPreCondEventWrapperList();
						if (hierachywrapperlst!=null) condlst = hierachywrapperlst.getHighestLevelConditionWrapper();
						break;
					}
				} else{
					switch (traceLevelOption){
					case SelectedEventPanel.TRACE_COMBO_ALL_LEVEL:
						condlst = causedanaevent.getDirectPostCondEventWrapperList();
						break;
					case SelectedEventPanel.TRACE_COMBO_1_LEVEL:
						HierachyAnalyzerConditionWrapperList hierachywrapperlst = causedanaevent.getHierachyDirectPostCondEventWrapperList();
						if (hierachywrapperlst!=null) condlst = hierachywrapperlst.getHighestLevelConditionWrapper();
						break;
					}
				}
				
				if (condlst==null) return;
				
				for (int i=0; i<condlst.size(); i++){
					AnalyzerConditionWrapperObject condobj = condlst.get(i);
					if (condobj==null) continue;  // should not happen though
					AnalyzerObject realcondobj = condobj.getConditionObject();
					if (realcondobj==null){
						// missing object, can't trace back on this one
						DefaultMutableTreeNode childnode = new DefaultMutableTreeNode();
						childnode.setUserObject(new ToStringWrapper("Missing node", null));
						treeModel.insertNodeInto(childnode, curnode, curnode.getChildCount());
							
					} else if (!processedobjlst.contains(realcondobj)){
						processedobjlst.add(realcondobj);
						addObjectRecursively(realcondobj, processedobjlst, treeModel, 
								curnode, isprecond, traceLevelOption,
								implicitcreatormap);						
					} else {
						// seen this condobj before --> multiple obj are caused by this guy
						// show the fake node here since the real node already added 
						
						DefaultMutableTreeNode fakechildnode = new DefaultMutableTreeNode();
						fakechildnode.setUserObject(new ToStringWrapper("REP ** " + realcondobj.getDisplayTitle(), realcondobj));						
						treeModel.insertNodeInto(fakechildnode, curnode, curnode.getChildCount());						
					}
				} // for
			} // if event contained precondition
		} // if anaobj is analyzerevent		
	} // addObjectRecursively
}
