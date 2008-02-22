package panoply.apps.analyzer.GUI.panel.eventdetail;

import java.awt.Component;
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
		setComponentEditable(eventUIComponent, false);
		revalidate();
		addMouseListener(eventUIComponent);
	}
	
	public void reset(){
		removeUIComponent(eventUIComponent);
        
        try {
        	eventUIComponent = AnalyzerEvent.getBriefStaticUIComponent(JLabel.class, JTextField.class);
	        addUIComponent(eventUIComponent);
			setComponentEditable(eventUIComponent, false);
		} catch (InstantiationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IllegalAccessException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		revalidate();		
	}
	
	public void addMouseListener(UIComponent uiComponent){
		if (uiComponent==null) return;
		if (uiComponent.getLabelUIObject()!=null){
			((Component) uiComponent.getLabelUIObject()).addMouseListener(this);
		}
		for (int i=0; i<uiComponent.getSubComponentCount(); i++){
			addMouseListener(uiComponent.getSubComponent(i));
		}
	}
	
	/**
	 * Update the GUI components to display the newly selected event info
	 * 
	 * @param anaevent:		newly selected event
	 */
	public void newEventSelected(AnalyzerEvent anaevent){
		if (anaevent==null) return;
		removeUIComponent(eventUIComponent);
		try {
			eventUIComponent = anaevent.getBriefDynamicDataComponent().createUIComponent(
					JLabel.class, JTextField.class);
		} catch (InstantiationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IllegalAccessException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		addUIComponent(eventUIComponent);
		setComponentEditable(eventUIComponent, false);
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
		if (defanaevt==null) return;
		removeUIComponent(eventUIComponent);
		try {
			eventUIComponent = DefAnalyzerEventHelper.getBriefDynamicDataComponent(defanaevt).createUIComponent(
					JLabel.class, JTextField.class);
		} catch (InstantiationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IllegalAccessException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		addUIComponent(eventUIComponent);
		setComponentEditable(eventUIComponent, false);
		updateUI();
	}
	
	public void mouseClicked(MouseEvent e) {
		// TODO Auto-generated method stub
		/*
		if (e.getClickCount()==2) {
			for (int i=0; i<eventTagLabels.length; i++){
				if (e.getSource()==eventTagLabels[i]) {					
					parentDialog.getToolInternalFrame().getSearchPanel().setEventDetail(super.eventComponentIndices[i], eventFields[i].getText());
					break;
				} // find the corresponding JLabel being double clicked
			}
		} // double clicked
		*/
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