package panoply.sphere;

import java.net.*;
import java.util.*;
import java.io.*;

import panoply.event.*;
import panoply.network.*;
import panoply.utils.debug.*;

public class SphereAppInterface implements Runnable {

    
    
    
    static final public int APP_INCOMING_PORT = 2010;
    private String iface = new String("lo"); //read from properties
    static private ServerSocket extSrvSock = null;                           
    public SphereManager sm = null;

    public SphereAppInterface(SphereManager spheremgr) {
        sm = spheremgr;
        //register for API events?
    }

    
    public void run() {
        Thread t = new Thread(new SphereAppMgr(this));
    	t.start();
    }

/************************************************************************
 ** Event Registration and Notification **
 ************************************************************************
 **/
	
    

    public void receivedAppEvent(Event evt, SphereAppChannel channel) {
        //find out if this is a registration event, if so, attach the channel
        //so the EventProcessor can talk back to the app
        
        if(evt.getTypeVal() == EventType.EVENT && evt.getSubTypeVal() == EventSubType.REGISTER) {
            /*
            if (Debug.on) {
                Debug.println("Attaching application channel to event");
            }
            */
            channel.attachedEventDispatchers.add(evt.attachment);

            evt.attachment = channel;
        }
        //if(Debug.on) Debug.println("EventProcessor: Processing queued event " + evt.getType() +"," +evt.getSubType() + " with UID: " + evt.getUniqueID());
        /*
         if (Debug.on) {
            Debug.println("SphereAppInterface: queuing app event to SphereManager ");
        }
        */
        sm.queueEvent(evt);
    }

    
}

class SphereAppMgr extends Thread {
    
    private ServerSocket extSrvSock = null;
    private SphereAppInterface localSphere = null;
    
    
    public SphereAppMgr(SphereAppInterface local) { 
	localSphere = local; //get a handle back to the local sphere
    }
    
    public void run() {
        Thread t;
	//Open a server socket and wait for incoming connections
	
	try {
	    extSrvSock = new ServerSocket(SphereAppInterface.APP_INCOMING_PORT, 10, InetAddress.getByName("127.0.0.1"));
	    while(true) {
		Socket connection = extSrvSock.accept();
		t = new Thread(new SphereAppChannel(connection,localSphere));
		t.start();
	    }
	}
	
	catch(Exception e) {
	    e.printStackTrace();
	}
	
	
    }

    protected void finalize() {
	if (extSrvSock != null) {
	    try {
	
		extSrvSock.close();
	    } catch (Exception e) {
		e.printStackTrace();
	    }
            extSrvSock = null;
	}
	
    }
    
    
}


