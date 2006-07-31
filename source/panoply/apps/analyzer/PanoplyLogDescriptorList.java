package panoply.apps.analyzer;

import java.util.*;

public class PanoplyLogDescriptorList {
	HashMap<String,PanoplyLogDescriptor> logDescriptorList; 
	
	public PanoplyLogDescriptorList(){
		logDescriptorList = new HashMap<String, PanoplyLogDescriptor>();
	}
	
	public void addFragment(PanoplyLogFragmentDescriptor lfd){
		if (lfd==null) return;
		PanoplyLogDescriptor ld = logDescriptorList.get(lfd.getVMID());
		if (ld==null) {
			ld = new PanoplyLogDescriptor(lfd.getVMID());
			logDescriptorList.put(lfd.getVMID(), ld);
		}
		ld.addFragment(lfd);
	}
	
	public long getLogCount(){
		return logDescriptorList.size();
	}
}
