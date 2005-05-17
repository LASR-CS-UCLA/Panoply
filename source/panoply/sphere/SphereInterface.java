package panoply.sphere;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;

import panoply.utils.debug.Debug;

public class SphereInterface {
    public boolean isBound = false;
    protected NetworkInterface nif = null;
    
    public SphereInterface(String strnif) {
        try {
            nif = NetworkInterface.getByName(strnif);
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
    
    
}
