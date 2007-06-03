package panoply.apps.p2pfilesharing;

import java.io.Serializable;
import java.util.Vector;
import panoply.sphere.SphereID;

public class SharedResource implements Serializable {
	
	String name;
	SphereID producerid;
	int suggestionType;
	int byteOffset;
	int length;
	
	public SharedResource(String n, SphereID pid, int type) {
		name = n;
		producerid = pid;
		suggestionType = type;
        byteOffset = 0;
        length = -1;    // MAX (as many bytes as can be downloaded)
	}
	
    public int getOffset()
    {
        return byteOffset;
    }
    
    public int getLength()
    {
        return length;
    }
    
    public String getName()
    {
        return name;
    }
    
	public String toString() {
		StringBuffer sb = new StringBuffer();
		sb.append(name+", ");
		sb.append(" from " + producerid);
		return new String(sb);
	}
}