/*
 * Created on Feb 24, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman.discovery;

import java.util.*;

import panoply.doorman.*;
import panoply.sphere.SpherePrefs;
import panoply.apps.*;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class DiscoveryManager {
    Doorman dm;
    ArrayList<DiscoveryInterface> discoveryifs;
    
    
    public DiscoveryManager(Doorman dm) {
        this.dm = dm;
        discoveryifs = new ArrayList<DiscoveryInterface>();         
        //TODO: read module set from properties 
        //and dynamically load set of Discovery modules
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
        
    }
    
    /******************************************************************
     * start -- this method starts all configured discovery interfaces. 
     *
     *****************************************************************/
    
    public void start() {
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
