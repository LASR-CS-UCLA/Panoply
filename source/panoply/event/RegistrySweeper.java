package panoply.event;

//The RegistrySweeper maintains the EventReceivers registered with the EventProcessor, looking for disconnected 
//or dead receivers it can remove from the active receivers.
import java.util.Collection;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Vector;

import panoply.utils.debug.Debug;

public class RegistrySweeper implements Runnable {
    Vector<EventReceiver> eventReceivers;
    Thread t;
    EventProcessor ep;
    Object mylock = new Object();
    
    public RegistrySweeper(EventProcessor ep) {
        this.ep = ep;
        t = new Thread(this);
        t.start();
        t.setPriority(Thread.NORM_PRIORITY-1); //reduce priority of thread
        
    }
    
    public void run() {
        while(true) {
        Enumeration<EventReceiver> elems;
        eventReceivers = ep.eventReceivers;
        EventReceiver er;
        elems = eventReceivers.elements();
            while(elems.hasMoreElements()) {
                // iterate through receivers looking for event recipients that have expired
                er = elems.nextElement();
                if(!er.isActive()) {
                    if(Debug.on) Debug.println("Removing receiver " + er.toString());
                    ep.removeRecipient(er);
                    //remove expired receivers
                }
            }
            try {
                //sleep until there's a membership change/or registry event
                synchronized(mylock) {
                    mylock.wait(1000);
                }
            } catch (InterruptedException e) {
                continue;
            }
        
        }
    }

    public void wake() {
        synchronized(mylock) {
            mylock.notifyAll();
        }
    }
}
