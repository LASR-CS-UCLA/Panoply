package panoply.apps.analyzer.GUI.EventDetail;

import javax.swing.*;
import java.util.*;
import java.awt.*;

import analyzer.ComponentIndices;
import analyzer.event.*;

/**
 * @author Nam Nguyen
 *
 */
public class EventDetailPanel extends JPanel{
	int[] eventComponentIndices;
	JLabel[] eventTagLabels;
	JTextField []eventFields;
	
	
	Vector<JLabel> dynLabels = new Vector<JLabel>();
	Vector<JTextField> dynFields = new Vector<JTextField>();
	
		
	public EventDetailPanel(){	    
        GridBagLayout gridbag = new GridBagLayout();
        GridBagConstraints c = new GridBagConstraints();
        setFont(new Font("SansSerif", Font.PLAIN, 14));
        setLayout(gridbag);
        
        eventComponentIndices = AnalyzerEvent.getComponentIndices();
        
        eventTagLabels = new JLabel[eventComponentIndices.length];
        eventFields = new JTextField[eventComponentIndices.length];
        for (int i=0; i<eventComponentIndices.length; i++){
        	String name = AnalyzerEvent.getComponentName(eventComponentIndices[i]);
        	eventTagLabels[i] = new JLabel(name + " : ");
        	eventTagLabels[i].setName(name);
        	c.anchor = GridBagConstraints.EAST;
        	c.gridwidth = GridBagConstraints.RELATIVE; //next-to-last
        	c.fill = GridBagConstraints.NONE;      //reset to default
        	c.weightx = 0.0;                       //reset to default
        	add(eventTagLabels[i], c);
        	
        	eventFields[i] = new JTextField(10);
        	c.gridwidth = GridBagConstraints.REMAINDER;     //end row
        	c.fill = GridBagConstraints.HORIZONTAL;
        	c.weightx = 1.0;
        	add(eventFields[i], c);
        }        
	}
	
	public int[] getEventComponentIndices(){
		return eventComponentIndices;
	}
	
	public String[] getEventComponentValues(){
		String[] result = new String[eventComponentIndices.length];
		for (int i=0; i<eventComponentIndices.length; i++){
			result[i] = eventFields[i].getText();
		}
		return result;
	}
	
	public void setEventComponentValue(int componentidx, String value){
		for (int i=0; i<eventComponentIndices.length; i++){
			if (eventComponentIndices[i]==componentidx){
				eventFields[i].setText(value);
				return;
			}
		}
	}	
	
	public void resetEventDetail(){
		for (int i=0; i<eventFields.length; i++){
			eventFields[i].setText("");
		}
	}
	
	public void removeDynamic(){
		for (int i=0; i<dynLabels.size(); i++){
			remove(dynLabels.get(i));
		}
		for (int i=0; i<dynFields.size(); i++){
			remove(dynFields.get(i));
		}
		dynLabels.removeAllElements();
		dynFields.removeAllElements();
	}
}
