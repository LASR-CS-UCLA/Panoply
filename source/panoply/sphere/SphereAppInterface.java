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


class SphereAppChannel extends EventReceiver implements Runnable {
    Socket sock = null;
    Event event = null;
    SphereAppInterface localSphere = null;
    ObjectInputStream ois = null;
	ObjectOutputStream oos = null;
	Vector attachedEventDispatchers = null;
	
    SphereAppChannel(Socket s, SphereAppInterface caller) {
        sock = s;
        localSphere = caller;
        attachedEventDispatchers = new Vector();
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
                    //if(Debug.on) Debug.println("SphereAppChannel: Got event from application");
                    if(event.paired) { 
                        final String eventuid = event.getUniqueID().toString(); 
                        //got a paired event
                        //if(Debug.on) Debug.println("SphereAppChannel: UID: " + event.getUniqueID());
                        EventDispatcher ed = new EventDispatcher() {
                            public int [] getEventInterest() { return null; };
                            public String[] getSupplementalEventInterest() { 
                                String sei[] = new String[1];
                                sei[0] = eventuid;
                                //if(Debug.on) Debug.println("EventProcessor: Checking UID on supplementary: " + sei[0]);
                                return sei;
                                }
                        };
                        RegistryEvent re = new RegistryEvent(ed);
                        localSphere.receivedAppEvent(re,this);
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
        //if(Debug.on) Debug.println("SphereAppInterface: writing out event " + evt.hashCode() + " of type " + evt.getType() +","+evt.getSubType()+","+evt.getUserType());
        try { 
            oos.writeObject(evt);
            oos.flush();
            sock.getOutputStream().flush();
        } catch (IOException ie) {
            ie.printStackTrace();
        }
    }
    public int [] getEventInterest() {
        //if(Debug.on) Debug.println("SphereAppChannel: called aggregate getEventInterest");
            int numints=0;
            Vector supplEventInterest = new Vector();
            Enumeration attached = attachedEventDispatchers.elements();
            while(attached.hasMoreElements()) {
                EventDispatcher ed = (EventDispatcher) attached.nextElement();
                supplEventInterest.add(ed.getEventInterest());
            }
            Enumeration ints = supplEventInterest.elements();
            
            while(ints.hasMoreElements()) {
                int []entry = (int[]) ints.nextElement();   
                if(entry==null) continue;
                numints+=entry.length;
            }
            
            int retval[] = new int[numints];
            numints = 0;
            ints = supplEventInterest.elements();
            while(ints.hasMoreElements()) {
                int []entry = (int[]) ints.nextElement();
                if(entry == null) continue;
                for(int i = 0;i<entry.length;i++)
                    retval[numints++] = entry[i];
            }
         return retval;   
        }
    

    /* (non-Javadoc)
     * @see panoply.event.EventReceiver#getSupplementalEventInterest()
     */
    public String[] getSupplementalEventInterest() {
        //if(Debug.on) Debug.println("SphereAppChannel: called aggregate getSupplEventInterest");
        int numstrings=0;
        Vector supplEventInterest = new Vector();
        Enumeration attached = attachedEventDispatchers.elements();
        while(attached.hasMoreElements()) {
            EventDispatcher ed = (EventDispatcher) attached.nextElement();
            supplEventInterest.add(ed.getSupplementalEventInterest());
        }
        Enumeration strings = supplEventInterest.elements();
        
        while(strings.hasMoreElements()) {
            String []entry = (String[]) strings.nextElement();
            if(entry == null) continue;
            numstrings+=entry.length;
        }
        
        String retval[] = new String[numstrings];
        numstrings = 0;
        strings = supplEventInterest.elements();
        while(strings.hasMoreElements()) {
            String []entry = (String[]) strings.nextElement();
            if(entry == null) continue;
            for(int i = 0;i<entry.length;i++)
                retval[numstrings++] = entry[i];
        }
     return retval;   
    }
     
}
