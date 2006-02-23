/*
 * Created on Feb 24, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman.discovery;

import java.util.*;



import panoply.doorman.*;
import panoply.event.ConnectivityUpdate;
import panoply.event.*;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class DiscoveryManager implements Runnable {
    Doorman dm;
    ArrayList discoveryifs;
    Thread discmgr;
    protected boolean killed;
    protected boolean paused;
    protected boolean hasconnection = false;
	
    public DiscoveryManager(Doorman dm) {
        this.dm = dm;
        discoveryifs = new ArrayList();         

        String ifacestr = SpherePrefs.getProperty("DiscoveryInterface");
        if(Debug.on) Debug.println("DiscoveryInterface: " + ifacestr);
        String ifaces[] = null;
        DiscoveryInterface iface = null;
        if(ifacestr !=null) {
            ifaces = ifacestr.split(",");
            if(ifaces == null) {
                ifaces = new String[1];
                ifaces[0] = ifacestr;
            }
        }
        if(ifaces !=null) {
            String interfaceName;
            for(int k = 0; k<ifaces.length;k++) {
                interfaceName = ifaces[k];
                try {
                    Class interfaceClass = Class.forName(interfaceName);
                    iface = (DiscoveryInterface) interfaceClass.newInstance();
                    iface.setDoorman(dm);
                    this.addAndStartDiscoveryInterface(iface);
                    
                } catch (ClassNotFoundException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                } catch (InstantiationException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                } catch (IllegalAccessException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
            }
        }
        if(Debug.on) Debug.println("DiscoveryManager: starting thread");
    discmgr = new Thread(this);
    discmgr.start();
    }
    
    public void run() {
        
        boolean recvpkts = false;
        boolean hasroute = false;
        boolean routeavail = false;
        boolean islinked = false;
        while(!killed ) {
            
            while(discoveryifs.size()>0 && dm.findconnections && !killed) {
                
                recvpkts = dm.sif.receivingPackets();
                hasroute = dm.sif.hasRoute();
                routeavail = dm.sif.routeAvailable();
                Debug.println("DiscoveryManager", Debug.DETAIL,"recvpkts : " + recvpkts + ", dm.sif.isWireless: " + dm.sif.isWireless + ", islinked: " + islinked +", paused: " + paused +  ", hasRoute() is " + hasroute); 
                if(dm.sif.isWireless) islinked = dm.sif.isLinked();
                if( (recvpkts || (dm.sif.isWireless && islinked) || (hasroute && routeavail)) && !paused) {
                    if(!hasconnection) { //transition from disconnected to connected
						if(Debug.on) Debug.println("DiscoveryManager: Acquired connectivity.");
                        dm.queueEvent(new ConnectivityUpdate(new EventSubType(EventSubType.SUCCESS)));
                        hasconnection = true;
                        //stop();
                    }
                    
                    try {
                        Thread.sleep(5000);
                    } catch (InterruptedException e) {
                        // TODO Auto-generated catch block
                        e.printStackTrace();
                    }
                } else { //we're looking for connectivity
                    hasconnection = false;
                    if(Debug.on) {
                        Debug.println("DiscoveryManager: Lost connectivity");
                        Debug.println("recvpkts : " + recvpkts);
                        Debug.println("dm.sif.isWireless: " + dm.sif.isWireless);
                        Debug.println("islinked: " + islinked);
                        Debug.println("paused: " + paused);
                        Debug.println("DiscoveryManager: hasRoute() is " + hasroute);
                        if(hasroute)
                            Debug.println("DiscoveryManager: routeAvailable () is " + routeavail);
                    }
                 
                    if(dm.findconnections && !paused) { 
                        
                        if(Debug.on) Debug.println("DiscoveryManager: requesting connectivity update");
                        dm.queueEvent(new ConnectivityUpdate(new EventSubType(EventSubType.REQUEST)));
                        start(DiscoveryControl.PHY);
                    }
                    try {Thread.sleep(5000);}catch (InterruptedException e){}
                }
                
            }
            try {Thread.sleep(5000);}catch (InterruptedException e){}
        }
        
    }
    
    
    public void pause(int flags) {
        paused = true;
        stop(flags);
    }
    
    public void unpause(int flags) {
        paused = false;
        start(flags);
        
    }

    
    public void start(int flags) {
        Debug.print("DiscoveryManager",Debug.INFO,"Starting discovery....");
        DiscoveryInterface iface;
        for(int i = 0; i<discoveryifs.size();i++) {
			iface = (DiscoveryInterface) discoveryifs.get(i);
			if((iface.getFlags() & flags) == flags) {
	            iface.startDiscovery();
			}
            
        }
    }

    /******************************************************************
     * stop -- this method stops all configured discovery interfaces. 
     *
     *****************************************************************/
    
    public void stop(int flags) {
		DiscoveryInterface iface;
        for(int i = 0; i<discoveryifs.size();i++) {
            iface = (DiscoveryInterface) discoveryifs.get(i);
			if((iface.getFlags() & flags) == flags) {
				iface.stopDiscovery();
			}
        }
    }

    public void addAndStartDiscoveryInterface(DiscoveryInterface discmodule) {
        discoveryifs.add(discmodule);
        if(discmodule.getAutoStart())
			discmodule.startDiscovery();
    }
    
	public boolean hasConnection() {
		return hasconnection;
	}
}
