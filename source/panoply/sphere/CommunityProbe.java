package panoply.sphere;

import java.util.EnumSet;
import java.util.StringTokenizer;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.*;
import panoply.event.Event.EventType;
import panoply.maps.*;
import panoply.network.Network;
import panoply.utils.debug.*;

public class CommunityProbe implements EventReceiver, Runnable{
    Thread myThread;
    PriorityBlockingQueue<Event> eventQueue;
    boolean shutdown = false;
    boolean probing = false;
    
    
    
    boolean joining = true;
    SphereManager sm;
    String appinterest[] = new String[] {"CommunityProbeStart", "CommunityProbeStop"};
    
    
    public CommunityProbe(SphereManager sm) {
        this.sm = sm;
        eventQueue = new PriorityBlockingQueue<Event>(100);
        myThread = new Thread(this);
        Debug.println("Starting CommunityProbe");
        myThread.start();
        
    }
    
    
    public EnumSet<Event.EventType> getEventInterest() {
        return EnumSet.of(EventType.EXTERNAL, EventType.APPLICATION); 
    }
    
    public String[] getSupplementalEventInterest() {
        return appinterest;
    }
    
    public void queueEvent(Event evt) {
        if((evt.getSubType() != Event.EventSubType.DISCOVERY) && (evt.getType() != Event.EventType.APPLICATION))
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
        while (!shutdown) {
            synchronized(eventQueue) {
            evt = eventQueue.poll();
            if (evt == null) {
                try {
                    eventQueue.wait();
                } catch (InterruptedException e) {
                
                }
                continue;
            }
            else {
                if(!probing) {
                    if(evt.getType() == EventType.EXTERNAL && evt.getSubType() == Event.EventSubType.DISCOVERY) {
                        best = cmc.findBestCommunity((Network[]) evt.getAttachment());
                        if(best != null) {
                            System.out.println("Network is " + best.getCommunityNetwork().getNetworkdesc());
                            System.out.println("Network: " + best.getCommunityNetwork().gwString());    
                            if(joining) {
                                if(Debug.on) Debug.println("Joining "+best.getCommunityNetwork().getNetworkdesc()+" sphere.");
                                JoinEvent je = new JoinEvent(best.getCommunityNetwork());
                            assert(je != null);
                            sm.queueEvent(je);
                            joining = false;
                            }
                        }
                            continue;
                    }
                    else if(evt.getType() == EventType.APPLICATION && evt.getSupplemental().equals(appinterest[0])) {
                        System.out.println("Starting to probe");
                        probing = true;
                        map.setCommunityNetwork((Network) evt.getAttachment());
                        continue;
                    }
                } else { //we are probing
                        if(evt.getType() == EventType.APPLICATION && evt.getSupplemental().equals(appinterest[1])) {
                        //we got a stop message
                        probing = false;
                        map.coalesce();
                        cmc.addCommunity(map);
                        System.out.println("Added a community with " + map.getCommunitySize());
                        map = new CommunityMap(); //reset for next community
                        continue;
//                      end probe stop
                        }  else if (evt.getType() == EventType.EXTERNAL && evt.getSubType() == Event.EventSubType.DISCOVERY) {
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
