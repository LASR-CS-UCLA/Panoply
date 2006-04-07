package panoply.network;


import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import panoply.utils.debug.Debug;

public class IfController {
    private static boolean library_loaded = false;
    private String      device = null;
    private InetAddress ip = null; //IP address for this interface
    private InetAddress gw = null; //Gateway address
    private InetAddress bc = null; //Broadcast address
    private InetAddress nm = null; //Netmask
    private boolean useDHCP = false; 
    static long DHCPTIMEOUT = 10000;
    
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
        ConfigureInterface(device, args.toString());
        
    }
    
    public void setDHCP(boolean usage) {
        useDHCP = usage;
    }

    //run DHCP with a timeout
	//blocks until DHCP completes or timeout is reached
    public void startDHCP() {
	        Runtime rt = Runtime.getRuntime();
	        String clientapp = "/sbin/dhclient";
			long dhcpstart = System.currentTimeMillis();
	        try {
	            (rt.exec("rm /var/state/dhcp/dhclient.leases")).waitFor();
	            //if(Debug.on) Debug.println("IfController",Debug.DETAIL,"Running dhclient at " + dhcpstart);
				Process dhcpprocess = (rt.exec(clientapp + " " + device));
				synchronized (dhcpprocess) {
					dhcpprocess.wait(DHCPTIMEOUT);
				}
				if(Debug.on) Debug.println("IfController",Debug.DETAIL,"DHCP took " + (System.currentTimeMillis()-dhcpstart));			
				dhcpprocess.destroy();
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
