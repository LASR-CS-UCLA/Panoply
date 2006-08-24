package panoply.apps.analyzer;

import java.util.Date;
import panoply.sphere.SphereID;
import analyzer.log.LogEntry;
import analyzer.log.LogEntryObject;
import analyzer.log.LogFragmentDescriptor;
import analyzer.log.RelationObject;

public class PanoplyLogFragmentDescriptor extends LogFragmentDescriptor{

	/**
	 * 
	 */
	private static final long serialVersionUID = 581041405847689589L;
	public SphereID sphereOwner = null;
	
	private LogEntryObject firstEntry = null;
	private LogEntryObject lastEntry = null;
	
	private String vmID = null;
	
	public PanoplyLogFragmentDescriptor(){
	}
	
	public String getVMID() {
		return vmID;
	}
	
	public void setVMID(String vmid){
		vmID = vmid;
	}
	
	public long getEntryCount(){
		if ((startEntryIndex==-1) || (endEntryIndex==-1)) return 0;
		return endEntryIndex-startEntryIndex+1;
	}
	
	public LogEntry createLogEntry(){
		if (isTraceFile()) return new LogEntry(new PanoplyAnalyzerEvent());
		else if (isRelFile()) return new LogEntry(new RelationObject());
		else return null;
	}
	
	public void setFirstEntry(LogEntryObject entry){
		firstEntry = entry;
	}
	
	public void setLastEntry(LogEntryObject entry){
		lastEntry = entry;
	}
	
	public LogEntryObject getFirstEntry(){
		return firstEntry;
	}
	
	public LogEntryObject getLastEntry(){
		return lastEntry;
	}
	
	public long getFirstEntryTimestamp(){
		if (firstEntry==null) return -1;
		else return firstEntry.getTimestamps();
	}
	
	public long getLastEntryTimestamp(){
		if (lastEntry==null) return -1;
		else return lastEntry.getTimestamps();
	}
	
	public String getFirstEntryTimestampString(){
		long ts = getFirstEntryTimestamp();
		if (ts<=0) return null;
		else return (new Date(ts)).toString();
	}
	
	public String getLastEntryTimestampString(){
		long ts = getLastEntryTimestamp();
		if (ts<=0) return null;
		else return (new Date(ts)).toString();
	}
}
