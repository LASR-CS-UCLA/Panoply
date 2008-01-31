package panoply.sphere;

import java.io.IOException;
import java.net.*;
import java.util.Hashtable;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.event.*;
import panoply.utils.debug.*;

public class SphereAppInterface implements Runnable {
    static public int APP_INCOMING_PORT = 2010;
    private String iface = new String("lo"); //read from properties
    static private ServerSocket extSrvSock = null;                           
    public SphereManager sm = null;

    public SphereAppInterface(SphereManager spheremgr) {
        sm = spheremgr;
		
    }

    
    public void run() {
		SphereAppManager sam = new SphereAppManager(this);
        
		Thread t = new Thread(sam,"SphereAppManager");
		
		t.start();
		//set up the Sphere Manager connection
		sm.sam = sam;
    }

/************************************************************************
 ** Event Registration and Notification **
 ************************************************************************
 **/
    public void receivedAppEvent(Event evt) {
    	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(evt, this, sm);
	   	sm.queueEvent(evt);
	}    
}

