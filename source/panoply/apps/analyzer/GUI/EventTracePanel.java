package panoply.apps.analyzer.GUI;

import javax.swing.*;
import javax.swing.tree.*;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.util.*;
import java.awt.event.*;

import panoply.apps.analyzer.*;
import analyzer.*;
import analyzer.event.*;
import analyzer.utils.ToStringWrapper;

/**
/**
 * @author Nam Nguyen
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
	
	public void updateEventInstanceTree(PanoplyAnalyzerEvent tracedanaevent){
		DefaultTreeModel treeModel = (DefaultTreeModel) eventTree.getModel();
		DefaultMutableTreeNode topnode, curnode;
		
		Vector<AnalyzerObject> topobjlst = new Vector<AnalyzerObject>();
		topobjlst.add(tracedanaevent);
		Vector<AnalyzerObject> processedobjlst = new Vector<AnalyzerObject>();
		processedobjlst.add(tracedanaevent);
		
		topnode = new DefaultMutableTreeNode();
		treeModel.setRoot(topnode);
		
		while (topobjlst.size()>0){
			AnalyzerObject anaobj = topobjlst.remove(0);
			curnode = new DefaultMutableTreeNode();
			curnode.setUserObject(new ToStringWrapper(anaobj.getDisplayTitle(), anaobj));
			
			treeModel.insertNodeInto(curnode, topnode, topnode.getChildCount());
			if (anaobj instanceof AnalyzerEvent){
				AnalyzerEvent causedanaevent = (AnalyzerEvent) anaobj;
				Vector<AnalyzerPreConditionObject> precondlst = causedanaevent.getPreCondEventList();
				if ((precondlst!=null) && (precondlst.size()>0)){
					for (int i=0; i<precondlst.size(); i++){
						AnalyzerPreConditionObject condobj = precondlst.get(i);
						if (condobj==null) continue;  // should not happen though
						if (condobj.getConditionObject()==null){
							// missing
						} else if (!processedobjlst.contains(condobj.getConditionObject())){
							processedobjlst.add(condobj.getConditionObject());
							topobjlst.add(condobj.getConditionObject());
							DefaultMutableTreeNode childnode = new DefaultMutableTreeNode();
							childnode.setUserObject(new ToStringWrapper(condobj.getConditionObject().getDisplayTitle(), condobj.getConditionObject()));
							treeModel.insertNodeInto(childnode, curnode, curnode.getChildCount());
						}
					}
				} // if
			} // if
		} // while
	}
}
