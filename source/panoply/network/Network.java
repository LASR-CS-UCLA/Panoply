package panoply.network;

import java.io.*;
import java.lang.*;
import java.net.*;
import java.util.*;
import panoply.network.NetworkUtils;


public class Network implements Serializable {
	
	public enum Nettype {SPHERE, IEEE80211 }
	
    Nettype networktype = Nettype.SPHERE; 
    int channel = 0;
    int port = 0;//port used to access Sphere
    String networkname = null;
    String networkdesc = null;
    boolean managed = false;
    boolean wep = false;
    boolean answersdhcp = false;
    long timeseen = 0;
    InetAddress gateway = null;
    //byte []macaddr = new byte[] {0,0,0,0,0,0};
    String macaddr = null;
    Vector members = new Vector();
    
    public Network() {}
    
    public Network(String name, String iface) {  
        	networktype=Nettype.SPHERE;
        	networkname = name;
            gateway = NetworkUtils.getBoundAddress(iface);
    }	

    public Network(Nettype type, String name) {
	networktype=type;
	networkname=name;
	touch();
    }

    public Network(Nettype type, String name, int chan) {
	networktype=type;
	networkname=name;
	channel=chan;
	touch();
    }

    public Network(Nettype type, String name, int chan, String addr) {
	networktype=type;
	networkname=name;
	channel=chan;
	macaddr = addr;
	touch();
    }
  
    public Network(String netstr) {
        String gwstring;
        netstr = netstr.trim();
        int index = netstr.indexOf(':');
        gwstring = netstr.substring(0,index);
        port = Integer.parseInt(netstr.substring(index+1));
        try {
            gateway = InetAddress.getByName(gwstring);
        } catch (UnknownHostException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        } 
        networktype = Nettype.SPHERE;
        networkname = netstr;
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
	return gateway;
    }
    
    public int getPort() {
    	return port;
    }
    
    public boolean networkEquals(Object o) {
	Network n = (Network) o;
	if(n.gateway!=null && gateway!=null)
	    return gateway.equals(n.gateway);
	if(n.gateway!=null && gateway==null) return false;
	if(n.gateway==null && gateway!=null) return false;
	else if(n.networkname != null && n.networkname.equals(networkname)) return true;
	else return false;
    }

    public boolean equals(Object o) {
	Network n = (Network) o;
	if(n.networktype==networktype && 
	   n.port==port &&
	   n.channel==channel &&
	   n.networkname.equals(networkname) &&
	   n.managed == managed &&
	   //	   n.answersdhcp == answersdhcp &&
	   n.macaddr.equals(macaddr) &&
	   n.wep == wep) return true;
	
	return false;

    }
    
    public void setManaged(boolean ismanaged) {
    	managed=ismanaged;
	}

    public void setWEP(boolean haswep) {
    	wep=haswep;
	}
		
    public void setGateway(InetAddress gw) {
	gateway = gw;
    }
   
    public void setDHCP(boolean dhcp) {
	answersdhcp = dhcp;
    }  
  
    public boolean answersDHCP() {
	return answersdhcp;
    }

    public boolean hasMac(String nmacaddr) {
	if(nmacaddr.equals(macaddr)) return true;
	else return false;
    }
    

    public Nettype networkType() { 
		return networktype;
	} 
    public String networkName() { 
		return networkname;
	} 

	public int networkChannel() {
		return channel;
	}

	public String networkMode() {
		return managed == false ? "ad-hoc" : "managed";
	}
    
    public String writeOut() {
	StringBuffer sb = new StringBuffer();
	sb.append("<network name=\""+networkname);
	sb.append("\" channel=\""+channel);
	sb.append("\" managed=\""+managed);
	sb.append("\" gw=\""+gateway.toString());
	sb.append("\" answersdhcp=\""+answersdhcp);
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
	
	if(attr.equals("managed")) managed=(value.equals("true") ? true : false);
	if(attr.equals("mac")) macaddr=value;
    
	if(attr.equals("gw")) 
	    try {
		value = value.substring(1,value.length());
		gateway=InetAddress.getByName(value);
	    } catch (UnknownHostException uhe) {uhe.printStackTrace();}

	if(attr.equals("managed")) answersdhcp=(value.equals("true") ? true : false);
    }
    
    public String joinArgs() {
	
	StringBuffer sb = new StringBuffer();
	sb.append("e,");
	sb.append(networkname);
	sb.append(",m,");
	sb.append(0);
	//sb.append(networkMode());
	//if(managed) return new String(sb);
	//else sb.append(" channel " + channel);
	
	
	//KE//if( PanoplyClient.qc.nc.hasEntry(this)) sb.append(PanoplyClient.qc.nc.getExtraJoinArgs(this));
	return new String(sb);
	
    }
    
    public String gwString() {
        return new String(gateway.toString().substring(1) + ":"+port);
    }
    
  
    public String toString() {
	return (new String(networkname+"/"+channel+"/"+macaddr+"/"+timeseen));
    }	
    /**
     * @param port The port to set.
     */
    public void setPort(int port) {
        this.port = port;
    }
}
