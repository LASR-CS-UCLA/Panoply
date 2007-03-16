package analyzer.log;

import java.io.PrintWriter;
import java.util.HashMap;
import panoply.utils.debug.Debug;

import analyzer.*;

public class RelationObject extends DefaultStatelessAnalyzerObject implements LogEntryObject{
	public static String ModuleName="RelationObject";
	String vmID = null;

	/**
	 * NEVER use this contructor
	 * Only used for the parser (PanoplyTraceLogger)
	 */
	public RelationObject(){
		this(null);
	}
	
	public RelationObject(String vmid){
		setVMID(vmid);
	}
	
	public void setVMID(String vmid){
		vmID = vmid;
	}
	
	public long getTimestamps(){
		return 0;
	}
	
	/*
	 * 
	 * Output the description of this event to file
	 * Should be called from TraceLogger
	 * 
	 */
	public void print (PrintWriter writer) {
		writer.print(vmID);
	}
	
	public boolean parse(String line, HashMap<String,AnalyzerObject> analyzerobjmap){
		if (line==null) {
			if (Debug.on) 
				Debug.print(ModuleName, Debug.WARNING, "Parse relation error, null entry");
			return false;			
		}
		vmID = line;
		return true;
	}
}
