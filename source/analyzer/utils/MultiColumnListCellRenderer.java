package analyzer.utils;

import javax.swing.*;
import panoply.apps.analyzer.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.PanoplyLogDescriptor;
import panoply.apps.analyzer.PanoplyLogFragmentDescriptor;
import java.awt.*;
import java.util.*;

public class MultiColumnListCellRenderer extends JPanel implements ListCellRenderer {

	/**
	 * 
	 */
	private static final long serialVersionUID = -2211431623440203975L;
	
	Vector<JLabel> columnLabelList;
	
	public MultiColumnListCellRenderer(int numColumn){
		GridBagLayout gridbag = new GridBagLayout();
		GridBagConstraints gridbagconstraints = new GridBagConstraints();
		setLayout(gridbag);
		gridbagconstraints.fill = GridBagConstraints.BOTH;
		gridbagconstraints.weightx = 1.0;
		gridbagconstraints.insets = new Insets(1,1,1,1);
		
		// setLayout(new GridLayout(1, numColumn));
		columnLabelList = new Vector(numColumn);
		for (int i=0; i<numColumn; i++){
			JLabel label = new JLabel();
			label.setOpaque(true);
			columnLabelList.add(label);
			gridbag.setConstraints(label, gridbagconstraints);
			add(label);
		}
	}
	
	public JLabel getColumnLabel(int i){
		return columnLabelList.get(i);
	}
	
	public void drawCell(JList list, boolean isSelected){
		Color bgColor, fgColor;
		if (isSelected) {
			bgColor = list.getSelectionBackground();
			fgColor = list.getSelectionForeground();
		} else {
			bgColor = list.getBackground();
			fgColor = list.getForeground();			
		}
		
		for (int i=0; i<columnLabelList.size(); i++){
			columnLabelList.get(i).setBackground(bgColor);
			columnLabelList.get(i).setForeground(fgColor);
		}
		
		setEnabled(list.isEnabled());
		setFont(list.getFont());
	}
	
	public Component getListCellRendererComponent(JList list, Object value, int index, 
			boolean isSelected, boolean cellHasFocus){
		if (value instanceof ToStringWrapper){
			ToStringWrapper wrapper = (ToStringWrapper) value;
			for (int i=0; i<columnLabelList.size(); i++){
				getColumnLabel(i).setText(wrapper.toString(i));
			}
		} else {
			for (int i=0; i<columnLabelList.size(); i++){
				getColumnLabel(i).setText(value.toString());
			}			
		} 
		drawCell(list, isSelected);
		return this;
	}
}
