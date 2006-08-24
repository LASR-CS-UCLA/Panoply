package panoply.apps.analyzer;

import java.util.Vector;
import analyzer.log.LogEntryObject;

/**
 * @author Nam Nguyen
 * This is trace file, mainly used for analyzer 
 * 
 */
public class PanoplyLogDescriptor {
	String vmID;
	
	
	Vector<PanoplyLogFragmentDescriptor> logFragmentDescriptorList;
	
	public PanoplyLogDescriptor(String vmid) {
		logFragmentDescriptorList = new Vector<PanoplyLogFragmentDescriptor>();
		setVMID(vmid);
	}
	
	public long getFragmentCount() {
		return logFragmentDescriptorList.size();
	}
	
	public PanoplyLogFragmentDescriptor getFragmentAt(int i){
		return logFragmentDescriptorList.get(i);
	}
	
	/**
	 * @param lfd
	 * 		PRE: this lfd fragement belong to this Log (with same vmid)
	 * This will add the fragment into sorted order
	 */
	public void addFragment(PanoplyLogFragmentDescriptor lfd){
		if (lfd==null) return;
		
		// remove the old one if existed
		for (int i=0; i<logFragmentDescriptorList.size(); i++){
			if (getFragmentAt(i).headerFile.partIndex==lfd.headerFile.partIndex){
				logFragmentDescriptorList.remove(i);
				break;
			}
		}
		
		for (int i=0; i<logFragmentDescriptorList.size(); i++){
			if (getFragmentAt(i).headerFile.partIndex>lfd.headerFile.partIndex) {
				logFragmentDescriptorList.add(i, lfd);
				return;
			}
		}
		// add to the end
		logFragmentDescriptorList.add(lfd);
	} 
	
	public void remove(PanoplyLogFragmentDescriptor lfd){
		if (lfd==null) return;
		for (int i=0; i<logFragmentDescriptorList.size(); i++){
			if (getFragmentAt(i).headerFile.partIndex==lfd.headerFile.partIndex){
				logFragmentDescriptorList.remove(i);
			}
		}
	}
	
	public long getEntryCount(){
		long sum = 0;
		for (int i=0; i<logFragmentDescriptorList.size(); i++)
			sum+=getFragmentAt(i).getEntryCount();
		return sum;
	}
	
	public LogEntryObject getFirstEntry(){
		if ((logFragmentDescriptorList==null) || (logFragmentDescriptorList.size()==0)) return null;
		return getFragmentAt(0).getFirstEntry();
	}
	
	public LogEntryObject getLastEntry(){
		if ((logFragmentDescriptorList==null) || (logFragmentDescriptorList.size()==0)) return null;
		return getFragmentAt(logFragmentDescriptorList.size()-1).getLastEntry();
	}
	
	public void setVMID(String vmid){
		vmID = vmid;
	}
	
	public String getVMID(){
		return vmID;
	}
}
