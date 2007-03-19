package panoply.apps.analyzer.GUI.EventDetail;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;

import panoply.apps.analyzer.GUI.Constant;
import analyzer.*;

public class SearchEventDetailPanel extends EventDetailPanel implements ActionListener {
	JButton addConditionButton=null;
	public SearchEventDetailPanel(){
		super();
		
		addConditionButton = new JButton("Add Condition");
		addConditionButton.setActionCommand(Constant.ADD_COND_CMD);
		addConditionButton.setVerticalTextPosition(AbstractButton.BOTTOM);
		addConditionButton.setHorizontalTextPosition(AbstractButton.CENTER);    
		addConditionButton.addActionListener(this);
		addConditionButton.setToolTipText("Click to add a condition");
		add(addConditionButton);
	}
	
	public void addCondition(){
		try {
			Vector<ComponentIndices> compindices = AnalyzerPreConditionObject.getComponentIndices(JTextField.class);
		} catch (Exception exp){
			System.out.println(exp);
		}
	}
	
	public void actionPerformed(ActionEvent e) {
		// TODO Auto-generated method stub
		if (Constant.ADD_COND_CMD.equals(e.getActionCommand())){
			addCondition();			
		}
	}
}
