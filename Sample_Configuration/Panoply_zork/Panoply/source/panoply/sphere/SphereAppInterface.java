package panoply.sphere;

import java.io.IOException;
import java.net.*;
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
        Thread t = new Thread(new SphereAppMgr(this),"SphereAppMgr");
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
		super("SphereAppMgr");
		localSphere = local; //get a handle back to the local sphere
    }
    
    public void run() {
        System.out.println("SphereAppMgr starting");
		Thread t;
	//Open a server socket and wait for incoming connections

		boolean notbound = true;
		while(notbound) {
		    try {
				extSrvSock = new ServerSocket(SphereAppInterface.APP_INCOMING_PORT, 10, InetAddress.getByName("127.0.0.1"));		
				notbound = false;
				try {
				    while(true) {
						Socket connection = extSrvSock.accept();
						t = new Thread(new SphereAppChannel(connection,localSphere),"SphereAppChannel");
						t.start();
				    }
				} catch(Exception e) {
					e.printStackTrace();
				}
			} catch (BindException be) {
		        SphereAppInterface.APP_INCOMING_PORT+=1;
		    } 
			catch (IOException ie) {
				if(Debug.on) Debug.println("SphereAppInterface",Debug.WARNING,"IOException binding to application port");
		    }
		}
		
	System.out.println("SphereAppMgr exiting");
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


