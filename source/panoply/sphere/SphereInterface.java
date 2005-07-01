package panoply.sphere;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.StringTokenizer;
import java.util.Vector;

import panoply.utils.debug.Debug;

public class SphereInterface {
    public boolean isBound = false;
    public InetAddress gateway = null;
    protected NetworkInterface nif = null;
    
    public SphereInterface(String strnif) {
        try {
            nif = NetworkInterface.getByName(strnif);
            if(nif==null) {
                System.err.println("Panoply System Error: Please up interface " + strnif);
                System.exit(0);
            }
            System.out.println("NetworkIface = " + nif.getDisplayName());
        } catch (NullPointerException npe) { 
            npe.printStackTrace();
        } catch (SocketException se) {
            se.printStackTrace();
        }
        if(nif != null) {
            Enumeration netenum = nif.getInetAddresses();
            //if the enum has any elements, there is at least one bound IP
            if(netenum.hasMoreElements()) { isBound = true;
            if(Debug.on) Debug.println( ((InetAddress) netenum.nextElement()) + " is bound to " + strnif );
            }
        }
    }
    public SphereInterface(NetworkInterface nif) {
        this.nif = nif;
        if(nif != null) {
            Enumeration netenum = nif.getInetAddresses();
            //if the enum has any elements, there is at least one bound IP
            if(netenum.hasMoreElements()) isBound = true;
        }
    }
    
    public void update() {
        if(nif != null) {
            Enumeration netenum = nif.getInetAddresses();
            //if the enum has any elements, there is at least one bound IP
            if(netenum.hasMoreElements()) isBound = true;
        }
    }
    
    public NetworkInterface getNif() {
        return nif;
    }
    public void setNif(NetworkInterface nif) {
        this.nif = nif;
    }
    
    
    public boolean hasRoute() {
        //if(gateway == null)
            getRoute();
        if(gateway == null) {
            return false;
        } else return true;
    }
    
    
    public boolean routeAvailable() {
        try {
            if(gateway.isReachable(1000)) {
                return true;
            }
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        return false;
        }
        
    
    
    //Platform dependent getRoute
    public void getRoute() {
        
        Vector<String> routingtable = new Vector();
        String routinginfo;
        StringTokenizer tokenizer;
        String dest;
        String gw;
        
        File routefile = new File("/proc/net/route");
        if(!routefile.canRead()) System.out.println("SphereIf: can't read " + routefile.getPath());
        FileInputStream fis;
        try {
            fis = new FileInputStream(routefile);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            System.err.println("**ERROR** SphereInterface: Linux specific interface called");
            //umm -- not running Linux?
            return;
        }
        InputStreamReader isr = new InputStreamReader(fis);
        BufferedReader br = new BufferedReader(isr);
        
        try {
            br.readLine();
            while(br.ready()) {
                
            routinginfo = br.readLine();
            if(routinginfo.contains(nif.getDisplayName().trim())) {
                tokenizer = new StringTokenizer(routinginfo);
                tokenizer.nextToken();
                dest = tokenizer.nextToken();
                gw = tokenizer.nextToken();
                
                /** IPv4 specific code **/
                /** TODO: test if IPv6 and deal appropriately **/
                
                if(dest.equals("00000000") && !gw.equals("00000000")) { //we have a default route
                        byte[] bytes = new byte[4];
                        //convert network order address to byte array
                        //
                        for(int i = 0; i<4; i++) {

                            bytes[3-i] = (byte) Integer.parseInt(gw.substring(i*2,i*2+2),16);
                        }
                        gateway = InetAddress.getByAddress(bytes);
                        //if(Debug.on) Debug.println("SphereInterface: Interface " + nif.getDisplayName() + " has a default gateway of " + gateway.getHostAddress());
                        return;
                }
            }
        }
        } catch (IOException ie) { ie.printStackTrace();}
        gateway = null;
    }
    
}
