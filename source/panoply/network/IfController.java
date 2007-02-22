package panoply.network;


import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Hashtable;
import panoply.utils.debug.Debug;

import analyzer.*;
import panoply.apps.analyzer.*;

public class IfController {
    private static boolean library_loaded = false;
    private String      device = null;
    private InetAddress ip = null; //IP address for this interface
    private InetAddress gw = null; //Gateway address
    private InetAddress bc = null; //Broadcast address
    private InetAddress nm = null; //Netmask
    private boolean useDHCP = false; 
	static Hashtable<String,IfController> ifcontrollers = new Hashtable<String,IfController>();
    
    public IfController(String device) {
        this.device = device;
        init();

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
		if(ifcontrollers.get(device)==null) {
			ifcontrollers.put(device,this);
		}
    }
    
    private void init() {
        if(!library_loaded) {
            try {
                System.loadLibrary("ifcontroller");
                } catch (Exception e) {e.printStackTrace();}

            library_loaded = true;
        }
        
    }
   
	public static IfController getIfController(String device) {
		System.out.println("Calling IfController getIfController on " + device);
		IfController ifc = ifcontrollers.get(device);
		if(ifc==null) 
			ifc = new IfController(device);
		return ifc;
	}
    
    public void SetIfParameters(InetAddress ip, InetAddress gw, InetAddress bc, InetAddress nm) {
        this.bc = ip;
        this.gw = gw;
        this.bc = bc;
        this.nm = nm;
        
		StringBuffer args = new StringBuffer();
		if(ip!=null) args.append("i,"+ip.getHostAddress());
		if(gw!=null) {
			if(ip!=null) args.append(",");
			args.append("g,"+gw.getHostAddress());
		}
		if(bc!=null) {
			if(gw!=null||ip!=null) args.append(",");
			args.append("b,"+bc.getHostAddress());
		}
		if(nm!=null) {
			if(bc!=null||gw!=null||ip!=null) args.append(",");
			args.append("n,"+nm.getHostAddress());
		}
		
		args.append(",|");
		Debug.println("IfController",Debug.INFO,"Configuring interface " + device + " with string " + args.toString());
        ConfigureInterface(device, args.toString());
        
    }
    
    public void setDHCP(boolean usage) {
        useDHCP = usage;
    }

