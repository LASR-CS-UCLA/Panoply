package panoply.sphere;

import java.io.IOException;
import java.net.*;
import java.util.Hashtable;

import analyzer.log.AnalyzerEventParameter;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.CodeID;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.event.*;
import panoply.utils.debug.*;

public class SphereAppInterface extends DefaultStatelessAnalyzerObject implements Runnable {
    static public int APP_INCOMING_PORT = 2010;
    private String iface = new String("lo"); //read from properties
    static private ServerSocket extSrvSock = null;                           
    public SphereManager sm = null;

    public SphereAppInterface(SphereManager spheremgr) {
        sm = spheremgr;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				sm,			// creatorObject
				sm			// conditionEvent
				);
		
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
    	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
    			CodeID.P_SPHERE_APP_INT_SEND_SPHERE_MAN, evt, this, sm, null, 
    			new AnalyzerEventParameter(ParameterName.EventReceiver, evt.attachment));
	   	sm.queueEvent(evt);
	}    
}

