/*
 * Created on Mar 1, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;

import java.util.*;
import java.util.concurrent.*;
import panoply.event.*;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class EventProcessor implements Runnable {
    PriorityBlockingQueue<Event> eventQueue;
    Hashtable eventRegistry;
    
    public EventProcessor() {
        eventQueue = new PriorityBlockingQueue<Event>(100);
        eventRegistry = new Hashtable ();
    }
    
    public void queueEvent(Event event) {
        eventQueue.add(event);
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
            }
        
        }
    }
}
