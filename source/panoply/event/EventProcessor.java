/**
 * EventProcessor
 * The EventProcessor handles event processing and dispatch for the sphere. 
 */
package panoply.event;

import java.lang.reflect.Array;
import java.util.*;
import java.util.concurrent.*;



import panoply.sphere.SphereAppChannel;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereManager;
import panoply.utils.debug.*;

public class EventProcessor implements Runnable {
    SphereManager sm; //handle on the sphere manager 
    PriorityBlockingQueue eventQueue; //incoming event queue 
    int[] eventTypes = EventType.values(); //principal event types
    int numOfEventTypes = eventTypes.length; 
    Vector []baseEventReceivers = new Vector[numOfEventTypes]; //event receivers for principal types
    Hashtable supplementalReceivers = new Hashtable(10); //application specific receivers
    public Vector eventReceivers = new Vector(); //all event receivers
    Thread epthread;
    RegistrySweeper regsweeper;
    /* EventProcessor constructor
     * 
     */    
    public EventProcessor(SphereManager sm) {
        //initialize the EventProcessor
        this.sm = sm;
        eventQueue = new PriorityBlockingQueue(100); //thread safe queue
        for(int i = 0;i < numOfEventTypes; i++)
            baseEventReceivers[i] = new Vector(10); //initialize the receivers
        
        //start the sweeper
        regsweeper = new RegistrySweeper(this);

        //register for event registrations
        this.registerEventRecipient(new EventReceiver() {
            //this basic EventDispatcher registers for events of type EVENT
            //and if they are REGISTER subevents, we register the attachment
            //which should be an EventReceiver
            
            int [] interestset = new int[] {EventType.EVENT};
            public void queueEvent(Event evt) {
                if(evt.subType.val == EventSubType.UPDATE) {
                    regsweeper.wake();
                }
            }
            
            public int[] getEventInterest() {
                return interestset;
            }
            
            public String[] getSupplementalEventInterest() {
                return null;
            }
        }
        );
        epthread = new Thread(this);
        epthread.start();
    }
    
    /* queueEvent
     * Called by SphereManager as new events are generated or delivered
     */
    public void queueEvent(Event event) {
        synchronized(eventQueue) {
            eventQueue.offer(event); //insert the incoming event into the queue
            eventQueue.notifyAll();
        }
    }
    
