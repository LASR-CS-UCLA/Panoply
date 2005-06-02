package panoply.sphere;

import panoply.utils.debug.*;
import java.io.Serializable;

import java.rmi.dgc.*;

public class SphereID implements Serializable {

    protected String readablename;
    protected String sphereclass = null;
    protected long   guid;
    VMID vmid = new VMID();
    //TODO: read the sphere guid from properties, set it if it doesn't exist
    
    public SphereID(String name) {
        readablename = name;

    }
    
    public SphereID(String name, String sclass) {
        readablename = name;
        sphereclass = sclass;

    }
    
    public String toString() {
        StringBuffer result = new StringBuffer();
        result.append(readablename);
        result.append(":");
        result.append(vmid.toString());
        return result.toString();
    }
    
    public boolean equals(Object o) {
    	SphereID test = (SphereID) o;
    	if(test.readablename.equals(this.readablename)) return true;
    	else return false;
    	}
    
}
