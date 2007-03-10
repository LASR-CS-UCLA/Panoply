package panoply.apps.analyzer.GUI;

import javax.swing.*;
import java.awt.*;

import analyzer.event.*;

public class EventDetailPanel extends JPanel{
	JLabel[] eventTagLabels;
	JTextField []eventFields;
	
	public EventDetailPanel(){
		setBorder(
	            BorderFactory.createCompoundBorder(
	                    BorderFactory.createCompoundBorder(
	                                    BorderFactory.createTitledBorder("Event Detail"),	                                    BorderFactory.createEmptyBorder(5,5,5,5)),
	                                    getBorder()));
	    
        GridBagLayout gridbag = new GridBagLayout();
        GridBagConstraints c = new GridBagConstraints();
        setFont(new Font("SansSerif", Font.PLAIN, 14));
        setLayout(gridbag);
        
        String[] eventTags = AnalyzerEvent.getDisplayTags();
        eventTagLabels = new JLabel[eventTags.length];
        eventFields = new JTextField[eventTags.length];
        for (int i=0; i<eventTags.length; i++){
        	eventTagLabels[i] = new JLabel(eventTags[i] + " : ");
        	c.anchor = GridBagConstraints.EAST;
        	c.gridwidth = GridBagConstraints.RELATIVE; //next-to-last
        	c.fill = GridBagConstraints.NONE;      //reset to default
        	c.weightx = 0.0;                       //reset to default
        	add(eventTagLabels[i], c);
        	eventFields[i] = new JTextField(10);
        	eventFields[i].setEditable(false);
        	c.gridwidth = GridBagConstraints.REMAINDER;     //end row
        	c.fill = GridBagConstraints.HORIZONTAL;
        	c.weightx = 1.0;
        	add(eventFields[i], c);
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
