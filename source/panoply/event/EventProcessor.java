/**
 * EventProcessor
 * The EventProcessor handles event processing and dispatch for the sphere. 
 */
package panoply.event;

import java.util.*;
import java.util.concurrent.*;
import panoply.event.*;
import panoply.utils.debug.*;

public class EventProcessor implements Runnable {
    PriorityBlockingQueue<Event> eventQueue;
    Event.EventType[] eventTypes = Event.EventType.values();
    int numOfEventTypes = eventTypes.length;
    Vector<EventReceiver> []baseEventReceivers = new Vector[numOfEventTypes];
    Hashtable<String,Vector<EventReceiver>> supplementalReceivers = new Hashtable<String,Vector<EventReceiver>>(10);
    
    /* EventProcessor constructor
     * 
     */    
    public EventProcessor() {
        eventQueue = new PriorityBlockingQueue<Event>(100); //thread safe queue
        for(int i = 0;i < numOfEventTypes; i++)
            baseEventReceivers[i] = new Vector<EventReceiver>(10);
        
        this.registerEventRecipient(new EventDispatcher() { 
            //this basic EventDispatcher registers for events of type EVENT
            //and if they are REGISTER subevents, we register the attachment
            //which should be an EventReceiver
            
            EnumSet interestset = EnumSet.of(Event.EventType.EVENT);
            public void queueEvent(Event evt) {
                if(evt.subType != Event.EventSubType.REGISTER) return;
                else { 
                    try {
                        registerEventRecipient((EventReceiver) evt.attachment); 
                    } catch(ClassCastException cce) {
                        System.err.println("Got an invalid event registration.");
                    }
                }
            }
            
            public EnumSet getEventInterest() {
                return interestset;
            }
            
            public String[] getSupplementalEventInterest() {
                return null;
            }
        }
        );
    }
    
    /* queueEvent
     * Called by SphereManager as new events are generated or delivered
     */
    public void queueEvent(Event event) {
        eventQueue.add(event); //insert the incoming event into the queue
    }
    
    public void removeEventRecipient(EventReceiver er) {
        
    }
    
    public void registerEventRecipient(EventReceiver er) {
        String[] supplemental = null;
        EnumSet<Event.EventType> interesttypes = null;
        Vector<EventReceiver> ver = null;
        interesttypes = er.getEventInterest();
        if(interesttypes == null) return;
        if(Debug.on) Debug.println("EventProcessor: got event registry");
        for(Event.EventType eventtype : interesttypes) {
            baseEventReceivers[eventtype.ordinal()].add(er);
        }
        /*Recipient registered for application events,
         * hash supplemental key into hashtable with recipient data
         */
        if(interesttypes.contains(Event.EventType.APPLICATION)) {
            supplemental = er.getSupplementalEventInterest();
            //make sure there are valid supplemental keys
            if(supplemental != null) {
                for(int i = 0; i<supplemental.length; i++)  { 
                    //see if we've got an existing interest vector for this key 
                    if(supplementalReceivers.containsKey(supplemental[i])) {
                        //if so, grab it and update it
                        ver = supplementalReceivers.get(supplemental[i]);
                        ver.add(er);
                    }
                    else { //didn't have one, create a new interest vector
                        ver = new Vector<EventReceiver>(10);
                        ver.add(er); //add the event recipient
                        supplementalReceivers.put(supplemental[i],ver);
                    }
                }
            }
        }
    }
    
    //main event handling loop
    //watches event queue, and when we have a waiting event, pulls it out of the queue
    //and dispatches it to the appropriate component or relation
    public void run() {
        Event event;
        while(true) { 
            event = eventQueue.poll();
            if(event == null) {
                Thread.yield();
                continue; 
            }
            else {
                if(event.type == Event.EventType.APPLICATION) {
                    System.out.println("Got application event.");
                    if(event.supplemental != null) {
                        supplementalReceivers.get(event.supplemental);
                    }
                }
                else {
                    Vector<EventReceiver> receivers = baseEventReceivers[event.type.ordinal()];
                    for(EventReceiver er : receivers) {
                        er.queueEvent(event);
                    }
                }
            }
        }
    }
}