/**
 * 
 */
package panoply.sphere;

import java.io.Serializable;
import java.util.Hashtable;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.CacheEvent;
import panoply.event.DirectedEvent;
import panoply.event.Event;
import panoply.event.EventReceiver;
import panoply.event.EventType;
import panoply.event.RegistryEvent;
import panoply.event.StateEvent;
import panoply.utils.debug.Debug;

/**
 * @author vrama
 *
 */
public class SphereCache extends EventReceiver implements Runnable {

    Thread scthread;
    SphereManager localSM;
    PriorityBlockingQueue<Event> eventQueue;
    Hashtable<SphereID,Event> store = new Hashtable<SphereID,Event>();
    
    /**
     * 
     */
    public SphereCache(SphereManager sm) {
        super();
        this.localSM = sm;
        localSM.queueEvent(new RegistryEvent(this));
        eventQueue = new PriorityBlockingQueue<Event>();
        scthread = new Thread(this);
        if(Debug.on)    Debug.println("Sphere Cache Initialized");
        scthread.start();
    }

    /* (non-Javadoc)
     * @see panoply.event.EventReceiver#queueEvent(panoply.event.Event)
     */
    @Override
    public void queueEvent(Event evt) {
        synchronized(eventQueue) {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
            }
    }

    /* (non-Javadoc)
     * @see panoply.event.EventReceiver#getEventInterest()
     */
    @Override
    public int[] getEventInterest() {
        return new int[] {EventType.CACHE};
    }

    /* (non-Javadoc)
     * @see panoply.event.EventReceiver#getUserInterest()
     */
    @Override
    public String[] getUserInterest() {
        // TODO Auto-generated method stub
        return null;
    }

    /* (non-Javadoc)
     * @see java.lang.Runnable#run()
     */
    public void run() {
        Event evt;
        while(true)
        {
            evt = eventQueue.poll();
            if(evt == null)
            { //nothing in the queue
                try {
                    synchronized(eventQueue) {
                        eventQueue.wait();
                    }
                } catch (InterruptedException e) {} 
                continue; 
            } else
            {
                if(evt instanceof CacheEvent)
                {
                    if(Debug.on)
                        Debug.println("SphereCache: Storing content sent by " + evt.eventproducer);
                    CacheEvent cev = (CacheEvent) evt;
                    store.put(evt.eventproducer,(Event) cev.getAttachment());
                }
                else if(evt instanceof DirectedEvent)
                {
                    DirectedEvent de = (DirectedEvent) evt;
                    if(de.eventproducer == localSM.sid)
                    {
                        // Divert request. Figure out what the appropriate response should be from the store.
                        Event ex = de.extractEvent();
                        if(ex instanceof StateEvent)
                        {
                            SphereID sid = getEndSphere(de);
                            StateEvent se = (StateEvent) ex;
                            Event ereply = store.get(sid);
                            DirectedEvent reply = new DirectedEvent(se,ereply);
                            localSM.queueEvent(reply);
                        }
                    }
                    else
                        queueEvent(de.extractEvent());
                }
                else
                    if(Debug.on)
                        Debug.println("SphereCache: Don't know what to do with this event! Discarding. ");
            }
        }
    }

    SphereID getEndSphere(DirectedEvent de) {
        SphereID sid = null;
        while(de.hasNextSphere())
            sid = de.getNextSphere();
        return sid;
    }

    public boolean hit(SphereID sid) {
        if(store.get(sid) != null)
            return true;
        return false;
    }

    
}
