package panoply.sphere;

import java.net.*;
import java.util.*;
import java.io.*;

import panoply.event.*;
import panoply.network.*;
import panoply.utils.debug.*;

public class SphereAppInterface implements Runnable, EventReceiver {

    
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
        
        if(evt.type == Event.EventType.EVENT && evt.subType == Event.EventSubType.REGISTER) {
            if (Debug.on) {
                Debug.println("Attaching application channel to event");
            }
            channel.attachment = evt.attachment;

            evt.attachment = channel;
        }
        sm.queueEvent(evt);
    }

//  EventReceiver interface

    public void queueEvent(Event evt) {
        
    }
    public EnumSet getEventInterest() {
        // TODO Auto-generated method stub
        return null;
    }

    /* (non-Javadoc)
     * @see panoply.event.EventReceiver#getSupplementalEventInterest()
     */
    public String[] getSupplementalEventInterest() {
        // TODO Auto-generated method stub
        return null;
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


class SphereAppChannel implements EventReceiver, Runnable {
    Socket sock = null;
    Event event = null;
    SphereAppInterface localSphere = null;
    ObjectInputStream ois = null;
	ObjectOutputStream oos = null;
	Object attachment = null;
	
    SphereAppChannel(Socket s, SphereAppInterface caller) {
        sock = s;
        localSphere = caller;
    }
    
    public void run() {
    
    try {	
    ois = new ObjectInputStream(sock.getInputStream());
	oos = new ObjectOutputStream(sock.getOutputStream());
    oos.flush();
    sock.getOutputStream().flush();

    } catch (IOException ioe) {ioe.printStackTrace();}
	try {
	    try {
	    event = (Event) ois.readObject();
		localSphere.receivedAppEvent(event, this);
	    } catch (ClassNotFoundException cnfe) {cnfe.printStackTrace();}
	}	catch (IOException ioe) {ioe.printStackTrace();}
	
	localSphere.queueEvent(event);
    }
    
    //Events for this application are written out over our ObjectOutputStream
    public void queueEvent(Event evt) {
        try { 
            oos.writeObject(evt);
            oos.flush();
            sock.getOutputStream().flush();
        } catch (IOException ie) {
            ie.printStackTrace();
        }
    }
    public EnumSet getEventInterest() {
        // TODO Auto-generated method stub
        return null;
    }

    /* (non-Javadoc)
     * @see panoply.event.EventReceiver#getSupplementalEventInterest()
     */
    public String[] getSupplementalEventInterest() {
        // TODO Auto-generated method stub
        return null;
    }
}
