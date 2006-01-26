/**
 * 
 */
package panoply.sphere;

import java.io.Serializable;
import java.util.Collection;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.CacheEvent;
import panoply.event.DirectedEvent;
import panoply.event.Event;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.RegistryEvent;
import panoply.event.StateEvent;
import panoply.utils.debug.Debug;

/**
 * @author vrama
 *
 */
public class SphereCache extends EventReceiver implements Runnable {

    class keyRec{
        SphereID lsid;
        SphereID rsid;
        Object req;
        
        public keyRec()
        {
        }
    }
    Thread scthread;
    SphereManager localSM;
    PriorityBlockingQueue<Event> eventQueue;
    static Hashtable<keyRec,Event> store;
    static Hashtable<Vector,keyRec> pointers;
    //static Hashtable<Hashtable<SphereID,SphereID>,Event> store;
    
    /**
     * 
     */
    public SphereCache(SphereManager sm) {
        super();
        this.localSM = sm;
        localSM.queueEvent(new RegistryEvent(this));
        eventQueue = new PriorityBlockingQueue<Event>();
        //store = new Hashtable<Hashtable<SphereID,SphereID>,Event>();
        store = new Hashtable<keyRec,Event>();
        pointers = new Hashtable<Vector,keyRec>();
        scthread = new Thread(this);
        if(Debug.on) Debug.println("Sphere Cache Initialized");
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
                    if(evt.getSubTypeVal() == EventSubType.RESPONSE)
                    {
                        CacheEvent cev = (CacheEvent) evt;
                        Vector vat = (Vector) cev.getAttachment();
                        /*Hashtable appMap = new Hashtable();
                        appMap.put((SphereID)vat.elementAt(0),evt.eventproducer);*/
                        keyRec kr = new keyRec();
                        kr.lsid = (SphereID) vat.elementAt(0);
                        kr.rsid = evt.eventproducer;
                        Event rc = (Event) vat.elementAt(1);
                        if(vat.size() == 3)
                            kr.req = vat.elementAt(2);
                        else
                            kr.req = new String("");
                        if(Debug.on)
                            Debug.println("SphereCache: Storing content sent by " + evt.eventproducer + " for " + (SphereID)vat.elementAt(0));
                        //store.put(appMap,(Event) vat.elementAt(1));
                        store.put(kr,rc);
                        Vector map = new Vector(0,1);
                        map.addElement(kr.lsid);
                        map.addElement(kr.rsid);
                        pointers.put(map,kr);
                        continue;
                    }
                    if(evt.getSubTypeVal() == EventSubType.REQUEST)
                    {
                        System.out.println("SphereCache: Received REQUEST from " + evt.eventproducer);
                        CacheEvent cev = (CacheEvent) evt;
                        Vector vat = (Vector) cev.getAttachment();
                        SphereID rsid = (SphereID) vat.elementAt(0);
                        Event req = (Event) vat.elementAt(1);
                        SphereID lsid = req.eventproducer;
                        Event resp = pick(lsid,rsid,req);
                        if(resp != null)
                        {
                            DirectedEvent de = new DirectedEvent(req,resp);
                            localSM.queueEvent(de);
                        }
                        continue;
                    }
                }
                else
                    if(Debug.on)
                        Debug.println("SphereCache: Don't know what to do with this event! Discarding. ");
            }
        }
    }

    public static boolean hit(SphereID lsid, SphereID rsid) {
        Vector v = new Vector(0,1);
        v.addElement(lsid);
        v.addElement(rsid);
        if(pointers.containsKey(v))
            return true;
        else
            return false;
        /*Enumeration e = store.keys();
        while(e.hasMoreElements())
        {
            Hashtable h = (Hashtable) e.nextElement();
            Enumeration ee = h.keys();
            while(ee.hasMoreElements())
            {
                SphereID esid = (SphereID) ee.nextElement();
                if(esid.equals(lsid) && ((SphereID)h.get(esid)).equals(rsid))
                    return true;
            }
        }
        return false;*/
    }

    public Event pick(SphereID lsid, SphereID rsid, Event req) {
        keyRec kr = new keyRec();
        kr.lsid = lsid;
        kr.req = req;
        kr.rsid = rsid;
        Object val = store.get(kr);
        if(val == null)
            return null;
        else
            return (Event) val;
        /*Enumeration e = store.keys();
        while(e.hasMoreElements())
        {
            Hashtable h = (Hashtable) e.nextElement();
            Enumeration ee = h.keys();
            while(ee.hasMoreElements())
            {
                SphereID esid = (SphereID) ee.nextElement();
                if(esid.equals(lsid) && ((SphereID)h.get(esid)).equals(rsid))
                    return (Event) store.get(h);
            }
        }
        return null;*/
    }
}
