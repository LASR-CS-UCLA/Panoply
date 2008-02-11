package panoply.apps.analyzer.GUI.panel.eventdetail;

import java.awt.GridBagConstraints;
import java.awt.event.*;
import java.util.*;
import javax.swing.*;
import analyzer.*;
import analyzer.event.*;
import analyzer.protocoldef.*;
import analyzer.utils.ComponentIndices;
import panoply.apps.analyzer.GUI.*;

import org.omg.uml.behavioralelements.statemachines.*;

public class ViewEventDetailPanel extends EventDetailPanel implements MouseListener{
	AnalyzerViewer parentDialog = null;
	
	
	public ViewEventDetailPanel(AnalyzerViewer parentdialog){
		super();
		parentDialog = parentdialog;
		
		/*
		setBorder(
	            BorderFactory.createCompoundBorder(
	                    BorderFactory.createCompoundBorder(
	                                    BorderFactory.createTitledBorder("Event Detail"),	                                    BorderFactory.createEmptyBorder(5,5,5,5)),
	                                    getBorder()));
	    */
        for (int i=0; i<eventFields.length; i++){
        	eventFields[i].setEditable(false);
        	// eventFields[i].addMouseListener(this);
        }

        for (int i=0; i<eventTagLabels.length; i++){
        	eventTagLabels[i].addMouseListener(this);
        }
	}
	
	/**
	 * Update the GUI components to display the newly selected event info
	 * 
	 * @param anaevent:		newly selected event
	 */
	public void newEventSelected(AnalyzerEvent anaevent){
		if (anaevent==null) return;
		String[] values = anaevent.getComponentValues(eventComponentIndices);
		for (int i=0; i<eventFields.length; i++){
			if (values[i]!=null) eventFields[i].setText(values[i]);
			else eventFields[i].setText("");
		}
		
		removeDynamic();		
		updateFromDynamicComponent(anaevent.getDynamicComponents());
		updateUI();
	}
	
	/**
	 * Update the GUI components to display the newly selected event info
	 * 
	 * @param anaevent:		newly selected event
	 */
	public void newTransitionSelected(Transition transition){
		if (transition==null) return;
		DefAnalyzerEvent defanaevt = XMIImporter.getDefAnalyzerEvent(transition);
		String[] values = XMIImporter.getComponentValues(defanaevt, eventComponentIndices);
		
		for (int i=0; i<eventFields.length; i++){
			if (values[i]!=null) eventFields[i].setText(values[i]);
			else eventFields[i].setText("");
		}
		
		removeDynamic();
		updateUI();
	}
	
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
				String[] pairnamevalue = (String[]) val;
				JLabel label = new JLabel(pairnamevalue[0] + " : ");
				label.setName(pairnamevalue[0]);
	        	c.anchor = GridBagConstraints.EAST;
	        	c.gridwidth = GridBagConstraints.RELATIVE; //next-to-last
	        	c.fill = GridBagConstraints.NONE;      //reset to default
	        	c.weightx = 0.0;                       //reset to default
	        	add(label, c);
				dynLabels.add(label);
				
				JTextField tfield = new JTextField(10);
	        	c.gridwidth = GridBagConstraints.REMAINDER;     //end row
	        	c.fill = GridBagConstraints.HORIZONTAL;
	        	c.weightx = 1.0;
	        	tfield.setText(pairnamevalue[1]);
	        	add(tfield, c);
	        	dynFields.add(tfield);
	        	// System.out.println(pairnamevalue[0] + "---" + pairnamevalue[1]);
			} // else
		} // for
	}

	public void mouseClicked(MouseEvent e) {
		// TODO Auto-generated method stub
		if (e.getClickCount()==2) {
			for (int i=0; i<eventTagLabels.length; i++){
				if (e.getSource()==eventTagLabels[i]) {					
					parentDialog.getToolInternalFrame().getSearchPanel().setEventDetail(super.eventComponentIndices[i], eventFields[i].getText());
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