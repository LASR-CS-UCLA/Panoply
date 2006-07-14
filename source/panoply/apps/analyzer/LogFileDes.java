package panoply.apps.analyzer;

import java.io.Serializable;
import panoply.sphere.SphereID;

public class LogFileDes implements Serializable{

	/**
	 * 
	 */
	private static final long serialVersionUID = -946612015049637642L;
	public String dirName = null;
	public String fileName = null;
	public SphereID sphereOwner = null;
	public long numEntryWritten = 0;
	public long timestamps = 0;
	public long maxNumEntryToTransfer = 0;
}
