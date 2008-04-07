package panoply.network;

import java.io.*;
import java.net.*;
import java.util.*;

import analyzer.object.DefaultAnalyzerObject;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;


public class Network extends DefaultAnalyzerObject implements Serializable {
	
	
    private static final long serialVersionUID =  -6000884686092700986L;

    public static final int SPHERE = 0;
    public static final int IEEE80211 = 1;
	public static final int ADHOC = 0;
	public static final int INFRASTRUCTURE = 1;
    public static final int DEFAULT_CHANNEL = 1;    // Temporary placeholder for channel to associate with in an ad hoc network
	
    int networktype = SPHERE; 
    boolean forceConfig = false;
	int channel = 0;
    int port = 0;//port used to access Sphere
    String networkname = "";
    String networkdesc = "";
    boolean isInfrastructure = true;
    boolean wepEnabled = false;
    boolean answersDHCP = true;
    long timeseen = 0;
    InetAddress gateway = null;
    byte gwbytes[] = null;
    byte key[] = null; //WEP or WPA key; array size will indicate the difference
    Vector<String> groupAffiliation = new Vector<String>(0,1);   //The groups to join when associated with this network
    Vector<String> relevantApps = new Vector<String>(0,1);   //The apps to launch when associated with this network
	
    String macaddr = null;
    Vector members = new Vector();
    
    public Network() {}
    
