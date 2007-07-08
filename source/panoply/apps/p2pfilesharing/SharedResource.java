package panoply.apps.p2pfilesharing;

import java.io.Serializable;
import java.util.Vector;
import panoply.sphere.SphereID;

public class SharedResource implements Serializable {
	
	String name;
    boolean exactMatch;
	SphereID producerid;
	int suggestionType;
	long byteOffset;
	long length;
	
	public SharedResource(String n, SphereID pid, int type) {
		name = n;
        exactMatch = true;
		producerid = pid;
		suggestionType = type;
        byteOffset = 0;
        length = -1;    // MAX (as many bytes as can be downloaded)
	}
	
    public void setMatchCondition(boolean cond)
    {
        exactMatch = cond;
    }
    
    public long getOffset()
    {
        return byteOffset;
    }
    
    public long getLength()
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