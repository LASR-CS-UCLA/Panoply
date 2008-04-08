package analyzer.gui.panel.treepanel.execution;

import javax.swing.tree.*;


import java.util.*;

import analyzer.*;
import analyzer.event.*;
import analyzer.gui.internalframe.EventInformationDetailInternalFrame;
import analyzer.gui.panel.treepanel.TreePanel;
import analyzer.object.AnalyzerConditionWrapperObject;
import analyzer.object.AnalyzerObject;
import analyzer.object.HierachyAnalyzerConditionWrapperList;
import analyzer.utils.ToStringWrapper;

/**
/**
 * @author Nam Nguyen
 * 
 * Display trace of an event as links to the original path (in tree form)
 *
 */
public class EventCausalChainPanel extends TreePanel{

	/**
	 * 
	 */
	private static final long serialVersionUID = 8230620227442003357L;

	public EventCausalChainPanel() {
		super(EMPTY_EVENT_ROOT_NODE);
	}    
	
	public void setEventInstanceTree(AnalyzerEvent tracedanaevent,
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
		// System.out.println("Adding " + anaobj.getDisplayTitle());
		
		treeModel.insertNodeInto(curnode, parentnode, parentnode.getChildCount());
		if (anaobj instanceof AnalyzerEvent){
			AnalyzerEvent causedanaevent = (AnalyzerEvent) anaobj;
			Vector<AnalyzerConditionWrapperObject>[] condlst = new Vector[2];
			condlst[0] = null;
			condlst[1] = null;
			// if trace precond then check if contained precond
			if (isprecond && causedanaevent.isContainedAnyDirectPreCondEvent()){
				if (causedanaevent.isContainedAnyImplicitCreatorPreCondEvent()){
					condlst[1] = causedanaevent.getImplicitCreatorPreCondEventWrapperList().getAllConditionWrapper();
				}
				switch (traceLevelOption){
				case EventInformationDetailInternalFrame.TRACE_COMBO_ALL_LEVEL:
					condlst[0] = causedanaevent.getDirectPreCondEventWrapperList().getAllConditionWrapper();
					break;
				case EventInformationDetailInternalFrame.TRACE_COMBO_1_LEVEL:
					HierachyAnalyzerConditionWrapperList hierachywrapperlst = causedanaevent.getHierachyDirectPreCondEventWrapperList();
					if (hierachywrapperlst!=null) condlst[0] = hierachywrapperlst.getHighestLevelConditionWrapper();
					break;
				}
			} else if ((!isprecond) && causedanaevent.isContainedAnyDirectPostCondEvent()){
				if (causedanaevent.isContainedAnyImplicitCreatorPostCondEvent()){
					condlst[1] = causedanaevent.getImplicitCreatorPostCondEventWrapperList().getAllConditionWrapper();
				}
				// else if trace postcond then check if contained postcond
				switch (traceLevelOption){
				case EventInformationDetailInternalFrame.TRACE_COMBO_ALL_LEVEL:
					condlst[0] = causedanaevent.getDirectPostCondEventWrapperList().getAllConditionWrapper();
					break;
				case EventInformationDetailInternalFrame.TRACE_COMBO_1_LEVEL:
					HierachyAnalyzerConditionWrapperList hierachywrapperlst = causedanaevent.getHierachyDirectPostCondEventWrapperList();
					if (hierachywrapperlst!=null) condlst[0] = hierachywrapperlst.getHighestLevelConditionWrapper();
					break;
				}
			}
			
			for (int condidx=0; condidx<2; condidx++){
				if (condlst[condidx]!=null){				
					for (int i=0; i<condlst[condidx].size(); i++){
						AnalyzerConditionWrapperObject condobj = condlst[condidx].get(i);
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
							if (condidx==0){
								// only interested in normal precondition, not the implicit creator
								DefaultMutableTreeNode fakechildnode = new DefaultMutableTreeNode();
								fakechildnode.setUserObject(new ToStringWrapper("REP ** " + realcondobj.getDisplayTitle(), realcondobj));						
								treeModel.insertNodeInto(fakechildnode, curnode, curnode.getChildCount());			
							}
						}
					} // for
				} // if (condlst!=null)
			}
		} // if anaobj is analyzerevent		
		// System.out.println("Ending " + anaobj.getDisplayTitle());
	} // addObjectRecursively
}
