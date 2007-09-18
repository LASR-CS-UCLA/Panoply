/*
 * Created on Feb 24, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman.discovery;

import java.util.*;

import panoply.doorman.*;
import panoply.event.*;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.log.PanoplyLogger;

/**
 * @author kfe
 */
public class DiscoveryManager extends EventSender implements Runnable {
    Doorman dm;
    ArrayList discoveryifs;
    Thread discmgr;
    protected boolean killed;
    protected boolean paused;
    protected boolean hasconnection = false;
	protected long timeToDiscover = 1000;
	
    public DiscoveryManager(Doorman dm) {
        this.dm = dm;
		setOutgoingEventHandler(dm);		// where all outgoing event will be sent to
        discoveryifs = new ArrayList();        
        
        PanoplyAnalyzerEvent anaEvent = null;
        if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyObjectCreated(this); 

        String ifacestr = SpherePrefs.getProperty("DiscoveryInterface");
        if(Debug.on) Debug.println("DiscoveryInterface",Debug.INFO, ifacestr);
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
                    if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(iface, this, anaEvent);                     
                } catch (ClassNotFoundException e) {
                    e.printStackTrace();
                } catch (InstantiationException e) {
                    e.printStackTrace();
                } catch (IllegalAccessException e) {
                    e.printStackTrace();
                }
            }
        }
        if(Debug.on) Debug.println("DiscoveryManager: starting thread");
	    discmgr = new Thread(this,"DiscoveryManager");
	    discmgr.start();
    }
    
	public void changeToAggressive() {
        Debug.println("DiscoveryManager",Debug.INFO,"Changing to agressive discovery mode");
		timeToDiscover = 2000;
	}
	
	public void changeToLessAggressive() {
		Debug.println("DiscoveryManager",Debug.INFO,"Changing to less agressive discovery mode");
		timeToDiscover = 60000;
	}
	
    public void run() {
        
        boolean recvpkts = false;
        boolean hasroute = false;
        boolean routeavail = false;
        boolean islinked = false;
		int count = 0;
        while(!killed ) {
            
            //while(discoveryifs.size()>0 && dm.findconnections && !killed) {
			while(dm.findconnections && !killed) {
                recvpkts = dm.sif.receivingPackets();
                hasroute = dm.sif.hasRoute();
				if(dm.sif.isWireless) islinked = dm.sif.isLinked();
				else islinked=true;
                routeavail = !islinked ? false : (dm.sif.routeAvailable() || dm.sif.routeAvailable());
				if(dm.sif.isWireless) islinked = dm.sif.isLinked();
                if(Debug.on) Debug.println("DiscoveryManager", Debug.DETAIL,"isBound : " + dm.sif.isBound + " recvpkts : " + recvpkts + ", dm.sif.isWireless: " + dm.sif.isWireless + ", islinked: " + islinked +", paused: " + paused +  ", hasRoute: " + hasroute + " routeAvail: " + routeavail); 

                //if(dm.sif.isBound && (recvpkts || (dm.sif.isWireless && islinked) || (hasroute && routeavail)) && !paused) {
				if(dm.sif.isBound &&  hasroute  && !paused && routeavail) {
                    if(!hasconnection) { //transition from disconnected to connected
						if(Debug.on) Debug.println("DiscoveryManager",Debug.INFO," Acquired connectivity.");
                        sendMyEvent(new ConnectivityUpdate(new EventSubType(EventSubType.SUCCESS),true));
						count = 0;
						hasconnection = true;
                        //stop();
                    }
                    
                    try {
						//we're connected, but check again in a bit
                        Thread.sleep(4000); //TODO: make this configurable
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                } else { //we're looking for connectivity
                    hasconnection = false;
                    if(Debug.on) {
                        Debug.println("DiscoveryManager",Debug.INFO,"Lost connectivity");
                    }
                 
                    if(dm.findconnections && !paused) { 
                        
                        if(Debug.on) Debug.println("DiscoverManager",Debug.INFO,"DiscoveryManager: requesting connectivity update");
                        sendMyEvent(new ConnectivityUpdate(new EventSubType(EventSubType.REQUEST),count++,false));
                        start(DiscoveryControl.PHY);
                    }
					
                    try {Thread.sleep(timeToDiscover);}catch (InterruptedException e){}
                } //no connectivity and seeking it
                
            } //maintaining connectivity
            try {Thread.sleep(5000);}catch (InterruptedException e){}
        }
        
    }
    
    
    public void pause(int flags) {
        paused = true;
        //stop(flags);
    }
    
    public void unpause(int flags) {
        paused = false;
        //start(flags);
        
    }

    
    public void start(int flags) {
        if(Debug.on) Debug.print("DiscoveryManager",Debug.INFO,"Starting discovery....");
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
