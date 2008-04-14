package panoply.sphere;

import panoply.apps.analyzer.event.ParameterName;
import panoply.event.EventReceiver;
import java.io.Serializable;
import java.util.StringTokenizer;

import java.net.InetAddress;
import java.rmi.dgc.*;
import java.util.Vector;

import analyzer.*;
import analyzer.log.AnalyzerEventParameter;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectState;
import analyzer.object.AnalyzerObjectType;

public class SphereID implements Serializable, AnalyzerObject {

    /**
     * 
     */
    private static final long serialVersionUID = 3256720667469885745L;
    /**
     * 
     */
   
    protected String readablename;
    
    protected String fullname;
    protected long   guid;
    transient SphereID []path; //path to a given Sphere, not serializable 
	protected String memberships[];
	protected InetAddress ip;
	protected int port;
	protected transient static SphereID localSID = null;
	public int code = 0;
    String sphereVMID = SpherePrefs.getProperty("SphereVMID");
    String sphereType = SpherePrefs.getProperty("SphereType","undefined");
	int sphereTypeInt = -1;
	
    // for AnalyzerObject interface
	AnalyzerObjectType analyzerObjectType = new AnalyzerObjectType(this.getClass().getCanonicalName());
	
    public SphereID(String name) {
        readablename = name;
        if(sphereVMID == null) {
            sphereVMID = new VMID().toString();
            SpherePrefs.setProperty("SphereVMID",sphereVMID);
        }
        fullname = name + ":" + sphereVMID;
		code = fullname.hashCode();
		if(sphereType.toLowerCase().equals("location")) sphereTypeInt = EventReceiver.LOCATION_SPHERE;
		else if(sphereType.toLowerCase().equals("device")) sphereTypeInt = EventReceiver.DEVICE_SPHERE;
		else if(sphereType.toLowerCase().equals("social")) sphereTypeInt = EventReceiver.SOCIAL_SPHERE;
		else sphereTypeInt = EventReceiver.UNDEFINED_SPHERE;
    }
 
    public SphereID(String name, boolean full) {
        StringTokenizer st = new StringTokenizer(name,":");
        readablename = st.nextToken();
        if(full && st.hasMoreTokens())
        {
            String vmid = st.nextToken();
            while(st.hasMoreTokens())
                vmid = vmid + ":" + st.nextToken();
            sphereVMID = vmid;
        }
        else
        {
            if(sphereVMID == null) {
                sphereVMID = new VMID().toString();
            }
        }
        if(full)
            fullname = readablename + ":" + sphereVMID;
        else
            fullname = name + ":" + sphereVMID;
        code = fullname.hashCode();
        sphereTypeInt = EventReceiver.UNDEFINED_SPHERE;
    }
 
	/*
    public SphereID(String name, String sclass) {
        readablename = name;
        sphereclass = sclass;
        if(sphereVMID == null) {
            sphereVMID = new VMID().toString();
            SpherePrefs.setProperty("SphereVMID",sphereVMID);
        }
        fullname = name + ":" + sphereVMID;
		code = fullname.hashCode();
    }*/
    
    public String toString() {
        StringBuffer result = new StringBuffer();
        result.append(readablename);
        result.append(":");
        result.append(sphereVMID);
        return result.toString();
    }
    
    public boolean equals(Object o) {
		
		if(o==null) return false;
    	SphereID test = (SphereID) o;
		
    	if(test.code == code) return true;
		return false;
		/*
		assert(test!=null);
		assert(test.fullname!=null);
		assert(this.fullname!=null)
		;
        if(test.fullname.equals(this.fullname)) return true;
            return false;   
        */
        
    	}
	

    public String getFullname() {
        return fullname;
    }


    public String getReadablename() {
        return readablename;
    }
	
	public InetAddress getIP() {
		return ip;
	}

	public int getPort() {
		return port;
	}

	public static long getSerialVersionUID() {
        return serialVersionUID;
    }

    public long getGuid() {
        return guid;
    }

    public SphereID[] getPath() {
        return path;
    }

    public String getSphereVMID() {
        return sphereVMID;
    }


    public void setFullname(String fullname) {
        this.fullname = fullname;
    }

    public void setGuid(long guid) {
        this.guid = guid;
    }

    public void setPath(SphereID[] path) {
        this.path = path;
    }

    public void setReadablename(String readablename) {
        this.readablename = readablename;
    }

    public void setSphereVMID(String sphereVMID) {
        this.sphereVMID = sphereVMID;
    }

	public static SphereID getLocalSID() {
		if(localSID == null) 
			localSID = new SphereID(Sphere.getSpherename());
		return localSID;
	}

	public static void setLocalSID(SphereID localSID) {
		SphereID.localSID = localSID;
	}

	public String[] getMemberships() {
		return memberships;
	}

	public void setMemberships(String[] memberships) {
		this.memberships = memberships;
	}

	public void setIp(InetAddress ip) {
		this.ip = ip;
	}

	public int getSphereType() {
		return sphereTypeInt;
	}
	
    public int hashCode() {
        return code;
    }
    
	public static SphereID[] extractPath(Vector path) {
		int len = path.size();
		SphereID[] newpath = new SphereID[len];
		
		for(int i = 0;i<len;i++) {
			newpath[i] = (SphereID) path.elementAt(i);
		}
		return newpath;
	}
	
	public static SphereID[] invertPath(Vector path) {
		int len = path.size();
		SphereID[] revpath = new SphereID[len];
		
		for(int i = 0;i<len;i++) {
			revpath[(len-1)-i] = (SphereID) path.elementAt(i);
		}
		return revpath;
	}

    // for AnalyzerObject interface
	public String getAnalyzerObjectID(){
		return toString();
	}

    // for AnalyzerObject interface
	public AnalyzerObjectType getAnalyzerObjectType(){
		return analyzerObjectType;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAttribute()
	 */
	public String getAnalyzerObjectAttribute(){
		return null;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAttribute(java.lang.String)
	 */
	public void setAnalyzerObjectAttribute(String newattr){
	}

	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#isObjectStateAllowed()
	 */
	public boolean isObjectStateAllowed() {
		// TODO Auto-generated method stub
		return false;
	}
	
	/*
	 * (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectState()
	 * implement AnalyzerObject
	 * 
	 * not used now
	 * 
	 */
	public AnalyzerObjectState getAnalyzerObjectState(){
		return null;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAnalyzerObjectState(analyzer.AnalyzerObjectState)
	 * 
	 * not used now
	 * 
	 */
	public void setAnalyzerObjectState(AnalyzerObjectState newState){
		
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getDisplayTitle()
	 */
	public String getDisplayTitle(){
		return toString();
	}
	
	
	/**
	 * @return
	 */
	public AnalyzerEventParameter getAnalyzerEventParameter(){
		AnalyzerEventParameter param = new AnalyzerEventParameter(ParameterName.SphereID, this);
		return param;
	}
	
	public AnalyzerEventParameter getAnalyzerEventParameter(String paramName){
		AnalyzerEventParameter param = new AnalyzerEventParameter(paramName, this);
		return param;
	}
}
