package panoply.apps.analyzer.log;

import analyzer.log.LogDescriptorList;
import analyzer.log.LogFragmentDescriptor;

public class PanoplyLogDescriptorList extends LogDescriptorList {
	public PanoplyLogDescriptorList() {
		super();
	}
	
	/* (non-Javadoc)
	 * @see analyzer.log.LogDescriptorList#createNewLogFragmentDescriptor()
	 */
	public LogFragmentDescriptor createNewLogFragmentDescriptor(){
		return new PanoplyLogFragmentDescriptor();
	}
}
