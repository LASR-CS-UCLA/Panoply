package panoply.sphere;

import java.net.*;
import panoply.event.*;
import panoply.utils.debug.*;

public class SphereAppInterface implements Runnable {
    static final public int APP_INCOMING_PORT = 2010;
    private String iface = new String("lo"); //read from properties
    static private ServerSocket extSrvSock = null;                           
    public SphereManager sm = null;

    public SphereAppInterface(SphereManager spheremgr) {
        sm = spheremgr;
    }

    
    public void run() {
        Thread t = new Thread(new SphereAppMgr(this));
    	t.start();
    }

/************************************************************************
 ** Event Registration and Notification **
 ************************************************************************
 **/
	    public void receivedAppEvent(Event evt) {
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
        if(e instanceof BindException) {
            if(Debug.on)
                Debug.println("Local sphere already exists! No need to create a new one.");
        }
        else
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


