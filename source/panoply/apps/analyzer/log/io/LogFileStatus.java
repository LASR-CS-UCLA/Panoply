package panoply.apps.analyzer.log.io;

import java.io.*;
import java.util.Vector;

import analyzer.log.LogFragmentDescriptor;
import panoply.sphere.*;

/**
 * @author Nam Nguyen This is used by Log Provider/Collector to exchange current
 *         status of log file. Static function in PanoplyTraceLogger will read
 *         log status from files and return this class This is FILE view
 * 
 */
public class LogFileStatus implements Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = 4681399069243862533L;
	public SphereID ownerSphereID = null;
	public String logDirName = null;
	public Vector<LogFragmentDescriptor> logFileDes = null;
	public Vector<LogFragmentDescriptor> relFileDes = null;
}
