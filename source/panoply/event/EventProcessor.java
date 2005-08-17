/**
 * EventProcessor
 * The EventProcessor handles event processing and dispatch for the sphere. 
 */
package panoply.event;

import java.lang.reflect.Array;
import java.util.*;
import java.util.concurrent.*;

import org.hsqldb.lib.ArrayUtil;

import panoply.sphere.SphereHandle;
import panoply.sphere.SphereManager;
import panoply.utils.debug.*;

public class EventProcessor implements Runnable {
    SphereManager sm; //handle on the sphere manager 
    PriorityBlockingQueue<Event> eventQueue; //incoming event queue 
    int[] eventTypes = EventType.values(); //principal event types
    int numOfEventTypes = eventTypes.length; 
    Vector<EventReceiver> []baseEventReceivers = new Vector[numOfEventTypes]; //event receivers for principal types
    Hashtable<String,Vector<EventReceiver>> supplementalReceivers = new Hashtable<String,Vector<EventReceiver>>(10); //application specific receivers
    public Vector<EventReceiver> eventReceivers = new Vector(); //all event receivers
    Thread epthread;
    RegistrySweeper regsweeper;
    /* EventProcessor constructor
     * 
     */    
    public EventProcessor(SphereManager sm) {
        //initialize the EventProcessor
        this.sm = sm;
        eventQueue = new PriorityBlockingQueue<Event>(100); //thread safe queue
        for(int i = 0;i < numOfEventTypes; i++)
            baseEventReceivers[i] = new Vector<EventReceiver>(10); //initialize the receivers
        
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
                else if(evt.subType.val == EventSubType.REGISTER) { 
                    try {
                        registerEventRecipient((EventReceiver) evt.attachment); 
                    } catch(ClassCastException cce) {
                        System.err.println("Got an invalid event registration.");
                    }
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
        if(Debug.on) Debug.println("EventProcessor: removing event receiver " + er);
        //iterate through baseEventReceivers;
        for(int i = 0; i<numOfEventTypes; i++) {
                if(baseEventReceivers[i].contains(er)) {
                    baseEventReceivers[i].remove(er);
                    if(Debug.on) Debug.println("EventProcessor: removing event receiver from base receivers" + er);
                }
        }
       //search supplementalReceivers
        Collection supprecvrs = supplementalReceivers.values();
        Iterator iter = supprecvrs.iterator();
        while(iter.hasNext()) {
            Vector foo = (Vector) iter.next();
            while(foo.contains(er)) { 
                foo.remove(er);
                if(Debug.on) Debug.println("EventProcessor: Removing value from supplemental rcvrs");
            }
            
        }
        
        if(eventReceivers.contains(er)) eventReceivers.remove(er);
    }
                    
        
    
    
    public void registerEventRecipient(EventReceiver er) {
        String[] supplemental = null;
        int [] interesttypes = null;
        Vector<EventReceiver> ver = null;
        boolean added = false;
        if(Debug.on) Debug.println("EventProcessor: Registering event interest for ER " + er );
        
        interesttypes = er.getEventInterest();
        if(interesttypes == null) { 
            if(Debug.on) Debug.println("EventProcessor: null interest types"); 
        } else {
        for(int eventtype : interesttypes) {
            if(Debug.on) Debug.println("EventProcessor: Registered for type: " + EventType.getName(eventtype));
            baseEventReceivers[eventtype].add(er);
            added = true;
        }
        }
        /*Recipient registered for supplemental events,
         * hash supplemental key into hashtable with recipient data
         */
            supplemental = er.getSupplementalEventInterest();
            //make sure there are valid supplemental keys
            if(supplemental != null) {
                for(int i = 0; i<supplemental.length; i++)  { 
                	if(Debug.on) Debug.println("Registering supplemental key: " + supplemental[i]);
                    //see if we've got an existing interest vector for this key 
                    if(supplementalReceivers.containsKey(supplemental[i])) {
                        //if so, grab it and update it
                        ver = supplementalReceivers.get(supplemental[i]);
                        ver.add(er);
                        added = true;
                    }
                    else { //didn't have one, create a new interest vector
                        ver = new Vector<EventReceiver>(10);
                        ver.add(er); //add the event recipient
                        added = true;
                        supplementalReceivers.put(supplemental[i],ver);
                    }
                }
            }
        if(added) eventReceivers.add(er);
    }
    
    
    //return all application interest keys
    public String[] getAppInterest() {
        Set<String> keys = supplementalReceivers.keySet();
        String keystring[] = new String[keys.size()];
        int i = 0;
        for(String k : keys) {
            keystring[i++] = k;
        }
        return keystring;
    }
    
    //return all application event keys
    //that are not uniquely registered with the specified sphere handle
    public String[] selectInverseSphereInterest(SphereHandle sh) {
        Set<String> keys = supplementalReceivers.keySet();
        String keystring[] = new String[keys.size()];
        int i = 0;
        for(String k : keys) {
            boolean hasdifferentkey = false;
            Vector<EventReceiver> receivers = supplementalReceivers.get(k);
            Enumeration elements = receivers.elements();
            
            while(elements.hasMoreElements()) {
                EventReceiver er = (EventReceiver) elements.nextElement();
                if(!sh.equals(er)) hasdifferentkey = true;
                else {
                    if(Debug.on) Debug.print(Debug.DETAIL,"EventProcessor: selectInverseSphereInterest found entry for selected SphereHandle, ignoring");
                }
                    }
                if(hasdifferentkey) keystring[i++] = k;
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
        Vector<EventReceiver> receivers;
        while(true) {             
            synchronized(eventQueue) {
                event = eventQueue.poll();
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
                    //if(Debug.on) Debug.println("EventProcessor: Processing queued event " + event.getType() +"," +event.getSubType());
                        if(event.supplemental != null) {
                            //if(Debug.on) Debug.println("EventProcessor: supp event is of type " + event.supplemental);
                            receivers = supplementalReceivers.get(event.supplemental);
                            if(receivers !=null) {
                                //if(Debug.on) Debug.println("EventProcessor: dispatching supp event");
                                for(EventReceiver er : receivers) {
                                   // if(Debug.on) Debug.println("EventProcessor: Dispatching event " + event.hashCode() + " of type " + event.getType() +"," +event.getSubType() +" to " + er + ", active: " + er.isActive());
                                    er.queueEvent(event);
                                    continue;
                                }
                            } else {
                                if(Debug.on) Debug.println("EventProcessor: no receivers for supp event");
                            }
                        }
                        //if(Debug.on) Debug.println("EventProcessor: checking for receivers");
                        if(event.type.val !=EventType.APPLICATION) {
                            receivers = baseEventReceivers[event.type.val];
                            if(receivers != null) {
                                for(EventReceiver er : receivers) {
                                    //if(Debug.on) Debug.println("EventProcessor: dispatching control event");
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