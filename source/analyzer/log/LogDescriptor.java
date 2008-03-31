package analyzer.log;

import java.util.Vector;

public class LogDescriptor {
	String id;					// the ID of this log (usually VMID)
	protected Vector<LogFragmentDescriptor> logFragmentDescriptorList;

	public LogDescriptor(String theid) {
		logFragmentDescriptorList = new Vector<LogFragmentDescriptor>();
		setID(theid);
	}

	public void setID(String theid) {
		id = theid;
	}

	public String getID() {
		return id;
	}
	
	public String getDisplayTitle(){
		String fileTag = getFileTag();
		if (fileTag==null) return id;
		else return fileTag+"-"+id;
	}	
	
	public String getFileTag(){
		if ((logFragmentDescriptorList==null) || 
				(logFragmentDescriptorList.size()<=0)) return null;
		LogFragmentDescriptor lfd = logFragmentDescriptorList.get(0);
		if (lfd==null) return null;
		return lfd.getFileTag();
	}


	public long getFragmentCount() {
		return logFragmentDescriptorList.size();
	}

	public LogFragmentDescriptor getFragmentAt(int i) {
		return logFragmentDescriptorList.get(i);
	}

	/**
	 * @param lfd
	 *            PRE: this lfd fragement belong to this Log (with same vmid)
	 *            This will add the fragment into sorted order
	 */
	public void addFragment(LogFragmentDescriptor lfd) {
		if (lfd == null)
			return;
		// remove the old one if existed
		for (int i = 0; i < logFragmentDescriptorList.size(); i++) {
			if (getFragmentAt(i).headerFile.partIndex == lfd.headerFile.partIndex) {
				logFragmentDescriptorList.remove(i);
				break;
			}
		}
		for (int i = 0; i < logFragmentDescriptorList.size(); i++) {
			if (getFragmentAt(i).headerFile.partIndex > lfd.headerFile.partIndex) {
				logFragmentDescriptorList.add(i, lfd);
				return;
			}
		}
		// add to the end
		logFragmentDescriptorList.add(lfd);
	}
	
	public long getEntryCount(){
		long sum = 0;
		for (int i=0; i<logFragmentDescriptorList.size(); i++)
			sum += getFragmentAt(i).getEntryCount();
		return sum;
	}

	public void remove(LogFragmentDescriptor lfd) {
		if (lfd == null)
			return;
		for (int i = 0; i < logFragmentDescriptorList.size(); i++) {
			if (getFragmentAt(i).headerFile.partIndex == lfd.headerFile.partIndex) {
				logFragmentDescriptorList.remove(i);
			}
		}
	}

	public LogEntryObject getFirstEntry() {
		if ((logFragmentDescriptorList == null)
				|| (logFragmentDescriptorList.size() == 0))
			return null;
		return getFragmentAt(0).getFirstEntry();
	}

	public LogEntryObject getLastEntry() {
		if ((logFragmentDescriptorList == null)
				|| (logFragmentDescriptorList.size() == 0))
			return null;
		return getFragmentAt(logFragmentDescriptorList.size() - 1).getLastEntry();
	}	
	
	public LogFragmentDescriptor findFragmentByFileName(String filename){
		if (filename==null) return null;
		for (int i = 0; i < logFragmentDescriptorList.size(); i++) {
			LogFragmentDescriptor lfd = logFragmentDescriptorList.get(i);
			if (filename.equals(lfd.fileName)) return lfd;
		}
		return null;
	}
}
