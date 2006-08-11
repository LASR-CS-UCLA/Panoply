package panoply.apps.analyzer;

import java.util.*;

/**
 * @author Nam Nguyen
 * For trace file, mainly used to Analyzer
 *
 */
public class PanoplyLogDescriptorList {
	HashMap<String,PanoplyLogDescriptor> logDescriptorList; 
	
	public PanoplyLogDescriptorList(){
		logDescriptorList = new HashMap<String, PanoplyLogDescriptor>();
	}
	
	public void addLogDescriptor(PanoplyLogDescriptor ld){
		if (ld==null) return;
		PanoplyLogDescriptor oldld = logDescriptorList.get(ld.getVMID());
		if (oldld==null){
			System.out.println("Got new VMID "+ld.getVMID());
			oldld = new PanoplyLogDescriptor(ld.getVMID());
			logDescriptorList.put(ld.getVMID(), oldld);
		}
		for (int i=0; i<ld.getFragmentCount(); i++){
			oldld.addFragment(ld.getFragmentAt(i));
		}
	}
	
	public void remove(PanoplyLogDescriptor ld){
		if (ld==null) return;
		logDescriptorList.remove(ld.getVMID());
	}
	
	public void removeAll(){
		logDescriptorList.clear();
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
	
	public void remove(PanoplyLogFragmentDescriptor lfd){
		if (lfd==null) return;
		PanoplyLogDescriptor ld = logDescriptorList.get(lfd.getVMID());
		if (ld==null) return;
		ld.remove(lfd);
		if (ld.getFragmentCount()==0) logDescriptorList.remove(ld.getVMID());
	}
	
	public long getLogCount(){
		return logDescriptorList.size();
	}
	
	/**
	 * @return Vector of PanoplyLogDescriptor, sorted by first event's Timestamp
	 */
	public Vector<PanoplyLogDescriptor> toVector(){
		Vector<PanoplyLogDescriptor> ldv = new Vector<PanoplyLogDescriptor>((int)getLogCount());
		for (String vmid : logDescriptorList.keySet()){
			PanoplyLogDescriptor ld = logDescriptorList.get(vmid);
			if (ld.getFirstEntry()==null) ldv.add(0, ld);
			else {
				boolean isAdded = false;
				for (int i=0; i<ldv.size(); i++) {
					PanoplyLogDescriptor theld = ldv.get(i);
					if (theld.getFirstEntry()==null) continue;
					if (ld.getFirstEntry().getTimestamps() <= theld.getFirstEntry().getTimestamps()) {
						ldv.add(i, ld);
						isAdded = true;
						break;
					}
				}
				if (!isAdded) ldv.add(ld);
			}
		}
		return ldv;
	}
}
