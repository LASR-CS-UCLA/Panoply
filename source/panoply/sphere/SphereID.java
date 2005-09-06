package panoply.sphere;

import panoply.utils.debug.*;
import java.io.Serializable;

import java.rmi.dgc.*;

public class SphereID implements Serializable {

    /**
     * 
     */
    private static final long serialVersionUID = 3256720667469885745L;
    /**
     * 
     */
   
    protected String readablename;
    protected String sphereclass = null;
    protected String fullname;
    protected long   guid;
   
    String sphereVMID = Sphere.getProperty("SphereVMID");
     
    public SphereID(String name) {
        readablename = name;
        if(sphereVMID == null) {
            sphereVMID = new VMID().toString();
            Sphere.setProperty("SphereVMID",sphereVMID);
        }
        fullname = name + ":" + sphereVMID;
    }
    
    public SphereID(String name, String sclass) {
        readablename = name;
        sphereclass = sclass;
        if(sphereVMID == null) {
            sphereVMID = new VMID().toString();
            Sphere.setProperty("SphereVMID",sphereVMID);
        }
        fullname = name + ":" + sphereVMID;
    }
    
    public String toString() {
        StringBuffer result = new StringBuffer();
        result.append(readablename);
        result.append(":");
        result.append(sphereVMID);
        return result.toString();
    }
    
    public boolean equals(Object o) {
      
    	SphereID test = (SphereID) o;
    	
        if(test.readablename.equals(this.readablename)) return true;
            return false;   
        
        
    	}
    
}
