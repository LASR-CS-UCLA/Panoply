package panoply.apps.analyzer;

import java.io.Serializable;
import panoply.sphere.SphereID;

public class LogFileChunk implements Serializable{
	/**
	 * 
	 */
	private static final long serialVersionUID = -1678294136393241233L;
	public String dirName = null;
	public String fileName = null;
	public SphereID sphereOwner = null;
	public long startEntry = 0;
	public long endEntry = 0;
	public StringBuffer logContent = null;
}
