/*
 * Created on Feb 24, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman.discovery;

import java.util.*;
import panoply.doorman.*;
/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class DiscoveryManager {
    Doorman dm;
    Collection<DiscoveryIface> discoveryifs;
    
    
    public DiscoveryManager(Doorman dm) {
        this.dm = dm;
    }
    
    /******************************************************************
     * start -- this method starts all configured discovery interfaces. 
     *
     *****************************************************************/
    
    void start() {
        for(DiscoveryIface iface : discoveryifs) {
            iface.start();
        }
    }

    /******************************************************************
     * stop -- this method stops all configured discovery interfaces. 
     *
     *****************************************************************/
    
    void stop() {
        for(DiscoveryIface iface : discoveryifs) {
            iface.stop();
        }
    }

    void addAndStartDiscoveryIface(DiscoveryIface discmodule) {
        discmodule.start();
        discoveryifs.add(discmodule);
    }
    
}
