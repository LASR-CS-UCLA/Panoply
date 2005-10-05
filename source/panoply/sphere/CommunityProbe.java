package panoply.sphere;

import java.util.EnumSet;
import java.util.StringTokenizer;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.*;
import panoply.event.EventType;
import panoply.maps.*;
import panoply.network.Network;
import panoply.utils.debug.*;

public class CommunityProbe extends EventReceiver implements Runnable {
    Thread myThread;
    PriorityBlockingQueue<Event> eventQueue;
    boolean shutdown = false;
    boolean probing = false;
    boolean joining = true;
    SphereManager sm;
    String appinterest[] = new String[] {"CommunityProbeStart", "CommunityProbeStop"};
    
    public CommunityProbe(SphereManager sm) {
        this.sm = sm;
        eventQueue = new PriorityBlockingQueue(100);
        myThread = new Thread(this);
	if(Debug.on)
	    Debug.println("Starting CommunityProbe");
        myThread.start();
        
    }
    
    public int[] getEventInterest() {
        return new int[] {EventType.EXTERNAL, EventType.APPLICATION}; 
    }
    
    public String[] getSupplementalEventInterest() {
        return appinterest;
    }
    
    public void queueEvent(Event evt) {
        if((evt.getSubTypeVal() != EventSubType.DISCOVERY) && (evt.getSubTypeVal() != EventSubType.UPDATE) && (evt.getTypeVal() != EventType.APPLICATION))
            return;
        else { 
            synchronized(eventQueue) {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
            }
        }
        
    }

    public void run() {
        Event evt;
        Network []nets;
        long time;
        int min = -1;
        int index = -1;
        CommunityMapContainer cmc = CommunityMapContainer.load();
        
        CommunityMap map = new CommunityMap();
        CommunityMap best = null;
        Network bestnet = null;
        sm.queueEvent(new RegistryEvent(this));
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
                if(!probing) {
                    if(evt.getTypeVal() == EventType.EXTERNAL && evt.getSubTypeVal() == EventSubType.DISCOVERY) {
                        if(Debug.on) Debug.println("CommunityProbe: got discovery event");
                        best = cmc.findBestCommunity((Network[]) evt.getAttachment());
                        
                        if(best != null) {
                            if(bestnet == null) bestnet = best.getCommunityNetwork(); 
                            else if(bestnet != best.getCommunityNetwork()) {
                                if(Debug.on) Debug.println("CommunityProbe: found network " + best.getCommunityNetwork().getNetworkDesc());
                                if(Debug.on) Debug.println("CommunityProbe: network gateway is " + best.getCommunityNetwork().gwString());
                                bestnet = best.getCommunityNetwork();
                            }
                            
                            if(joining) {
                                if(Debug.on) Debug.println("CommunityProbe: joining "+best.getCommunityNetwork().getNetworkDesc()+" sphere.");
                                JoinEvent je = new JoinEvent(best.getCommunityNetwork());
                                sm.queueEvent(je);
                                joining = false;
                            }
                        }
                            continue;
                    } else if(evt.getTypeVal() == EventType.EXTERNAL && evt.getSubTypeVal() == EventSubType.UPDATE) {
                        //respond to Connectivity Updates
                        
                        if(!(evt instanceof ConnectivityUpdate)) continue;
                        if(Debug.on) Debug.println("CommunityProbe: got a connectivity update");
                        //we got a SUCCESS, so stop join attempts
                        if(((EventSubType) evt.attachment).val == EventSubType.SUCCESS) joining = false;
                        //we're looking, so find a network
                        else if(((EventSubType)evt.attachment).val == EventSubType.REQUEST) joining = true;
                    }
                    else if(evt.getTypeVal() == EventType.APPLICATION && evt.getUserType().equals(appinterest[0])) {
                        System.out.println("Starting to probe");
                        probing = true;
                        map.setCommunityNetwork((Network) evt.getAttachment());
                        continue;
                    }
                } else { //we are probing
                        if(evt.getTypeVal() == EventType.APPLICATION && evt.getUserType().equals(appinterest[1])) {
                        //we got a stop message
                        probing = false;
                        map.coalesce();
                        cmc.addCommunity(map);
                        System.out.println("Added a community with " + map.getCommunitySize());
                        map = new CommunityMap(); //reset for next community
                        continue;
                        //end probe stop
                        }  else if (evt.getTypeVal() == EventType.EXTERNAL && evt.getSubTypeVal() == EventSubType.DISCOVERY) {
                            System.out.println("Adding reference points to map");
                            //got discovery events
                            map.setReferencePoints((Network [])evt.getAttachment());
                            continue;
                        }
                } // end probing
              }//event wasn't null
            } //synchronization
        } //not killed
    } //end of run
}