    public void removeRecipient(EventReceiver er) { //pointer based removal (use exact object)
        //if(Debug.on) Debug.println("EventProcessor: removing event receiver " + er);
        //iterate through baseEventReceivers;
        synchronized(baseEventReceivers) {
            for(int i = 0; i<numOfEventTypes; i++) {
                    if(baseEventReceivers[i].contains(er)) {
                        baseEventReceivers[i].remove(er);
                        //if(Debug.on) Debug.println("EventProcessor: removing event receiver from base receivers" + er);
                    }
            }
        }
       //search supplementalReceivers
        synchronized(supplementalReceivers) {
            Collection supprecvrs = supplementalReceivers.values();
            Iterator iter = supprecvrs.iterator();
            while(iter.hasNext()) {
                Vector foo = (Vector) iter.next();
                while(foo.contains(er)) { 
                    foo.remove(er);
                    //if(Debug.on) Debug.println("EventProcessor: Removing value from userType rcvrs");
                }
                
            }
        }
        synchronized(eventReceivers) {
            if(eventReceivers.contains(er)) eventReceivers.remove(er);
        }
    }
                    
        
    
    
    public void registerEventRecipient(EventReceiver er) {
        String[] supplemental = null;
        int [] interesttypes = null;
        Vector ver = null;
        boolean added = false;
        synchronized(eventQueue) {
        if(er instanceof SphereAppChannel) removeRecipient(er); //prevent duplication
            }
        //if(Debug.on) Debug.println("EventProcessor: Registering event interest for ER " + er );
        
        interesttypes = er.getEventInterest();
        if(interesttypes == null) { 
           // if(Debug.on) Debug.println("EventProcessor: null interest types"); 
        } else {
        
            int eventtype;
            for(int k = 0; k<interesttypes.length;k++) {
                eventtype = interesttypes[k];
          //      if(Debug.on) Debug.println("EventProcessor: Registering for type: " + EventType.getName(eventtype));
                synchronized(baseEventReceivers) {
                    baseEventReceivers[eventtype].add(er);
                    }
                added = true;
                }
            }
        /*Recipient registered for userType events,
         * hash userType key into hashtable with recipient data
         */
     synchronized(supplementalReceivers) {
            supplemental = er.getSupplementalEventInterest();
                //make sure there are valid userType keys
                if(supplemental != null) {
                    for(int i = 0; i<supplemental.length; i++)  { 
                    	//if(Debug.on) Debug.println("EventProducer: REGISTERING userType key: " + supplemental[i]);
                        //see if we've got an existing interest vector for this key 
                        if(supplementalReceivers.containsKey(supplemental[i])) {
                            //if so, grab it and update it
                            ver = (Vector) supplementalReceivers.get(supplemental[i]);
                            if(!ver.contains(er)) {
                                ver.add(er);
                                added = true;
                            }
                        }
                        else { //didn't have one, create a new interest vector
                            ver = new Vector(10);
                            ver.add(er); //add the event recipient
                            added = true;
                            supplementalReceivers.put(supplemental[i],ver);
                        }
                    }
                }
         }
         synchronized(eventReceivers) {
             if(added) eventReceivers.add(er);
         }
    }
    
    
    //return all application interest keys
    public String[] getAppInterest() {
        synchronized(supplementalReceivers) {
            Set keys = supplementalReceivers.keySet();
            String keystring[] = new String[keys.size()];
            int i = 0;
            Iterator keyiterator = keys.iterator();
            while(keyiterator.hasNext())
                keystring[i++] = (String) keyiterator.next();
            return keystring;
        }
    }
    
/** Generates the set of local event interest keys, not including those that are uniquely desired
 * by the specified SphereHandle.
 * @param sh
 * @return
 */
    public String[] extractSphereInterest(SphereHandle sh) {
        String keystring[];
        int i = 0;
        
        //pull out all the application keys
        synchronized (supplementalReceivers) {
            Set keys = supplementalReceivers.keySet();
            keystring = new String[keys.size()+EventType.VALUES]; //max size to hold all app 
                                                                  //keys and all base event types
            
            Iterator keyiterator = keys.iterator();
            while(keyiterator.hasNext()) {
                String k = (String) keyiterator.next();
                boolean hasdifferentkey = false;
                Vector receivers = (Vector) supplementalReceivers.get(k);
                Enumeration elements = receivers.elements();
                
                while(elements.hasMoreElements()) {
                    EventReceiver er = (EventReceiver) elements.nextElement();
                    if(!sh.equals(er)) hasdifferentkey = true;
                   // else {
                        //if(Debug.on) Debug.print(Debug.DETAIL,"EventProcessor: selectInverseSphereInterest found entry for selected SphereHandle, ignoring");
                    //}
                        }
                    if(hasdifferentkey) keystring[i++] = k;
            }
        }
        //pull out main interest keys that we propagate
        synchronized(baseEventReceivers) {
            int selectedBERs[] = new int[EventType.VALUES];
            for(int k = 0;k<EventType.VALUES;k++) {
                selectedBERs[k] = 0; //zero out array just to be safe
            }
            int berlen = baseEventReceivers.length;
            for(int j = 0; j<berlen; j++) {
                Vector ber = baseEventReceivers[j];
                Enumeration berelems = ber.elements();
                while(berelems.hasMoreElements()) {
                    if(selectedBERs[j]!=0) break;
                    EventReceiver er = (EventReceiver) berelems.nextElement();
                    if(!sh.equals(er)) {
                        //if(Debug.on) Debug.println("EventProcessor: selecting " + EventType.getName(j));
                        selectedBERs[j]=1;
                        break;
                    }
                }
            }
        for(int l = 0;l<selectedBERs.length;l++)
            if(selectedBERs[l]!=0) keystring[i++] = "event:" + EventType.getName(l);
        }
        String retarray[] = new String[i];
        System.arraycopy(keystring,0, retarray, 0, i);
        return retarray;
    }
    
