package panoply.apps.analyzer;

import panoply.sphere.SphereID;
import analyzer.trace.*;

public class PanoplyLogFragmentDescriptor extends LogFragmentDescriptor{

	/**
	 * 
	 */
	private static final long serialVersionUID = 581041405847689589L;
	public SphereID sphereOwner = null;
	
	PanoplyAnalyzerEvent firstEvent = null;
	PanoplyAnalyzerEvent lastEvent = null;
	
	private String vmID = null;
	
	public PanoplyLogFragmentDescriptor(){
	}
	
	public String getVMID() {
		return vmID;
	}
	
	public void setVMID(String vmid){
		vmID = vmid;
	}
}
