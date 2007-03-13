package panoply.apps.analyzer.GUI;

import javax.swing.BorderFactory;
import analyzer.event.*;

public class ViewEventDetailPanel extends EventDetailPanel {
	public ViewEventDetailPanel(){
		super();
		setBorder(
	            BorderFactory.createCompoundBorder(
	                    BorderFactory.createCompoundBorder(
	                                    BorderFactory.createTitledBorder("Event Detail"),	                                    BorderFactory.createEmptyBorder(5,5,5,5)),
	                                    getBorder()));
        for (int i=0; i<eventFields.length; i++){
        	eventFields[i].setEditable(false);
        	// eventFields[i].addMouseListener(this);
        }
	}
	
	public void updateEvent(AnalyzerEvent anaevent){
		if (anaevent==null) return;
		String[] fields = anaevent.getDisplayFields();
		for (int i=0; i<eventFields.length; i++){
			if (fields[i]!=null) eventFields[i].setText(fields[i]);
			else eventFields[i].setText("");
		}
	}
}
