package panoply.apps.analyzer;

import panoply.sphere.SphereID;
import analyzer.trace.*;

public class PanoplyLogFragmentDescriptor extends LogFragmentDescriptor{

	/**
	 * 
	 */
	private static final long serialVersionUID = 581041405847689589L;
	public SphereID sphereOwner = null;
	
	LogEntryObject firstEntry = null;
	LogEntryObject lastEntry = null;
	
	private String vmID = null;
	
	public PanoplyLogFragmentDescriptor(){
	}
	
	public String getVMID() {
		return vmID;
	}
	
	public void setVMID(String vmid){
		vmID = vmid;
	}
	
	public LogEntry createLogEntry(){
		if (isTraceFile()) return new LogEntry(new PanoplyAnalyzerEvent());
		else if (isRelFile()) return new LogEntry(new RelationObject());
		else return null;
	}
}
