package analyzer.gui;

import java.util.Vector;

import javax.swing.JLabel;
import javax.swing.JTextField;

import analyzer.protocoldef.PlainParameter;
import analyzer.protocoldef.PlainParameterList;

/**
 * @author Nam Nguyen
 *
 * To be renamed to ComponentInstance
 */
public class UIComponent {
	UIComponentType componentID = null;			// predefined constant in AnalyzerEvent
	String defaultLongUIDisplayName = null;
	String rawValue = null;						// value as String type
	Object valueUIObject = null;				// UI object for the value of the component (JTextfield)
	Object labelUIObject = null;				// UI Object for the label of the component (JLabel)
	
	Vector<UIComponent> subComponentList = new Vector<UIComponent>();
	
	public UIComponent(UIComponentType componentid){
		componentID = componentid;
	}
	
	public UIComponent(UIComponentType componentid, String  rawvalue){
		componentID = componentid;
		rawValue = rawvalue;
	}
	
	public UIComponent(UIComponentType componentid, Class labelclass, Class valueclass)
		throws InstantiationException, IllegalAccessException{
		componentID = componentid;
		if (labelclass!=null) labelUIObject = labelclass.newInstance();
		if (valueclass!=null) valueUIObject = valueclass.newInstance();
	} 
	
	/**
	 * @return the index of this component
	 */
	public UIComponentType getComponentID(){
		return componentID;
	}
	
	public String getDefaultLongUIDisplayName(){
		return defaultLongUIDisplayName;
	}
	
	public String getRawValue(){
		return rawValue;
	}
	
	public void setRawValue(String newrawvalue){
		rawValue = newrawvalue;
	}
	
	public Object getLabelUIObject(){
		return labelUIObject;
	}
	
	public Object getValueUIObject(){
		return valueUIObject;
	}
	
	public void updateSubComponentDefaultLongUIDisplayName(UIComponent subcomponent){
		if (subcomponent.componentID!=null){
			// subcomponent's long name is not set yet (usually this is the case)
			// then set it now
			if (defaultLongUIDisplayName==null){
				// the parent doesn't have any long UI display name, so we use
				// the parent component ID
				if ((componentID!=null) && (componentID.UIDisplayName!=null)){
					// the parent component ID name is not null
					if (subcomponent.componentID.UIDisplayName!=null){
						StringBuffer sb = new StringBuffer(componentID.UIDisplayName);
						sb.append(" ");
						sb.append(subcomponent.componentID.UIDisplayName);
						subcomponent.defaultLongUIDisplayName = sb.toString();
					} else subcomponent.defaultLongUIDisplayName = componentID.UIDisplayName;
				} else{
					// if the parent component ID name is null
					// so the long name of the subcomponent is same as the subcomponent's ID name
					subcomponent.defaultLongUIDisplayName = subcomponent.componentID.UIDisplayName;
				}
			} else{
				// the parent has a long UI display name, so we use it
				if (subcomponent.componentID.UIDisplayName!=null){
					StringBuffer sb = new StringBuffer(defaultLongUIDisplayName);
					sb.append(" ");
					sb.append(subcomponent.componentID.UIDisplayName);
					subcomponent.defaultLongUIDisplayName = sb.toString();				
				} else subcomponent.defaultLongUIDisplayName = defaultLongUIDisplayName;
			}
		}	// if subcomponent's long name not set yet
		
		for (int i=0; i<subcomponent.getSubComponentCount(); i++){
			subcomponent.updateSubComponentDefaultLongUIDisplayName(subcomponent.getSubComponent(i));
		}
	}

	/**
	 * @param subcomponent: not NULL
	 */
	public void addSubComponent(UIComponent subcomponent){
		if (subcomponent==null) return;
		subComponentList.add(subcomponent); 
		updateSubComponentDefaultLongUIDisplayName(subcomponent);
	}

	/**
	 * @param subcomponent: not NULL
	 */
	public void addSubComponent(int index, UIComponent subcomponent){
		if (subcomponent==null) return;
		subComponentList.add(index, subcomponent); 
		updateSubComponentDefaultLongUIDisplayName(subcomponent);
	}
	
	public int getSubComponentCount(){
		return subComponentList.size();
	}
	
	public UIComponent getSubComponent(int index){
		return subComponentList.get(index);
	}
	
	public UIComponent findSubComponent(UIComponentType compID){
		for (int i=0; i<subComponentList.size(); i++){
			if (subComponentList.get(i).componentID==compID) return subComponentList.get(i);
		}
		return null;
	}
	
	public UIComponent findSubComponentByLongUIName(String longname){
		if (longname==null) return null;
		if (longname.equals(defaultLongUIDisplayName)) return this;
		if (longname.equals(componentID.UIDisplayName)) return this;
		
		for (int i=0; i<subComponentList.size(); i++){
			UIComponent result = getSubComponent(i).findSubComponentByLongUIName(longname);
			if (result!=null) return result;
		}
		return null;
	}
	
