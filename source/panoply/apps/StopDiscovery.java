/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;

import panoply.event.*;
import panoply.sphere.SphereApp;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class StopDiscovery extends SphereApp {

    public StopDiscovery(String args[]) {
        super(args);
        initialize(this);
    }
    
    public static void main(String args[]) {
        StopDiscovery ta = new StopDiscovery(args);
        DiscoveryControl dce = new DiscoveryControl(new EventSubType(EventSubType.STOP));
        //ta.initialize(args,null);
        
        localsphere.deliverEvent(dce);
        
        localsphere.flushEvents();
        ta.close();
    }
    
    public int [] getEventInterest() { return null; }
    public String[] getUserInterest() { return null; }
    
    public void queueEvent(Event evt) { };    
}
