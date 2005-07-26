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
import panoply.apps.*;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class DiscoveryManager implements Runnable {
    Doorman dm;
    ArrayList<DiscoveryInterface> discoveryifs;
    Thread discmgr;
    protected boolean killed;
    protected boolean paused;
    
    public DiscoveryManager(Doorman dm) {
        this.dm = dm;
        discoveryifs = new ArrayList<DiscoveryInterface>();         

        String ifacestr = SpherePrefs.getProperty("DiscoveryInterface");
        System.out.println(ifacestr);
        String ifaces[] = null;
        DiscoveryInterface iface = null;
        if(ifacestr !=null) {
            ifaces = ifacestr.split(",");
            if(ifaces == null) {
                ifaces = new String[1];
                ifaces[0] = ifacestr;
            }
        }
        if(ifaces !=null)
        for(String interfaceName : ifaces) {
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
        if(Debug.on) Debug.println("DiscoveryManager: starting thread");
    discmgr = new Thread(this);
    discmgr.start();
    }
    
    public void run() {
        boolean hasconnection = false;
        while(!killed) {
            while(dm.findconnections && !killed) {
                if( (dm.sif.receivingPackets() || (dm.sif.hasRoute() && dm.sif.routeAvailable())) && !paused) {
                    if(!hasconnection) { //transition from disconnected to connected
                        dm.queueEvent(new ConnectivityUpdate(new EventSubType(EventSubType.SUCCESS)));
                        stop();
                    }
                    hasconnection = true;
                    try {
                        Thread.sleep(5000);
                    } catch (InterruptedException e) {
                        // TODO Auto-generated catch block
                        e.printStackTrace();
                    }
                } else { //we're looking for networks
                    if(Debug.on) {
                        Debug.println("DiscoveryManager: Lost connectivity");
                        Debug.println("DiscoveryManager: hasRoute() is " + dm.sif.hasRoute());
                        if(dm.sif.hasRoute())
                        Debug.println("DiscoveryManager: routeAvailable () is " + dm.sif.routeAvailable());
                    }
                    hasconnection = false;
                    if(dm.findconnections && !paused) { 
                        if(Debug.on) Debug.println("DiscoveryManager: requesting connectivity update");
                        dm.queueEvent(new ConnectivityUpdate(new EventSubType(EventSubType.REQUEST)));
                        start();
                    }
                    try {Thread.sleep(5000);}catch (InterruptedException e){}
                }
            }
        }
        
    }
    
    
    public void pause() {
        paused = true;
        stop();
    }
    
    public void unpause() {
        paused = false;
        start();
        
    }
    /******************************************************************
     * start -- this method starts all configured discovery interfaces. 
     *
     *****************************************************************/
    
    public void start() {
        System.out.println("Starting discovery....");
        for(DiscoveryInterface iface : discoveryifs) {
            iface.startDiscovery();
        }
    }

    /******************************************************************
     * stop -- this method stops all configured discovery interfaces. 
     *
     *****************************************************************/
    
    public void stop() {
        for(DiscoveryInterface iface : discoveryifs) {
            iface.stopDiscovery();
        }
    }

    public void addAndStartDiscoveryInterface(DiscoveryInterface discmodule) {
        discoveryifs.add(discmodule);
        discmodule.startDiscovery();
    }
    
}
