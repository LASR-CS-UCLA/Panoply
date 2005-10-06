package panoply.sphere;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.Vector;

import panoply.event.Event;
import panoply.event.EventDispatcher;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.MemberEvent;
import panoply.event.RegistryEvent;
import panoply.utils.debug.Debug;

public class SphereAppChannel extends EventReceiver implements Runnable {
    Socket sock = null;
    Event event = null;
    SphereAppInterface localSphere = null;
    ObjectInputStream ois = null;
    ObjectOutputStream oos = null;
    BufferedOutputStream bos = null;
    BufferedInputStream  bis = null;
    Vector attachedEventDispatchers = null;
    boolean killed = false;
    long lastsentevent = 0;
    int txevents = 0;
    SphereID appsid = null;
    boolean setappsid = false;
    SphereAppChannel(Socket s, SphereAppInterface caller) {
        sock = s;
        localSphere = caller;
        attachedEventDispatchers = new Vector();
    }
    
    public void run() {
          
        try {   
            bis = new BufferedInputStream(sock.getInputStream(), 100*1024);
            ois = new ObjectInputStream(bis);
            bos = new BufferedOutputStream(sock.getOutputStream(), 100*1024);
            oos = new ObjectOutputStream(bos);
            oos.flush();
            sock.getOutputStream().flush();
            
        } catch (IOException ioe) {ioe.printStackTrace();}
        try {
            while(!killed) {
                try {
                    oos.flush();
                    event = (Event) ois.readObject();
                   
                } catch (ClassNotFoundException cnfe) {cnfe.printStackTrace();}
                  //catch (ClassCastException cce) { Debug.println("SphereAppChannel: Event class cast problem"); } //umm.... not an event?
                  catch (EOFException eof) {
                      oos.close(); 
                      ois.close(); 
                      sock.close(); 
                      if(!killed) {
                          killed = true;
                          localSphere.sm.queueEvent(new Event(new EventType(EventType.EVENT), new EventSubType(EventSubType.UPDATE)));
                      }
                      continue;
                  }
                
                if(event !=null) {
                    
                    if(Debug.on) Debug.println("SphereAppChannel: Got event from application "  + event.toString());
                    
                    if(!setappsid) {
                        appsid = event.eventproducer;
                        
                        setappsid = true;
                    }
                    event.producingobject = this;
                    if(event.paired) { 
                        final String eventuid = event.getUniqueID().toString(); 
                        //got a paired event
                        //if(Debug.on) Debug.println("SphereAppChannel: UID: " + event.getUniqueID());
                        EventDispatcher ed = new EventDispatcher() {
                            public int [] getEventInterest() { return null; };
                            public String[] getSupplementalEventInterest() { 
                                String sei[] = new String[1];
                                sei[0] = eventuid;
                                //if(Debug.on) Debug.println("(SphereAppChannel) EventProcessor: Checking UID on supplementary: " + sei[0]);
                                return sei;
                                }
                        };
                        RegistryEvent re = new RegistryEvent(ed);
                        localSphere.receivedAppEvent(re,this);
                    }
                    localSphere.receivedAppEvent(event, this);
                }
            }
         } catch (IOException ie) { }
        finally { try {
            if(!killed) {
                killed = true;
                localSphere.sm.queueEvent(new Event(new EventType(EventType.EVENT), new EventSubType(EventSubType.UPDATE)));
            }
            oos.close(); ois.close(); sock.close();
        } catch (IOException ie) { ie.printStackTrace();}
        }
    }
        
        
        
    //Events for this application are written out over our ObjectOutputStream
    public void queueEvent(Event evt) {
        
        
        if(evt.eventproducer.equals(appsid)) {
            return;
        }
        
        long eventhash = evt.hashCode();
        
        if(eventhash == lastsentevent) {
            
//            if(Debug.on) Debug.println("SphereAppChannel: Got duplicate event " + evt.hashCode() + " of type " + evt.getType() +","+evt.getSubType()+","+evt.getUserType());
            return;
        } else lastsentevent = eventhash;
        
        
        
        //if(Debug.on) Debug.println("SphereAppInterface: writing out event " + evt.hashCode() + " of type " + evt.getType() +","+evt.getSubType()+","+evt.getUserType());
      try{
          try { 
            oos.writeObject(evt);
            oos.flush();
            
            txevents++;
            if(txevents % 10 == 0) Debug.println("SphereAppChannel: tx events  " + txevents);
        } catch(SocketException se) {
            oos.close(); 
            ois.close(); 
            sock.close(); 
            if(!killed) {
                killed = true;
                localSphere.sm.queueEvent(new Event(new EventType(EventType.EVENT), new EventSubType(EventSubType.UPDATE)));
            }

        } 
    } catch (IOException ie) {
        if(!killed) {
            ie.printStackTrace();
            killed = true;
            localSphere.sm.queueEvent(new Event(new EventType(EventType.EVENT), new EventSubType(EventSubType.UPDATE)));
        }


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
 
    public boolean isActive() {
        return !killed;
    }
}
