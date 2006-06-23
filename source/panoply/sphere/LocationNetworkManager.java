package panoply.sphere;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.*;
import panoply.event.EventType;
import panoply.network.Network;
import panoply.security.CSDAuthenticator;
import panoply.security.UCLAWLANAuthenticator;
import panoply.utils.debug.*;

public class LocationNetworkManager extends EventReceiver implements Runnable {
    Thread myThread;
    PriorityBlockingQueue eventQueue;
    boolean shutdown = false;
    boolean joining = false;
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
    
    public String[] getUserInterest() {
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
        if(Debug.on) Debug.println("LocationNetworkManager",Debug.INFO,"Starting");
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
                
                    if(evt.getTypeVal() == EventType.LOCATION && 
                    		((evt.getSubTypeVal()==EventSubType.UPDATE) || (evt.getSubTypeVal()==EventSubType.REFRESH))) {
                        String locinfo[] = (String []) evt.attachment;
                        boolean defaultdb = (sm!=null) && (sm.semanticlocationmapper!=null)
                    	&& sm.semanticlocationmapper.isDefaultDB(locinfo[2]);
                        if(Debug.on) Debug.println("LocationNetworkManager",Debug.INFO,"Got Location Update: " 
                        		+ locinfo[0]+","+locinfo[1]+",defaultdb="+defaultdb);
                        if(joining && defaultdb) {
							if(Debug.on) Debug.println("LocationNetworkManager",Debug.DETAIL, "Constructing join event");
                            Network net;
                            net = setMapping(locinfo);
							if(net==null && locinfo.length>1 && locinfo[1] !=null) {
                                net = new Network(Network.IEEE80211,locinfo[1]);
							}
                            if(net!=null) { 
                            	JoinEvent je = new JoinEvent(net);
								if(locinfo[1].equals("UCLAWLAN")) je.setAuthenticator(new UCLAWLANAuthenticator(sm));
								sm.queueEvent(je);
								//	if(locinfo[1].equals("CSD")) new CSDAuthenticator();
								joining = false;
                            }
                        }
                    } else if(evt.getTypeVal() == EventType.EXTERNAL && evt.getSubTypeVal() == EventSubType.UPDATE) {
                            //respond to Connectivity Updates
                            
                            if(!(evt instanceof ConnectivityUpdate)) continue;
                            
                            //we got a SUCCESS, so stop join attempts
                            if(((EventSubType) evt.attachment).val == EventSubType.SUCCESS) { joining = false;
                            if(Debug.on) Debug.println("LocationNetworkManager",Debug.INFO,"Got a SUCCESS connectivity update");
                            }
                            //we're looking, so find a network
                            else if(((EventSubType)evt.attachment).val == EventSubType.REQUEST) { joining = true;
                                if(Debug.on) Debug.println("LocationNetworkManager",Debug.INFO,"Got a REQUEST connectivity update");
                            }
                        }
            
                    
            }//event wasn't null
            } //synchronization
        } //not killed
    } //end of run

    Network setMapping(String []locinfo) {
		if(locinfo.length<1  || locinfo[1]==null) return null;
        Network net = new Network(Network.SPHERE, locinfo[1]);
        try {
            if(locinfo[0].equals("LASR")) {
                net.setGateway(InetAddress.getByName("131.179.192.27"));
                net.setPort(1066);
                return net;
            } else if(locinfo[0].equals("BoelterGarden")) {
                net.setGateway(InetAddress.getByName("131.179.192.27"));
                net.setPort(1068);
                return net;
            } else if(locinfo[0].equals("Office")) {
                net.setGateway(InetAddress.getByName("131.179.192.27"));
                net.setPort(1070);
                return net;
			} else if(locinfo[0].equals("BombShelter")) {
                net.setGateway(InetAddress.getByName("131.179.192.27"));
                net.setPort(1072);
                return net;
            }

        else return null;
        } catch (UnknownHostException uhe) {
            uhe.printStackTrace();
            return null;
        }
    }
    
}
