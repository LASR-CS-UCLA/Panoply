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
        
        if(evt.getType() == Event.EventType.EVENT && evt.getSubType() == Event.EventSubType.REGISTER) {
            if (Debug.on) {
                Debug.println("Attaching application channel to event");
            }
            channel.attachment = (EventReceiver) evt.attachment;

            evt.attachment = channel;
        }
        if (Debug.on) {
            Debug.println("SphereAppInterface: queuing app to SphereManager");
        }
     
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


class SphereAppChannel implements EventReceiver, Runnable {
    Socket sock = null;
    Event event = null;
    SphereAppInterface localSphere = null;
    ObjectInputStream ois = null;
	ObjectOutputStream oos = null;
	EventReceiver attachment = null;
	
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
            while(true) {
                try {
                    event = (Event) ois.readObject();
                } catch (ClassNotFoundException cnfe) {cnfe.printStackTrace();}
                  catch (EOFException eof) {oos.close(); ois.close(); sock.close(); break;}
                
                if(event !=null) {
                    if(Debug.on) Debug.println("SphereAppChannel: Got event from application");
                    if(event.paired) { //got a paired event
                        localSphere.receivedAppEvent(new RegistryEvent(
                                new EventReceiver() {
                                    public void queueEvent(Event evt) { }; //never called
                                    public EnumSet<Event.EventType> getEventInterest() { return null; };
                                    public String[] getSupplementalEventInterest() { 
                                        String sei[] = new String[1];
                                        sei[0] = event.getUniqueID().toString(); 
                                        return sei;
                                        };
                                }
                        ),this); 
                        
                    }
                    localSphere.receivedAppEvent(event, this);
                }
            }
         } catch (IOException ie) {ie.printStackTrace();}
        finally { try {
            oos.close(); ois.close(); sock.close();
        } catch (IOException ie) {ie.printStackTrace();}
        }
    }
        
        
        
    //Events for this application are written out over our ObjectOutputStream
    public void queueEvent(Event evt) {
        if(Debug.on) Debug.println("SphereAppInterface: writing out event " + event.getType() +","+event.getSubType()+","+event.getSupplemental());
        try { 
            oos.writeObject(evt);
            oos.flush();
            sock.getOutputStream().flush();
        } catch (IOException ie) {
            ie.printStackTrace();
        }
    }
    public EnumSet getEventInterest() {
        if(attachment !=null) return attachment.getEventInterest();
        else return null;
    }

    /* (non-Javadoc)
     * @see panoply.event.EventReceiver#getSupplementalEventInterest()
     */
    public String[] getSupplementalEventInterest() {
        if(attachment !=null) return attachment.getSupplementalEventInterest();
        else return null;
    }
}
