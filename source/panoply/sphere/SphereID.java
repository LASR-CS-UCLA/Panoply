package panoply.sphere;

import java.io.Serializable;

public class SphereID implements Serializable {

    protected String readablename;
    protected String sphereclass = null;
    
    public SphereID(String name) {
        readablename = name;
    }
    
    public SphereID(String name, String sclass) {
        readablename = name;
        sphereclass = sclass;
        
    }
    
    public String toString() {
        return readablename;
    }
    
    public boolean equals(Object o) {
    	SphereID test = (SphereID) o;
    	if(test.readablename.equals(this.readablename)) return true;
    	else return false;
    	}
    
}
