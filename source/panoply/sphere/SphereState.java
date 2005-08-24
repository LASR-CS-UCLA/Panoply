package panoply.sphere;

import java.io.Serializable;
import java.util.Hashtable;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.*;
import panoply.utils.debug.Debug;

public class SphereState extends EventReceiver implements Serializable, Runnable {

    Hashtable state = new Hashtable();
    SphereManager sphereMgr;
    int[] eventinterest = new int[] { EventType.STATE }; 
    Thread t;
    PriorityBlockingQueue eventQueue;
    boolean killed = false;
    
    public SphereState(SphereManager sm) {
        super();
        sphereMgr = sm;
        eventQueue = new PriorityBlockingQueue();
        t = new Thread(this);
        t.start();
    }
    
    public void run() {
        Event evt;
        while(!killed) {    
                evt = (Event) eventQueue.poll();
                if (evt == null) {
                    try {
                        synchronized(eventQueue) {
                        eventQueue.wait();  
                        }
                        } catch (InterruptedException e) {
                        if (Debug.on) Debug.println("SphereState: waking up");
                        continue;
                        }
                }
                else if(evt.getSubType().val == EventSubType.REQUEST) {
                    
                }
            
        } //killed
    }
    
    public void queueEvent(Event evt) {
        synchronized(eventQueue) {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
            }
    }

    @Override
    public int[] getEventInterest() {
        return eventinterest;
    }

    @Override
    public String[] getSupplementalEventInterest() {
        return null;
    }

    
}
