package panoply.sphere;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.EnumSet;
import java.util.Queue;
import java.util.StringTokenizer;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.*;
import panoply.event.EventType;
import panoply.maps.*;
import panoply.network.Network;
import panoply.utils.debug.*;

public class LocationNetworkManager extends EventReceiver implements Runnable {
    Thread myThread;
    PriorityBlockingQueue<Event> eventQueue;
    boolean shutdown = false;
    boolean joining = true;
    SphereManager sm;
    
    public LocationNetworkManager(SphereManager sm) {
        this.sm = sm;
        eventQueue = new PriorityBlockingQueue(100);
        myThread = new Thread(this);
        myThread.start();
    }
    
    public int[] getEventInterest() {
        return new int[] {EventType.LOCATION, EventType.EXTERNAL}; 
    }
    
    public String[] getSupplementalEventInterest() {
        return null;
    }
    
    public void queueEvent(Event evt) {
            synchronized(eventQueue) {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
            }
    }

    public void run() {
        Event evt;
        sm.queueEvent(new RegistryEvent(this));
        if(Debug.on) Debug.println("LocationNetworkManager starting");
        while (!shutdown) {
            synchronized(eventQueue) {
            evt = (Event) eventQueue.poll();
            if (evt == null) {
                try {
                    eventQueue.wait();
                } catch (InterruptedException e) {
                
                }
                continue;
            }
            else {
                
                    if(evt.getTypeVal() == EventType.LOCATION) {
                        String locinfo[] = (String []) evt.attachment;
                        if(Debug.on) Debug.println("LocationNetworkManager: Got Location Update: " + locinfo[0]);
                        if(joining) {
                                Network net;
                                net = setMapping(locinfo);
                                if(net==null)
                                    net = new Network(Network.IEEE80211,locinfo[1]);
                                
                                JoinEvent je = new JoinEvent(net);
                                sm.queueEvent(je);
                                if(Debug.on) Debug.println("LocationNetworkManager: submitting join request for " + locinfo[0]);
                                joining = false;
                            }
                         } else if(evt.getTypeVal() == EventType.EXTERNAL && evt.getSubTypeVal() == EventSubType.UPDATE) {
                            //respond to Connectivity Updates
                            
                            if(!(evt instanceof ConnectivityUpdate)) continue;
                            
                            //we got a SUCCESS, so stop join attempts
                            if(((EventSubType) evt.attachment).val == EventSubType.SUCCESS) { joining = false;
                            if(Debug.on) Debug.println("LocationNetworkManager: got a SUCCESS connectivity update");
                            }
                            //we're looking, so find a network
                            else if(((EventSubType)evt.attachment).val == EventSubType.REQUEST) { joining = true;
                                if(Debug.on) Debug.println("LocationNetworkManager: got a REQUEST connectivity update");
                            }
                        }
            
                    
            }//event wasn't null
            } //synchronization
        } //not killed
    } //end of run

    Network setMapping(String []locinfo) {
        Network net = new Network(Network.SPHERE, locinfo[1]);
        try {
            if(locinfo[0].equals("LASR")) {
                net.setGateway(InetAddress.getByName("hwaet.cs.ucla.edu"));
                net.setPort(1066);
                return net;
            } else if(locinfo[0].equals("BoelterGarden")) {
                net.setGateway(InetAddress.getByName("hwaet.cs.ucla.edu"));
                net.setPort(1068);
                return net;
            }
        else return null;
        } catch (UnknownHostException uhe) {
            uhe.printStackTrace();
            return null;
        }
    }
    
}
