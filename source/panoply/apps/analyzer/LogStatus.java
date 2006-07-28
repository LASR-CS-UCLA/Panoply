package panoply.apps.analyzer;

import java.util.*;


/**
 * @author Nam Nguyen
 * This is LOG view
 * 
 */
public class LogStatus {
	String vmIDStr;
	public Vector<PanoplyLogFragmentDescriptor> fragmentList;
	
	public LogStatus(){
		fragmentList = new Vector<PanoplyLogFragmentDescriptor>();
	}
	
	public void setVMIDStr(String vmidstr){
		vmIDStr = vmidstr;
	}
	
	public String getVMIDStr(){
		return vmIDStr;
	}
	
	public int getFragmentCount(){
		return fragmentList.size();
	}
}
