package panoply.apps.analyzer.GUI.panel.eventdetail;

import javax.swing.*;
import java.awt.*;

import analyzer.LogUIComponent;
import analyzer.UIComponent;
import analyzer.event.*;

/**
 * @author Nam Nguyen
 * Basic Panel contains all event's fields
 *
 */
public class EventDetailPanel extends JPanel{
	/**
	 * 
	 */
	private static final long serialVersionUID = -2484526287088981196L;
	
	public UIComponent eventUIComponent = null;
	// public JLabel[] eventTagLabels;
	// public JTextField []eventFields;	
	
	// Vector<JLabel> dynLabels = new Vector<JLabel>();
	// Vector<JTextField> dynFields = new Vector<JTextField>();	
		
	public EventDetailPanel(){	    
        GridBagLayout gridbag = new GridBagLayout();
        GridBagConstraints c = new GridBagConstraints();
        setFont(new Font("SansSerif", Font.PLAIN, 14));
        setLayout(gridbag);
        
        try {
        	eventUIComponent = AnalyzerEvent.getBriefStaticUIComponent(JLabel.class, JTextField.class);
	        addUIComponent(eventUIComponent);
		} catch (InstantiationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IllegalAccessException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
        
        /*
        eventTagLabels = new JLabel[eventComponentIDList.length];
        eventFields = new JTextField[eventComponentIDList.length];
        for (int i=0; i<eventComponentIDList.length; i++){
        	String name = AnalyzerEventComponent.UI_DISPLAY_NAME.get(eventComponentIDList[i]);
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
        */        
	}
	
	public UIComponent getEventUIComponent(){
		return eventUIComponent;
	}
	
	/**
	 * Update the GUI components to display the newly selected event info
	 * 
	 * @param anaevent:		newly selected event
	 */
	public void setEventUIComponent(UIComponent comp){
		if (comp==null) return;
		removeUIComponent(eventUIComponent);
		eventUIComponent = comp;
		addUIComponent(eventUIComponent);
		updateUI();
	}
	
	public void copyEventUIComponent(UIComponent comp){
		if (comp==null) return;
		copyEventUIComponent(comp, eventUIComponent);
		updateUI();
	}
	
	public static void copyEventUIComponent(UIComponent src, UIComponent dst){
		if (src.getTextFromValueUIObject()!=null){
			dst.setTextForValueUIObject(src.getTextFromValueUIObject());
		}
		for (int i=0; i<src.getSubComponentCount(); i++){
			UIComponent srcsubcomp = src.getSubComponent(i);
			UIComponent dstsubcomp = dst.findSubComponent(srcsubcomp.getComponentID());
			if (dstsubcomp!=null){
				copyEventUIComponent(srcsubcomp, dstsubcomp);
			}
		}
	}
	
	/**
	 * Add UIComponent to Panel
	 * @param uiComponent
	 */
	public void addUIComponent(UIComponent uiComponent){      
		if (uiComponent==null) return;
		LogUIComponent componentid = uiComponent.getComponentID();
		if (componentid==null) return;
		String labelstr = uiComponent.getDefaultLongUIDisplayName();
		if (labelstr==null) labelstr = componentid.getUIDisplayName();
		if ((labelstr!=null) && (uiComponent.getLabelUIObject()!=null)){
	        GridBagConstraints c = new GridBagConstraints();
	        uiComponent.setTextForLabelUIObject(labelstr + " : ");
        	if (uiComponent.getValueUIObject()==null){
        		c.anchor = GridBagConstraints.WEST;
            	c.gridwidth = GridBagConstraints.REMAINDER; 	//next-to-last
        		add((Component) uiComponent.getLabelUIObject(), c);
        	} else{
            	c.anchor = GridBagConstraints.EAST;
            	c.gridwidth = GridBagConstraints.RELATIVE; 	//next-to-last
            	c.fill = GridBagConstraints.NONE;      		//reset to default
            	c.weightx = 0.0;                       		//reset to default
        		add((Component) uiComponent.getLabelUIObject(), c);
	        	c.gridwidth = GridBagConstraints.REMAINDER;  //end row
	        	c.fill = GridBagConstraints.HORIZONTAL;
	        	c.weightx = 1.0;
	        	add((Component) uiComponent.getValueUIObject(), c);
        	}
        }
		
		for (int i=0; i<uiComponent.getSubComponentCount(); i++){
			addUIComponent(uiComponent.getSubComponent(i));
		}
	}
	
	/**
	 * Add UIComponent to Panel
	 * @param uiComponent
	 */
	public void removeUIComponent(UIComponent uiComponent){      
		if (uiComponent==null) return;
		// LogUIComponent componentid = uiComponent.getComponentID();
		// if (componentid==null) return;
		
        Component label = (Component) uiComponent.getLabelUIObject();
        if (label!=null) remove(label);
        Component value = (Component) uiComponent.getValueUIObject();
        if (value!=null) remove(value);
        for (int i=0; i<uiComponent.getSubComponentCount(); i++){
    		removeUIComponent(uiComponent.getSubComponent(i));
    	}
	}
	
	public void resetEventUIComponent(UIComponent uiComponent){    
		if (uiComponent==null) return;     
		uiComponent.setTextForValueUIObject("");
		for (int i=0; i<uiComponent.getSubComponentCount(); i++){
			resetEventUIComponent(uiComponent.getSubComponent(i));
    	}
	}
	
	public void setComponentEditable(UIComponent uiComponent, boolean flag){
		if (uiComponent==null) return;
		uiComponent.setValueUIObjectEditable(flag);
		for (int i=0; i<uiComponent.getSubComponentCount(); i++){
			setComponentEditable(uiComponent.getSubComponent(i), flag);
    	}		
	}
	
	/*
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
	*/
}
