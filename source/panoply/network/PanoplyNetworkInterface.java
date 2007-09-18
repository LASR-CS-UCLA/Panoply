package panoply.network;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.UnknownHostException;
import java.util.Enumeration;
import java.util.Vector;
import panoply.apps.analyzer.log.PanoplyLogger;



public class PanoplyNetworkInterface {
	String ifname;
	 
	static {
		IfController loc = IfController.getIfController("lo");

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				loc,							// createdObject
				Thread.currentThread(), 		// creatorObject
				null							// no causer
				);
	}
	public PanoplyNetworkInterface(String name) {
		ifname = name;

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);		
	}
	
	public String getDisplayName() {
		return ifname;
	}
	
	public static boolean isUp(String name) {
		return IfController.isIfUp(name);
	}
	
	public static boolean upInterface(String name) {
		return IfController.setIfUp(name);
	}
	public static PanoplyNetworkInterface getByName(String name) {
		if(!IfController.isIfUp(name)) return null;
		//if(!isConfigured(name)) return null;
/*		boolean isup;
		IfController ifc = new IfController(name);
		isup = ifc.isIfUp(name);
		if(isup) */
		return new PanoplyNetworkInterface(name);
		
	}
	
	public static boolean isConfigured(String name) {
		String ifs[] = IfController.getInterfaces();
		if(ifs == null) return false;
		for(int i = 0;i<ifs.length;i++) {
			if(ifs[i].equals(name)) return true;
		}
		return false;
	}
	
	public Enumeration<InetAddress> getInetAddresses() {
		Vector v = new Vector(); 
		String ifs[] = IfController.getInterfaces();
		boolean ifisup = false;
		if(ifs == null) return v.elements();
		for(int i = 0;i<ifs.length;i++) {
			if(ifs[i].equals(ifname)) ifisup = true;
		}
		if(!ifisup) return v.elements();
		try {
			v.add(InetAddress.getByAddress(IfController.getIfAddress(ifname)));
		} catch (UnknownHostException uhe) {
		
		}
		return v.elements();
	}
	
	public static void compare(String name) {
		try {
			System.out.println("isUp: "+IfController.isIfUp(name));
			System.out.println("isConfigured: " + isConfigured(name));
			System.out.println("PNI: getByName: " + getByName(name));
			System.out.println("NI: getByName: " + NetworkInterface.getByName(name));
			Enumeration ifs = ( new PanoplyNetworkInterface(name)).getInetAddresses();
			if(ifs.hasMoreElements())
			System.out.println("PNI: getInetAddresses: ");
			
			while(ifs.hasMoreElements())
				System.out.println(((InetAddress)ifs.nextElement()).getHostAddress());
			
			NetworkInterface nif = NetworkInterface.getByName(name);
			if(nif!=null) {
				System.out.println("NI: getInetAddresses: ");	
				ifs = nif.getInetAddresses();
				while(ifs.hasMoreElements())
					System.out.println(((InetAddress)ifs.nextElement()).getHostAddress());
			}
			String nifs[] = IfController.getInterfaces();
			if(nifs.length>0) {
			System.out.println("PNI: getNetworkInterfaces: ");
			for(int i = 0;i<nifs.length;i++)
				System.out.println(nifs[i]);
			}
			Enumeration<NetworkInterface> netifs = NetworkInterface.getNetworkInterfaces();
			System.out.println("NI: getNetworkInterfaces: ");
			while(netifs.hasMoreElements())
				System.out.println(netifs.nextElement().getDisplayName());
	} catch (Exception e) {e.printStackTrace(); }
	
	}
}