    //main event handling loop
    //watches event queue, and when we have a waiting event, pulls it out of the queue
    //and dispatches it to the appropriate component or relation
    public void run() {
        Event event;
        Vector receivers;
        while(true) {             
            synchronized(eventQueue) {
                event = (Event) eventQueue.poll();
                if(event == null) {
                    try {
                        eventQueue.wait();
                    } catch (InterruptedException e) {
                     continue;
                    } 
                    continue; 
                }
                else { 
                    //break loops by setting a sphereID history for the event
                    if(event.checkVisit(sm.sid)) {
                        event.dumpPath();
                        //System.out.println("Tossing event.");
                    	continue;
                    }
                    else //haven't seen this event, mark it visited
                        event.visitedSphere(sm.sid);
                  //if(Debug.on) Debug.println("EventProcessor: Processing queued event " + event.hashCode());
                  //if(Debug.on) Debug.println("EventProcessor: Processing queued event " + event.getType() +"," +event.getSubType());
                        if(event.userType != null) {
                            
                            synchronized(supplementalReceivers) {
                                receivers = (Vector) supplementalReceivers.get(event.userType);
                                if(receivers !=null) {
                                    //if(Debug.on) Debug.println("EventProcessor: dispatching supp event");
                                    Iterator rcvriterator = receivers.iterator();
                                    while(rcvriterator.hasNext()) {
                                        EventReceiver er = (EventReceiver) rcvriterator.next();
                                        //if(Debug.on) Debug.println("EventProcessor: Dispatching event " + event.hashCode() + " of type " + event.getType() +"," +event.getSubType() +" to " + er + ", active: " + er.isActive());
                                        if(er == event.producingobject ) {
                                            //if(Debug.on) Debug.println("EventProcessor: Producer is consumer, skipping.");    
                                            continue;
                                        }
                                    
                                        er.queueEvent(event);
                                        continue;
                                    }  
                                } else {
                                    if(Debug.on) Debug.println("EventProcessor: no receivers for supp event");
                                }
                            }
                        }
                        //if(Debug.on) Debug.println("EventProcessor: checking for receivers");
                        if(event.type.val == EventType.EVENT && event.subType.val == EventSubType.REGISTER) {
                            try {
                                registerEventRecipient((EventReceiver) event.attachment); 
                            } catch(ClassCastException cce) {
                                System.err.println("Got an invalid event registration w/attach " + event.attachment);
                                cce.printStackTrace();
                                
                            }
                            continue;
                        }
                        if(event.type.val !=EventType.APPLICATION ) {
                            synchronized(baseEventReceivers) {
                            
                                receivers = baseEventReceivers[event.type.val];
                                
                                if(receivers != null) {
                                    Iterator rcvriterator = receivers.iterator();
                                    while(rcvriterator.hasNext()) {
                                        //if(Debug.on) Debug.println("EventProcessor: touching iterator for " + event.getType() +","+event.getSubType() + " with event " + event.getUniqueID());

                                        EventReceiver er = (EventReceiver) rcvriterator.next();
                                        //if(Debug.on) Debug.println("EventProcessor: dispatching event of type " + EventType.getName(event.type.val) + " to " + er);
                                        //if(event.producingobject != null) {
                                         //   if(Debug.on) Debug.println("EventProcessor: Producer is " + event.producingobject.hashCode());
                                        //}
                                        if(er == event.producingobject) {
                                            //if(Debug.on) Debug.println("EventProcessor: Producer is consumer, skipping.");    
                                            continue;
                                        }
                                        er.queueEvent(event);
                                        continue;
                                    }
                                }
                            }
                        }
                }
            }
        }
    }
}