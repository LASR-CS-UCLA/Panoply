/*
 * Created on Feb 24, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman.advertising;

import java.util.*;

import panoply.doorman.*;
import panoply.event.*;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.log.PanoplyLogger;

/**
 * @author kfe
 * 
 * TODO To change the template for this generated type comment go to Window -
 * Preferences - Java - Code Style - Code Templates
 */
public class AdvertisementManager extends DefaultStatelessAnalyzerObject implements Runnable {
    Doorman dm;
    ArrayList adifs;
    Thread admgr;
    protected boolean killed;
    protected boolean paused;
    protected boolean hasconnection = false;
	
    public AdvertisementManager(Doorman dm) {
        this.dm = dm;
        adifs = new ArrayList();      
        
        PanoplyAnalyzerEvent anaEvent = null;
        if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyObjectCreated(this);

        String ifacestr = SpherePrefs.getProperty("AdvertisementInterface");
        //if(Debug.on) Debug.println("AdvertisementInterface: " + ifacestr + "********************************************************************************************************");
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
                    if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(iface, this, anaEvent);          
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
        if(Debug.on) Debug.println("AdvertisementManager",Debug.INFO,"Starting thread");
	    admgr = new Thread(this,"AdvertisementManager");
	    admgr.start();
    }
    
    public void run() {
        
        
    }
    
    
    public void pause(int flags) {
        paused = true;
        stop(flags);
    }
    
//    public void unpause(int flags) {
 //       paused = false;
 //       start(flags);
        
 //   }
    /***************************************************************************
	 * start -- this method starts all configured advertising interfaces.
	 * 
	 **************************************************************************/
    

     public void start(int flags, String gid, long timer, boolean repeat) {
        AdvertisementInterface iface;
        for(int i = 0; i<adifs.size();i++) {
            iface = (AdvertisementInterface) adifs.get(i);
			
			if((iface.getFlags() & flags) == flags) {
			
				iface.scheduleAdvertisement(gid, timer, repeat); //setup the timer for the 
											     //event
			}
            
        }
	}
        

    /***************************************************************************
	 * stop -- this method stops all configured discovery interfaces.
	 * 
	 **************************************************************************/
    
    public void stop(int flags) {
        AdvertisementInterface iface;
        for(int i = 0; i<adifs.size();i++) {
            iface = (AdvertisementInterface) adifs.get(i);
         // iface.stopDiscovery();
        }
    }

    public void addAndStartAdvertisementInterface(AdvertisementInterface discmodule) {
        adifs.add(discmodule);
      // discmodule.startDiscovery();
    }
    
	public boolean hasConnection() {
		return hasconnection;
	}
}
