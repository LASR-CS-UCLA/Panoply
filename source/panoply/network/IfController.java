package panoply.network;


import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.UnknownHostException;

import sun.security.krb5.internal.crypto.n;

public class IfController {
    private static boolean library_loaded = false;
    private String      device = null;
    private InetAddress ip = null; //IP address for this interface
    private InetAddress gw = null; //Gateway address
    private InetAddress bc = null; //Broadcast address
    private InetAddress nm = null; //Netmask
    private boolean useDHCP = false; 
    
    
    public IfController(String device) {
        this.device = device;
        init();
    }
    
    private void init() {
        if(!library_loaded) {
            try {
                System.loadLibrary("ifcontroller");
                } catch (Exception e) {e.printStackTrace();}

            library_loaded = true;
        }
        
    }
    
    public void SetIfParameters(InetAddress ip, InetAddress gw, InetAddress bc, InetAddress nm) {
        this.bc = ip;
        this.gw = gw;
        this.bc = bc;
        this.nm = nm;
        
        ConfigureInterface(device, "i," + ip.getHostAddress() + ",g,"
                + gw.getHostAddress() + ",b," + bc.getHostAddress() + ",n,"
                + nm.getHostAddress() + ",|");
        
    }
    
    public void setDHCP(boolean usage) {
        useDHCP = usage;
    }

    //poke DHCP and grab an IP address
    public void startDHCP() {

        Runtime rt = Runtime.getRuntime();
        String clientapp = "/sbin/dhclient";

        try {
            (rt.exec("rm /var/state/dhcp/dhclient.leases")).waitFor();
            (rt.exec(clientapp + " " + device)).waitFor();
            (rt.exec("killall " + clientapp)).waitFor();
             } catch (Exception ioe) {ioe.printStackTrace();}
        
    }

    public InetAddress getBroadcastAddress()  {
		try {
			return Inet4Address.getByAddress(getBroadcastAddress(device));
		} catch (UnknownHostException uhe) { return null; }
    }
	
	protected native void ConfigureInterface(String dev, String cmd);
    
    protected native byte[] getBroadcastAddress(String dev);
    public static void main(String args[]) {
        IfController iface = new IfController(args[0]);
		byte bcbytes[] = iface.getBroadcastAddress(args[0]);
		try {
		InetAddress bc = Inet4Address.getByAddress(bcbytes);
		System.out.println(bc.toString());
		} catch (UnknownHostException uhe) { }
	}
}
