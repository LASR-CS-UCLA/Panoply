package panoply.network;

import java.util.*;
import java.io.*;
import java.net.*;
import java.lang.*;

public class NetworkUtils {

    public static InetAddress getBoundAddress(String dev) {
	InetAddress localadd = null;
	NetworkInterface nic = null;
	try {
	    nic = NetworkInterface.getByName(dev);
	} catch (SocketException se) {se.printStackTrace();}
	Enumeration addresses = nic.getInetAddresses();
	while(!(localadd instanceof Inet4Address)) {
	localadd = (InetAddress) addresses.nextElement();
	}
	return localadd;
    }


    /** Parse /proc/net/route and return the default gateway
     ** associated with the specified device.
     **/
    
    
    public static InetAddress getDefaultGateway(String dev) {
	File fp = new File("/proc/net/route");
	Vector routes = null;
        int except = 1;
	do {
	try {
	    if(except==0) Thread.sleep(500);
	    FileInputStream fis = new FileInputStream(fp);
	    BufferedReader br = new BufferedReader(new InputStreamReader(fis));
	    routes = new Vector();
	    br.readLine();
	while(br.ready()) {
	    routes.addElement(br.readLine());
	}
	} catch (Exception e) {
	    except = 0;
	    System.err.println("NetworkUtils: Error reading /proc/net/route--retrying"); 
	}
	} while(except == 0);
	
	Enumeration routeenum = routes.elements();
	while(routeenum.hasMoreElements()) {
	    String route = (String) routeenum.nextElement();
	    StringTokenizer st = new StringTokenizer(route," \t",false);
	    if(st.nextToken().equals(dev) && st.nextToken().equals("00000000")) {
		String reversehex = st.nextToken().toLowerCase();
		InetAddress gwip = null;
		byte iparray[] = new byte[4];
		for(int i=0;i<4;i++) {
		    iparray[4-i-1] = (new Integer( (Character.digit(reversehex.charAt(2*i),16) << 4) | Character.digit(reversehex.charAt(2*i+1),16))).byteValue(); 
		}
		try{ 
		gwip = InetAddress.getByAddress(iparray);
		} catch (UnknownHostException uhe) {};
		//System.out.println("IP: " + getBoundAddress(dev) + " Gateway: " + gwip);
		return gwip;
	    }
	}

	return null;

    }

    /** 
     ** parse /proc/net/route and identify if there's a default route
     ** associated with the specified interface.
    **/

    public static boolean hasDefaultGateway(String dev) {
	File fp = new File("/proc/net/route");
	Vector routes = null;
	    try {
		FileInputStream fis = new FileInputStream(fp);
		BufferedReader br = new BufferedReader(new InputStreamReader(fis));
		routes = new Vector();
		br.readLine();
		while(br.ready()) {
		    routes.addElement(br.readLine());
		}
	    } catch (Exception e) {

		System.err.println("NetworkUtils: Error reading /proc/net/route --retrying"); 
		try {
		Thread.sleep(500);
		} catch (InterruptedException ie) {//do nothing 
		}
		return hasDefaultGateway(dev);
	    }
	    
	
	Enumeration routeenum = routes.elements();
	while(routeenum.hasMoreElements()) {
	    String route = (String) routeenum.nextElement();
	    StringTokenizer st = new StringTokenizer(route," \t",false);
	    if(st.nextToken().equals(dev) && st.nextToken().equals("00000000")) return true;
	}
	return false;
    }

}
