package panoply.apps.analyzer;

import javax.swing.*;
import java.awt.*;
import java.util.*;

public abstract class MultiColumnListCellRenderer extends JPanel implements ListCellRenderer {

	/**
	 * 
	 */
	private static final long serialVersionUID = -2211431623440203975L;
	
	Vector<JLabel> columnLabelList;
	
	public MultiColumnListCellRenderer(int numColumn){
		setLayout(new GridLayout(1, numColumn));
		columnLabelList = new Vector(numColumn);
		for (int i=0; i<numColumn; i++){
			JLabel label = new JLabel();
			label.setOpaque(true);
			columnLabelList.add(label);
			add(label);
		}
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
	
	public abstract Component getListCellRendererComponent(JList list, Object value, int index, 
			boolean isSelected, boolean cellHasFocus);
}
