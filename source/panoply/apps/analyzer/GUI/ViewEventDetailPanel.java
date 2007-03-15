package panoply.apps.analyzer.GUI;

import javax.swing.BorderFactory;
import java.awt.event.*;
import analyzer.event.*;

public class ViewEventDetailPanel extends EventDetailPanel implements MouseListener{
	AnalyzerViewer parentDialog = null;
	
	public ViewEventDetailPanel(AnalyzerViewer parentdialog){
		super();
		
		parentDialog = parentdialog;
		
		setBorder(
	            BorderFactory.createCompoundBorder(
	                    BorderFactory.createCompoundBorder(
	                                    BorderFactory.createTitledBorder("Event Detail"),	                                    BorderFactory.createEmptyBorder(5,5,5,5)),
	                                    getBorder()));
        for (int i=0; i<eventFields.length; i++){
        	eventFields[i].setEditable(false);
        	// eventFields[i].addMouseListener(this);
        }

        for (int i=0; i<eventTagLabels.length; i++){
        	eventTagLabels[i].addMouseListener(this);
        }
	}
	
	public void updateFromEvent(AnalyzerEvent anaevent){
		if (anaevent==null) return;
		String[] values = anaevent.getComponentValues(super.eventComponentIndices);
		for (int i=0; i<eventFields.length; i++){
			if (values[i]!=null) eventFields[i].setText(values[i]);
			else eventFields[i].setText("");
		}
	}

	public void mouseClicked(MouseEvent e) {
		// TODO Auto-generated method stub
		if (e.getClickCount()==2) {
			for (int i=0; i<eventTagLabels.length; i++){
				if (e.getSource()==eventTagLabels[i]) {					
					parentDialog.getSearchPanel().setEventDetail(super.eventComponentIndices[i], eventFields[i].getText());
					break;
				} // find the corresponding JLabel being double clicked
			}
		} // double clicked
		
	}

	public void mouseEntered(MouseEvent e) {
		// TODO Auto-generated method stub
		
	}

	public void mouseExited(MouseEvent e) {
		// TODO Auto-generated method stub
		
	}

	public void mousePressed(MouseEvent e) {
		// TODO Auto-generated method stub
		
	}

	public void mouseReleased(MouseEvent e) {
		// TODO Auto-generated method stub
		
	}
}
