/**
 * EventProcessor
 * The EventProcessor handles event processing and dispatch for the sphere. 
 */
package panoply.event;

import java.util.*;
import java.util.concurrent.*;
import panoply.event.*;

public class EventProcessor implements Runnable {
    PriorityBlockingQueue<Event> eventQueue;
    Event.EventType[] eventTypes = Event.EventType.values();
    int numOfEventTypes = eventTypes.length;
    Vector<EventRecipient> []baseEventReceivers = new Vector[numOfEventTypes];
    Hashtable<String,Vector<EventRecipient>> supplementalReceivers = new Hashtable<String,Vector<EventRecipient>>(10);
    
    /* EventProcessor constructor
    * 
    */    
    public EventProcessor() {
        eventQueue = new PriorityBlockingQueue<Event>(100); //thread safe queue
        for(int i = 0;i < numOfEventTypes; i++)
            baseEventReceivers[i] = new Vector<EventRecipient>(10);
    }
    
    /* queueEvent
     * Called by SphereManager as new events are generated or delivered
     */
    public void queueEvent(Event event) {
        eventQueue.add(event); //insert the incoming event into the queue
    }
    
    public void registerEventRecipient(EventRecipient er) {
        String[] supplemental = null;
        EnumSet<Event.EventType> interesttypes = null;
        Vector<EventRecipient> ver = null;
        interesttypes = er.getEventInterest();
        if(interesttypes == null) return;
        for(Event.EventType eventtype : interesttypes) {
            baseEventReceivers[eventtype.ordinal()].add(er);
         }
        /*Recipient registered for application events,
        * hash supplemental key into hashtable with recipient data
        */
        if(interesttypes.contains(Event.EventType.APPLICATION)) {
            supplemental = er.getSupplementalEventInterest();
            if(supplemental != null) {
                for(int i = 0; i<supplemental.length; i++)  { 
            
                    supplementalReceivers.put(supplemental[i],er);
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
                //System.out.println("No events yet!");
                
                continue; 
            }
            else {
                if(event.type == Event.EventType.APPLICATION) {
                    if(event.supplemental != null) {
                        supplementalReceivers.get(event.supplemental);
                    }
                }
                else {
                    Vector<EventRecipient> receivers = baseEventReceivers[event.type.ordinal()];
                    for(EventRecipient er : receivers) {
                        er.queueEvent(event);
                    }
                }
            }
        }
    }
}