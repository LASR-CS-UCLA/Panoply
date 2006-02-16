/*
 * Created on Feb 24, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman.advertising;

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
public class AdvertisementManager implements Runnable {
    Doorman dm;
    ArrayList discoveryifs;
    Thread discmgr;
    protected boolean killed;
    protected boolean paused;
    protected boolean hasconnection = false;
	
    public AdvertisementManager(Doorman dm) {
        this.dm = dm;
        discoveryifs = new ArrayList();         

        String ifacestr = SpherePrefs.getProperty("AdvertisementInterface");
        if(Debug.on) Debug.println("AdvertisementInterface: " + ifacestr);
        String ifaces[] = null;
        AdvertisementInterface iface = null;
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
                    iface = (AdvertisementInterface) interfaceClass.newInstance();
                    iface.setDoorman(dm);
                    this.addAndStartAdvertisementInterface(iface);
                    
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
        if(Debug.on) Debug.println("AdvertisementManager: starting thread");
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
                Debug.println("recvpkts : " + recvpkts + ", dm.sif.isWireless: " + dm.sif.isWireless + ", islinked: " + islinked +", paused: " + paused +  ", hasRoute() is " + hasroute); 
                if(dm.sif.isWireless) islinked = dm.sif.isLinked();
                if( (recvpkts || (dm.sif.isWireless && islinked) || (hasroute && routeavail)) && !paused) {
                    if(!hasconnection) { //transition from disconnected to connected
						if(Debug.on) Debug.println("AdvertisementManager: Acquired connectivity.");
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
                        Debug.println("AdvertisementManager: Lost connectivity");
                        Debug.println("recvpkts : " + recvpkts);
                        Debug.println("dm.sif.isWireless: " + dm.sif.isWireless);
                        Debug.println("islinked: " + islinked);
                        Debug.println("paused: " + paused);
                        Debug.println("AdvertisementManager: hasRoute() is " + hasroute);
                        if(hasroute)
                            Debug.println("AdvertisementManager: routeAvailable () is " + routeavail);
                    }
                 
                    if(dm.findconnections && !paused) { 
                        
                        if(Debug.on) Debug.println("AdvertisementManager: requesting connectivity update");
                        dm.queueEvent(new ConnectivityUpdate(new EventSubType(EventSubType.REQUEST)));
                        //start();
                    }
                    try {Thread.sleep(5000);}catch (InterruptedException e){}
                }
                
            }
            try {Thread.sleep(5000);}catch (InterruptedException e){}
        }
        
    }
    
    
    public void pause() {
        paused = true;
        stop();
    }
    
    public void unpause() {
        paused = false;
        //start();
        
    }
    /******************************************************************
     * start -- this method starts all configured discovery interfaces. 
     *
     *****************************************************************/
    
   /*
     public void start() {
        System.out.println("Starting discovery....");
        DiscoveryInterface iface;
        for(int i = 0; i<discoveryifs.size();i++) {
            iface = (DiscoveryInterface) discoveryifs.get(i);
            iface.startDiscovery();
            
        }
        }
        */

    /******************************************************************
     * stop -- this method stops all configured discovery interfaces. 
     *
     *****************************************************************/
    
    public void stop() {
        AdvertisementInterface iface;
        for(int i = 0; i<discoveryifs.size();i++) {
            iface = (AdvertisementInterface) discoveryifs.get(i);
         //   iface.stopDiscovery();
        }
    }

    public void addAndStartAdvertisementInterface(AdvertisementInterface discmodule) {
        discoveryifs.add(discmodule);
      //  discmodule.startDiscovery();
    }
    
	public boolean hasConnection() {
		return hasconnection;
	}
}
