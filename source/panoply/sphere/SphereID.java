package panoply.sphere;

import java.io.Serializable;

public class SphereID implements Serializable{

    protected String readablename;
    
    public SphereID(String name) {
        readablename = name;
    }
    
    public String toString() {
        return readablename;
    }
    
}
