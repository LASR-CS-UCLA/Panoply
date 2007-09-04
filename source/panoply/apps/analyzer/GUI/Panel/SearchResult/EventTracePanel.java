package panoply.apps.analyzer.GUI.Panel.SearchResult;

import javax.swing.*;
import javax.swing.tree.*;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.util.*;
import java.awt.event.*;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.GUI.AnalyzerViewer;
import analyzer.*;
import analyzer.event.*;
import analyzer.utils.ToStringWrapper;

/**
/**
 * @author Nam Nguyen
 * 
 * Display trace of an event as links to the original path (in tree form)
 *
 */
public class EventTracePanel extends EventTreePanel{

	/**
	 * 
	 */
	private static final long serialVersionUID = 8230620227442003357L;

	public EventTracePanel(AnalyzerViewer parentdialog) {
		super(parentdialog);
	}    
	
	public void updateEventInstanceTree(PanoplyAnalyzerEvent tracedanaevent,
			boolean isprecond){
		DefaultTreeModel treeModel = (DefaultTreeModel) tree.getModel();
		DefaultMutableTreeNode topnode, curnode;
		
		Vector<AnalyzerObject> topobjlst = new Vector<AnalyzerObject>();
		topobjlst.add(tracedanaevent);
		Vector<AnalyzerObject> processedobjlst = new Vector<AnalyzerObject>();
		processedobjlst.add(tracedanaevent);
		
		topnode = new DefaultMutableTreeNode();
		treeModel.setRoot(topnode);
		
		while (topobjlst.size()>0){
			AnalyzerObject anaobj = topobjlst.remove(0);
			addObjectRecursively (anaobj, processedobjlst, treeModel, topnode, isprecond);
		} // while
		

		topnode.setUserObject(processedobjlst.size()-1 + " conditional objects");
		treeModel.reload();
	}
	
	public void addObjectRecursively(AnalyzerObject anaobj,
			Vector<AnalyzerObject> processedobjlst, 
			DefaultTreeModel treeModel, DefaultMutableTreeNode parentnode,
			boolean isprecond
			){
		DefaultMutableTreeNode curnode = new DefaultMutableTreeNode();
		curnode.setUserObject(new ToStringWrapper(anaobj.getDisplayTitle(), anaobj));
		
		treeModel.insertNodeInto(curnode, parentnode, parentnode.getChildCount());
		if (anaobj instanceof AnalyzerEvent){
			AnalyzerEvent causedanaevent = (AnalyzerEvent) anaobj;
			// if trace precond then check if contained precond
			// else if trace postcond then check if contained postcond
			if ((isprecond && causedanaevent.isContainedAnyDirectPreCondEvent())  ||
					(!isprecond && causedanaevent.isContainedAnyDirectPostCondEvent())){
				Vector<AnalyzerPreConditionObject> condlst;
				if (isprecond) condlst = causedanaevent.getDirectPreCondEventWrapperList();
				else condlst = causedanaevent.getDirectPostCondEventWrapperList();
				
				for (int i=0; i<condlst.size(); i++){
					AnalyzerPreConditionObject condobj = condlst.get(i);
					if (condobj==null) continue;  // should not happen though
					AnalyzerObject realcondobj = condobj.getConditionObject();
					if (realcondobj==null){
						// missing object, can't trace back on this one
						DefaultMutableTreeNode childnode = new DefaultMutableTreeNode();
						childnode.setUserObject(new ToStringWrapper(realcondobj.getAnalyzerObjectState().toLogString(), realcondobj));
						treeModel.insertNodeInto(childnode, curnode, curnode.getChildCount());
							
					} else if (!processedobjlst.contains(realcondobj)){
						processedobjlst.add(realcondobj);
						addObjectRecursively(realcondobj, processedobjlst, treeModel, curnode, isprecond);
						//if (realcondobj instanceof AnalyzerEvent){
							
							/*
							AnalyzerEvent condevent = (AnalyzerEvent)realcondobj;							
							if (!condevent.isContainedPreCond() || 
									(condevent.getPreCondEventList().size()==1)){
								addObjectRecursively(condevent, processedobjlst, topobjlst, treeModel, curnode);
							} else {
								DefaultMutableTreeNode childnode = new DefaultMutableTreeNode();
								childnode.setUserObject(new ToStringWrapper(condevent.getDisplayTitle(), condevent));
								treeModel.insertNodeInto(childnode, curnode, curnode.getChildCount());
									
								topobjlst.add(condevent);
							}
							*/
						//	addObjectRecursively(realcondobj, processedobjlst, treeModel, curnode, isprecond);
							
						//} else{
							// condition object is not a real analyzer event, it could be some object
							// System.out.println("Cond obj is not type AnalyzerEvent " + realcondobj);
						//	addObjectRecursively(realcondobj, processedobjlst, treeModel, curnode, isprecond);							
						// }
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
