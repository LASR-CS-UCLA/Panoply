package panoply.apps.analyzer;

import java.io.*;
import java.util.Vector;
import panoply.sphere.*;

public class LogFileStatus implements Serializable{
	/**
	 * 
	 */
	private static final long serialVersionUID = 4681399069243862533L;
	
	public SphereID sphereID;
	public String logDirName;
	public Vector<String> logFileName;
	public Vector<String> relationFileName;
}
