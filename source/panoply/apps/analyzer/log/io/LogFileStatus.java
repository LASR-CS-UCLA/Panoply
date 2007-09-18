package panoply.apps.analyzer.log.io;

import java.io.*;
import java.util.HashMap;
import java.util.Vector;
import panoply.apps.analyzer.log.PanoplyLogFragmentDescriptor;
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
	public Vector<PanoplyLogFragmentDescriptor> logFileDes = null;
	public Vector<PanoplyLogFragmentDescriptor> relFileDes = null;
}