    public Network(String name, String iface) throws NoSuchElementException {  
            networktype=SPHERE;
        	networkname = name;
    		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
            try {
				//gateway = NetworkUtils.getBoundAddress(iface);
				IfController ifc = IfController.getIfController(iface);
				gateway = InetAddress.getByAddress(ifc.getIfAddress(iface));
				gwbytes = gateway.getAddress();
				//System.out.println(gateway.toString());
            } catch (NoSuchElementException nsee) {
				IfController ifcon = IfController.getIfController(iface);

				if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
						ifcon,	// createdObject
						this, 		// creatorObject
						null		// no causer
						);
				
				try {
					String hwaddr = SpherePrefs.getProperty("NetworkHardwareAddress",null);
					if(hwaddr==null) {
						System.out.println("NetworkHardwareAddress needs to be configured in Panoply.properties");
						System.exit(1);
					}
					int addr = hwaddr.hashCode();
					int first = ((0xFF) & (addr));
					if(first<0) first = 256+first;
					int second =  ((0xFF) & addr);
					if(second<0) second = 256+second;  
					int third =   ((0xFF) & (addr>>8));
					if(third<0) third = 256+third;
					int fourth = ((0XFF) & (addr>>16));
					if(fourth<0) fourth = 256+fourth;

					if(third==0 || third==255) //1 in 128  
						third = second;
					if(third==0 || third==255) //1 in 128
						third = first;
					if(third==0 || third==255) { //1 in 128
						third = ((new Random(System.currentTimeMillis()).nextInt())%254)+1; //between 1 and 254 inclusive
						if(Debug.on) Debug.println("SphereInterface", Debug.WARNING,"Would have picked address in illegal range, assigning randomly.");
					}
					String ip = "169.254." +  third + "." +  fourth;
					
					//String ip = "169" + "." + second + "." +  third + "." +  fourth;
					//System.out.println("using ip " + ip);
					ifcon.SetIfParameters(InetAddress.getByName(ip),null,InetAddress.getByName("169.254.255.255"),InetAddress.getByName("255.255.0.0"));
				} catch (UnknownHostException e) {
					if(Debug.on) Debug.print("IfController",Debug.WARNING,"Can't assign link local address");
				}
            } catch (UnknownHostException uhe) {
				uhe.printStackTrace();
            }
            touch();
        }	

    public Network(int type, String name) {
    	networktype=type;
    	networkname=name;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    	touch();
    }

    public Network(int type, String name, int chan) {
    	networktype=type;
    	networkname=name;
    	channel=chan;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    	touch();
    }

    public Network(int type, String name, int chan, String addr) {
        networktype=type;
        networkname=name;
        channel=chan;
        macaddr = addr;
        isInfrastructure = true;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
        touch();
    }
  
    // This constructor is (currently) used by LNM after consulting the VoucherManager
    public Network(int type, String name, int chan, String addr, byte[] keyb) {
    	networktype=type;
    	networkname=name;
    	channel=chan;
    	macaddr = addr;
        key = new byte[keyb.length];
		wepEnabled = true;
        System.arraycopy(keyb,0,key,0,keyb.length);
        isInfrastructure = true;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    	touch();
    }
  
    // This constructor is (currently) used by LNM after consulting the VoucherManager
    public Network(int type, String name, String addr, byte[] keyb) {
        networktype=type;
        networkname=name;
        macaddr = addr;
        key = new byte[keyb.length];
		wepEnabled = true;
        System.arraycopy(keyb,0,key,0,keyb.length);
        isInfrastructure = true;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
        touch();
    }
  
    public Network(int type, String name, String macaddr, boolean isInfrastructure, boolean wepEnabled) {
        this.networktype=type;
        this.networkname=name;
        this.macaddr = macaddr;
        this.isInfrastructure = isInfrastructure;
        this.wepEnabled = wepEnabled;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
        touch();
    }

    public Network(String netstr) {
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
        String gwstring;
        netstr = netstr.trim();
        int index = netstr.indexOf(':');
        gwstring = netstr.substring(0,index);
        port = Integer.parseInt(netstr.substring(index+1));
        try {
            gateway = InetAddress.getByName(gwstring);
			gwbytes = gateway.getAddress();
        } catch (UnknownHostException e) {
            e.printStackTrace();
        } 
        networktype = Network.SPHERE;
        networkname = "none"; //don't rely on this for ESSID configuration
        touch();
    }
    
    public void touch() {
        timeseen = (new Date()).getTime();
    }

    public long getTime() {
        return timeseen;
    }
   
    public String getMAC() {
        return macaddr;
     } 
 
    public InetAddress getGateway() {
        if(gateway == null && gwbytes!=null)
			try {
				gateway = InetAddress.getByAddress(gwbytes);
			} catch (UnknownHostException uhe) {}
		return gateway;
    }
    
    public int getPort() {
    	return port;
    }
    
    public boolean networkEquals(Object o) {
    	Network n = (Network) o;
		try {
		if(gateway==null && gwbytes!=null) 
			gateway = InetAddress.getByAddress(gwbytes);
		if(n.gateway==null && n.gwbytes!=null)
			n.gateway = InetAddress.getByAddress(n.gwbytes);
		}catch (UnknownHostException uhe) {}
    	if(n.gateway!=null && gateway!=null) {
			//System.out.println("Comparing " + gateway.getHostAddress() + " to " + n.gateway.getHostAddress() + " : " + gateway.equals(n.gateway));
			return gateway.equals(n.gateway); 
			
			//TODO: if gateway is a meta-sphere, this will yield false positives
    	}
    	if(n.gateway!=null && gateway==null) return false;
    	if(n.gateway==null && gateway!=null) return false;
    	else if(n.networkname != null && networkname != null && n.networkname.equals(networkname)) return true;
    	else return false;
    }

    public boolean equals(Object o) {
    	Network n = (Network) o;
        boolean macaddrsequal = false;
        if(n.macaddr != null) {
            if(macaddr != null) {
                if(n.macaddr.equals(macaddr)) macaddrsequal = true;
            } 
        } else if (macaddr == null) macaddrsequal = true;
        
        if(n.networkdesc.equals(networkdesc) &&
           n.networktype==networktype && 
    	   n.port==port &&
    	   n.channel==channel &&
    	   //n.networkname.equals(networkname) &&
    	   n.isInfrastructure == isInfrastructure &&
    	   macaddrsequal && networkEquals(n)) return true;
		
	/*
		System.out.println(n.networkdesc + "," + networkdesc);
		System.out.println(n.networktype + "," + networktype);
		System.out.println(n.port + "," + port);
		System.out.println(n.channel + "," + channel);
		System.out.println(n.networkname + "," + networkname);
		System.out.println(n.isInfrastructure + "," + isInfrastructure);
		System.out.println(n.macaddr + "," + macaddr);
		//System.out.println(n.getGateway().toString() + "," + getGateway().toString());
		*/
		
		return false;
    }
    
    public void setisInfrastructure(boolean isInfrastructure) {
    	this.isInfrastructure=isInfrastructure;
	}

    public void setwepEnabled(boolean haswepEnabled) {
    	wepEnabled=haswepEnabled;
	}
		
    public void setGateway(InetAddress gw) {
	gateway = gw;
	gwbytes = gateway.getAddress();
	
    }
   
    public void setDHCP(boolean dhcp) {
	answersDHCP = dhcp;
    }  
  
    public boolean answersDHCP() {
	return answersDHCP;
    }

    public boolean hasMac(String nmacaddr) {
	if(nmacaddr.equals(macaddr)) return true;
	else return false;
    }
    
    public void setNetworkType(int type) {
        networktype = type;
    }

    public int networkType() { 
		return networktype;
	} 
    public String networkName() { 
		return networkname;
	} 

    public void setNetworkName(String netname) {
        this.networkname = netname;
    }
    
    public void addGroup(String gname)
    {
        if(!(groupAffiliation.contains(gname)))
            groupAffiliation.addElement(gname);
    }
    
    public Vector getGroup()
    {
        return groupAffiliation;
    }
    
    public void setApps(Vector apps)
    {
        relevantApps = (Vector)(apps.clone());
    }
    
    public void addApp(String appname)
    {
        if(!(relevantApps.contains(appname)))
            relevantApps.addElement(appname);
    }
    
    public Vector getApps()
    {
        return relevantApps;
    }
    
	public int networkChannel() {
		return channel;
	}

	public int networkMode() {
		return isInfrastructure == false ? ADHOC : INFRASTRUCTURE;
	}
	
    
	
	
    public String writeOut() {
	StringBuffer sb = new StringBuffer();
	sb.append("<network name=\""+networkname);
	sb.append("\" channel=\""+channel);
	sb.append("\" isInfrastructure=\""+isInfrastructure);
	if(gateway!=null)
		sb.append("\" gw=\""+gateway.toString());
	else
		if(gwbytes!=null) try {
			sb.append("\" gw=\""+InetAddress.getByAddress(gwbytes).toString());
		} catch (UnknownHostException uhe) {}
		else
		sb.append("\" gw=\"null");
	sb.append("\" answersDHCP=\""+answersDHCP);
	sb.append("\">");
	return new String(sb);
    }
    
    
    static public Network readIn(String netdesc) {
	//NetworkParser np = new NetworkParser(netdesc);
	//Network newnet = np.parse();
	//if(newnet.networkname == null) return null; //don't allow null names
	//if(newnet.networkname.length() == 0) return null; //don't allow 0-length names
	//return newnet;
    	return null;
    }
    
    public void setAttr(String attr, String value) {
	int vallen = value.length();
	if(vallen >= 2)
	    value = value.substring(1,vallen-1);
	if(attr.equals("name")) networkname=value;
	
	if(attr.equals("channel")) channel=Integer.parseInt(value.trim());
	
	if(attr.equals("port")) port=Integer.parseInt(value.trim());
	
	if(attr.equals("isInfrastructure")) isInfrastructure=(value.equals("true") ? true : false);
	if(attr.equals("mac")) macaddr=value;
    
	if(attr.equals("gw")) 
	    try {
		value = value.substring(1,value.length());
		gateway=InetAddress.getByName(value);
		gwbytes = gateway.getAddress();
	    } catch (UnknownHostException uhe) {uhe.printStackTrace();}

	if(attr.equals("answersDHCP")) answersDHCP=(value.equals("true") ? true : false);
    }
    
    public String joinArgs() {
	
	StringBuffer sb = new StringBuffer();
	sb.append("e,");
	sb.append(networkname);
	sb.append(",m,");
	sb.append(0);
	//sb.append(networkMode());
	//if(isInfrastructure) return new String(sb);
	//else sb.append(" channel " + channel);
	
	
	//KE//if( PanoplyClient.qc.nc.hasEntry(this)) sb.append(PanoplyClient.qc.nc.getExtraJoinArgs(this));
	return new String(sb);
	
    }
    
    public String gwString() {
		final String empty = "";
		if(gateway!=null)
		return new String(gateway.toString() + ":"+port);
		if(gwbytes!=null) try {
			return new String(InetAddress.getByAddress(gwbytes).toString() + ":"+port);
		} catch (UnknownHostException uhe) { }
		return empty;
    }
    
  
    public String toString() {
	return (new String(gateway+"/"+networkname+"/"+channel+"/"+macaddr+"/"+timeseen));
    }	
    /**
     * @param port The port to set.
     */
    public void setPort(int port) {
        this.port = port;
    }

    public String getNetworkDesc() {
        return networkdesc;
    }

    public void setNetworkDesc(String networkdesc) {
        this.networkdesc = networkdesc;
    }
	
	public boolean getWepEnabled() {
		return wepEnabled;
	}
	
	public byte[] getKey() {
		return key;
	}
	
	public void setForceConfig(boolean conf) {
		forceConfig = conf;
	}
	public boolean getForceConfig() {
		return forceConfig;
	}
}