    //run DHCP with a timeout
	//blocks until DHCP completes or timeout is reached
    public void startDHCP(long timeout) {
		long dhcpstart = System.currentTimeMillis();
		/*
		 boolean gotaddress = false;
		DHCPSocket mySocket = null;
		try {
            mySocket = 
		new DHCPSocket(DHCPMessage.CLIENT_PORT); // create socket
            String hwaddr = SpherePrefs.getProperty("NetworkHardwareAddress",null);
			if(hwaddr == null) { 
				System.out.println("Need to specify NetworkHardwareAddress in panoply.properties");
				System.exit(1);
			}
			
			Client dhcpClient = new Client(mySocket, hwaddr);
			System.out.println("Sending a DHCPDISCOVER");
			DHCPMessage response = dhcpClient.sendDiscover();
			while(!gotaddress) {
				if(response == null) continue;
				switch(response.getOption(53)[0]) {
					case DHCPMessage.OFFER:
					    System.out.print("Received a DHCPOFFER for ");
					    System.out.println(Client.bytesToString(response.getYiaddr()));
						
					    //messageIn.printMessage();
					    response = dhcpClient.SendRequest(response);
					    break;
					case DHCPMessage.ACK:
					    System.out.print
						("Received an DHCPACK, router is ");
						System.out.println(Client.bytesToString(response.getOption(3)));
						gotaddress = true;
					    break;
					case DHCPMessage.NAK:
					    System.out.println("Received DHCPNAK... ");
					    //messageIn = SendDiscover();
					    break;
						}
			}
        } catch (java.net.BindException e1) {
		System.err.println("Socket Bind Error: ");
		System.err.print("Another process is bound to this port\n");
		System.err.print("or you do not have access to bind a process ");
		System.err.println("to this port");
        } catch (SocketException se) {
			se.printStackTrace();
        }
		if(mySocket!=null) mySocket.close();
		*/
		Runtime rt = Runtime.getRuntime();
	    String clientexec[] = new String[] {"/sbin/dhclient",device};
			
        try {
            (rt.exec("rm /var/state/dhcp/dhclient.leases")).waitFor();
            //if(Debug.on) Debug.println("IfController",Debug.DETAIL,"Running dhclient at " + dhcpstart);
			Process dhcpprocess = rt.exec(clientexec);

			if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
					dhcpprocess,		// createdObject
					this, 				// creatorObject
					null				// no causer
					);
			
			synchronized (dhcpprocess) {
				dhcpprocess.wait(timeout);
			}
			if(Debug.on) Debug.println("IfController",Debug.DETAIL,"DHCP took " + (System.currentTimeMillis()-dhcpstart));			
			dhcpprocess.destroy();
			(rt.exec("killall dhclient")).waitFor();
		} catch (Exception ioe) {
			ioe.printStackTrace();
		}		 				
    }

    public InetAddress getBroadcastAddress()  {
		try {
			return Inet4Address.getByAddress(getBroadcastAddress(device));
		} catch (UnknownHostException uhe) { return null; }
    }
	
	 public InetAddress getNetmask()  {
			try {
				return Inet4Address.getByAddress(getNetmask(device));
			} catch (UnknownHostException uhe) { return null; }
	    }
	
	 
	 public InetAddress getNetwork()  {
			try {
				return Inet4Address.getByAddress(getNetwork(device));
			} catch (UnknownHostException uhe) { return null; }
	    }
	 
	 public boolean addressInNetwork(InetAddress addr) {
		 return isInNetwork(addr.getAddress(),device);
	 }

	protected static byte[] getNetwork(String dev) {
		byte ipaddr[] = getIfAddress(dev);
		byte nm[] = getNetmask(dev);
		byte result[] = applyMask(ipaddr,nm);
		return result;
	}
	 
	protected static byte[] applyMask(byte target[], byte mask[]) {
		byte result[] = new byte[4];
		result[0] = (byte) (target[0] & mask[0]);
		result[1] = (byte) (target[1] & mask[1]);
		result[2] = (byte) (target[2] & mask[2]);
		result[3] = (byte) (target[3] & mask[3]);
		return result;
	}
	protected static boolean isInNetwork(byte addr[],String dev) {
		byte network[] = getNetwork(dev);
		byte netmask[] = getNetmask(dev);
		byte result[] = applyMask(addr,netmask);
		
		for(int i = 0;i<result.length;i++) {
			if(result[i]!=network[i]) return false;
		}

		return true;
	}
	protected native void ConfigureInterface(String dev, String cmd);
   	
	public static native boolean isIfUp(String dev);
	
	public static native boolean setIfUp(String dev);
	
	protected static native String[] getInterfaces();
	
	protected static native byte[] getIfAddress(String dev); 	
	
    protected static native byte[] getBroadcastAddress(String dev);

    protected static native byte[] getNetmask(String dev);

	
    public static void main(String args[]) {
        IfController iface = new IfController(args[0]);
		System.out.println("isIfUp: " + isIfUp(args[0]));
		try {
		
		System.out.println("ifAddress: " + InetAddress.getByAddress(iface.getIfAddress(args[0])));
		System.out.println("Netmask: " + InetAddress.getByAddress(iface.getNetmask(args[0])));
		System.out.println("Network: " + InetAddress.getByAddress(iface.getNetwork(args[0])));
		} catch (Exception e) {}
		String []ifs = iface.getInterfaces();
		for(int i = 0;i<ifs.length;i++)
			System.out.println("iface:" + ifs[i]);
    }
}
