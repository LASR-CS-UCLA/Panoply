package analyzer.log;

import java.io.PrintWriter;
import java.util.HashMap;
import panoply.utils.debug.Debug;

import analyzer.*;
import analyzer.object.AnalyzerObject;
import analyzer.object.DefaultStatelessAnalyzerObject;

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
	
	/* (non-Javadoc)
	 * @see analyzer.log.LogEntryObject#getTimestamps()
	 */
	public long getTimestamps(){
		return 0;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.log.LogEntryObject#print(java.io.PrintWriter)
	 */
	public void print (PrintWriter writer) {
		writer.print(vmID);
	}
	
	/* (non-Javadoc)
	 * @see analyzer.log.LogEntryObject#parse(java.lang.String, java.util.HashMap)
	 */
	public boolean parse(String line, HashMap<String,AnalyzerObject> analyzerobjmap){
		if (line==null) {
			if (Debug.on) 
				Debug.print(ModuleName, Debug.WARNING, "Parse relation error, null entry");
			return false;			
		}
		vmID = line;
		return true;
	}

	/* (non-Javadoc)
	 * @see analyzer.log.LogEntryObject#reset()
	 */
	public void reset() {
		// TODO Auto-generated method stub
		uniqueIDString = null;
		objectType = null;
		vmID = null;
	}
}