	/**
	 * Get text string from the UI Object, right now only for JTextField
	 * @return
	 */
	public String getTextFromValueUIObject(){
		if (valueUIObject==null) return null;
		if (valueUIObject instanceof JTextField){
			String txt = ((JTextField) valueUIObject).getText();
			if ((txt==null) || (txt.isEmpty())) return null;			
			return txt;
		}
		return null;		
	}
	
	/**
	 * Get text string from the UI Object, right now only for JTextField
	 * @param comp
	 * @return
	 */
	public static String getTextFromValueUIObject(UIComponent comp){
		if (comp==null) return null;
		return comp.getTextFromValueUIObject();
	}
	
	/**
	 * Set text for a valueUIObject, right now only for JTextField
	 * @param txt
	 */
	public void setTextForValueUIObject(String txt){
		if (valueUIObject==null) return;
		if (valueUIObject instanceof JTextField) ((JTextField) valueUIObject).setText(txt);
	}
	
	public void setValueUIObjectEditable(boolean flag){
		if (valueUIObject==null) return;
		if (valueUIObject instanceof JTextField) ((JTextField) valueUIObject).setEditable(flag);
	}
	
	/**
	 * Set text for a labeluiobject, right now only for JLabel
	 * @param txt
	 */
	public void setTextForLabelUIObject(String txt){
		if (labelUIObject==null) return;
		if (labelUIObject instanceof JLabel) ((JLabel) labelUIObject).setText(txt);
	}
	
	public void getAllLeafComponentLabels(Vector<String>labellst){
		if (getSubComponentCount()==0){
			// i'm a leaf component
			if (defaultLongUIDisplayName!=null) labellst.add(defaultLongUIDisplayName);
			else if ((componentID!=null) && (componentID.UIDisplayName!=null))
				labellst.add(componentID.UIDisplayName);
		} else{
			for (int i=0;i<getSubComponentCount(); i++){
				getSubComponent(i).getAllLeafComponentLabels(labellst);
			}
		}
	}
	
	public Vector<String> getAllLeafComponentLabels(){
		Vector<String> labellst = new Vector<String>();
		getAllLeafComponentLabels(labellst);
		return labellst;
	}
	
	public void getAllLeafComponentsFromUI(PlainParameterList plst){
		if (getSubComponentCount()==0){
			// i'm a leaf component
			String pname = defaultLongUIDisplayName;
			if ((pname==null) && (componentID!=null)) pname = componentID.UIDisplayName;
			if (pname==null) return;
			String pvalue = getTextFromValueUIObject();
			plst.add(new PlainParameter(pname, pvalue));
		} else{
			for (int i=0;i<getSubComponentCount(); i++){
				getSubComponent(i).getAllLeafComponentsFromUI(plst);
			}
		}		
	}
	
	public PlainParameterList getAllLeafComponentsFromUI(){
		PlainParameterList plst = new PlainParameterList();
		getAllLeafComponentsFromUI(plst);
		return plst;
	}
	
	public UIComponent createUIComponent(Class labelclass, Class valueclass)
		throws InstantiationException, IllegalAccessException{
		UIComponent uicomp = new UIComponent(componentID);
		if (componentID.UIDisplayName!=null) uicomp.labelUIObject = labelclass.newInstance();
		if (rawValue!=null){
			uicomp.valueUIObject = valueclass.newInstance();
			uicomp.setTextForValueUIObject(rawValue);
		}
		for (int i=0; i<getSubComponentCount(); i++){
			uicomp.addSubComponent(getSubComponent(i).createUIComponent(labelclass, valueclass));
		}
		return uicomp;
	}
	
	public static UIComponent createUIComponent(UIComponent datacomponent, Class labelclass, Class valueclass)
		throws InstantiationException, IllegalAccessException{
		if (datacomponent==null) return null;
		return datacomponent.createUIComponent(labelclass, valueclass);
	}
	
	public UIComponent createDataComponent(){
		UIComponent datacomp = new UIComponent(componentID);
		String value = getTextFromValueUIObject(this);
		if (value!=null) datacomp.rawValue = value;
		for (int i=0; i<getSubComponentCount(); i++){
			datacomp.addSubComponent(getSubComponent(i).createDataComponent());
		}
		if ((datacomp.rawValue==null) && (datacomp.getSubComponentCount()==0)) return null;
		return datacomp;
	}
	
	public void print(){
		System.out.println(componentID.UIDisplayName + " " + this.rawValue);
		System.out.println(defaultLongUIDisplayName);
		for (int i=0; i<getSubComponentCount(); i++){
			getSubComponent(i).print();
		}
	}
}
