package panoply.apps.analyzer.GUI.panel.eventdetail;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;

import panoply.apps.analyzer.GUI.Constant;
import analyzer.*;
import analyzer.event.*;
import analyzer.object.AnalyzerPreConditionWrapperObject;
import analyzer.utils.ComponentIndices;

public class SearchEventDetailPanel extends EventDetailPanel implements ActionListener {
	/**
	 * 
	 */
	private static final long serialVersionUID = -8449885045965243223L;

	JComponent parentDialog = null;
	
	JButton addConditionButton=null;

	// list contained all precondition objects of the event to be searched for
	Vector<UIComponent> preconditionUIComponentList = new Vector<UIComponent>();
	
	public SearchEventDetailPanel(int width, int height){
		super();

        GridBagConstraints c = new GridBagConstraints();
    	c.anchor = GridBagConstraints.CENTER;
    	c.gridwidth = GridBagConstraints.REMAINDER; //next-to-last
    	c.fill = GridBagConstraints.NONE;      //reset to default
    	c.weightx = 0.0;                       //reset to default
    	
		addConditionButton = new JButton("Add PreCondition Object");
		addConditionButton.setActionCommand(Constant.ADD_PRE_COND_CMD);
		addConditionButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		addConditionButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		addConditionButton.addActionListener(this);
		addConditionButton.setToolTipText("Click to add a condition");
		add(addConditionButton, c);
		Dimension dimen = new Dimension(width, height);
		// setMinimumSize(dimen);
		// setPreferredSize(dimen);
	}
	
	public void setParentDialog(JComponent parentdialog){
		parentDialog = parentdialog;
	}
	
	public Vector<UIComponent> getPreconditionUIComponentList(){
		return preconditionUIComponentList;
	}
	
	/**
	 * Add a contraint to the precondition object list to the search
	 * 
	 */
	public void addAPreConditionUIComponent(){
		try {
			UIComponent preCondUIComp = AnalyzerPreConditionWrapperObject.getLongStaticUIComponent(
					JLabel.class,
					JTextField.class);
			preconditionUIComponentList.add(preCondUIComp);
			addUIComponent(preCondUIComp);
			parentDialog.updateUI();
		} catch (Exception exp){
			System.out.println(exp);
		}
	}
	
	/**
	 * Add a contraint to the precondition object list to the search
	 * 
	 */
	public void removeAllPreConditionUIComponents(){
		for (int i=0; i<preconditionUIComponentList.size(); i++){
			removeUIComponent(preconditionUIComponentList.get(i));
		}
		preconditionUIComponentList.removeAllElements();
	}
	
	public void reset(){
		resetEventUIComponent(eventUIComponent);
		removeAllPreConditionUIComponents();
		parentDialog.updateUI();
	}
	
	/*
	public void updateFromDynamicComponent(Vector<ComponentIndices> comps){
		if (comps==null) return;
		for (int i=0; i<comps.size(); i++){
			ComponentIndices comp = comps.get(i);
			if (comp==null) continue;
			Object val = comp.getValue();
			if (val==null) return;
			if (val instanceof Vector){
				updateFromDynamicComponent((Vector<ComponentIndices>) val);	// recursively
			} else {
		        GridBagConstraints c = new GridBagConstraints();
				Object[] pairnamevalue = (Object[]) val;
				JLabel label = new JLabel(pairnamevalue[0] + " : ");
				label.setName(pairnamevalue[0].toString());
	        	c.anchor = GridBagConstraints.EAST;
	        	c.gridwidth = GridBagConstraints.RELATIVE; //next-to-last
	        	c.fill = GridBagConstraints.NONE;      //reset to default
	        	c.weightx = 0.0;                       //reset to default
	        	add(label, c);
				dynLabels.add(label);
				
				JTextField tfield = (JTextField) pairnamevalue[1];
	        	c.gridwidth = GridBagConstraints.REMAINDER;     //end row
	        	c.fill = GridBagConstraints.HORIZONTAL;
	        	c.weightx = 1.0;
	        	tfield.setText("");
	        	add(tfield, c);
	        	dynFields.add(tfield);
	        	// System.out.println(pairnamevalue[0] + "---" + pairnamevalue[1]);
			} // else
		} // for
	}
	*/
	
	public void actionPerformed(ActionEvent e) {
		// TODO Auto-generated method stub
		if (Constant.ADD_PRE_COND_CMD.equals(e.getActionCommand())){
			addAPreConditionUIComponent();			
		}
	}
}