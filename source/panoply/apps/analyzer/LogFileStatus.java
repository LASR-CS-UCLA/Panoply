package panoply.apps.analyzer;

import java.io.*;
import java.util.HashMap;
import java.util.Vector;
import panoply.sphere.*;

/**
 * @author Nam Nguyen
 * This is used by Log Provider/Collector to exchange current status of log file.
 * Static function in PanoplyTraceLogger will read log status from files and return this class
 * This is FILE view
 *
 */
public class LogFileStatus implements Serializable{
	/**
	 * 
	 */
	private static final long serialVersionUID = 4681399069243862533L;
	
	public SphereID ownerSphereID = null;
	public String logDirName = null;
	public Vector<PanoplyLogFragmentDescriptor> logFileDes = null;
	public Vector<PanoplyLogFragmentDescriptor> relFileDes = null;
	

	/*
	 * For serializable
	 */
	/*
	private void writeObject(java.io.ObjectOutputStream out) 
		throws IOException {
		out.writeObject(sphereID);
		out.writeObject(logDirName);
		
		int num = 0;
		if (logFileName!=null) {
			num = logFileName.size();
			out.writeInt(num);
			for (int i=0; i<num; i++)
				out.writeObject(logFileName.get(i));
		} else out.writeInt(num);
		num = 0;
		if (relationFileName!=null) {
			num = relationFileName.size();
			out.writeInt(num);
			for (int i=0; i<num; i++)
				out.writeObject(relationFileName.get(i));
		} else out.writeInt(num);		
	}

	private void readObject(java.io.ObjectInputStream in) 
		throws IOException, ClassNotFoundException {
		
		logFileName = new Vector<String>();
		relationFileName = new Vector<String>();
		
		sphereID = (SphereID) in.readObject();
		logDirName = (String) in.readObject();
		
		int num = in.readInt();
		for (int i=0; i<num; i++) {
			logFileName.add(i,(String) in.readObject());
		}
		num = in.readInt();
		for (int i=0; i<num; i++) {
			relationFileName.add(i,(String) in.readObject());
		}
	}
	*/
	
}
