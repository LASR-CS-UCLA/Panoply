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

import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.event.CacheEvent;
import panoply.event.DirectedEvent;
import panoply.event.Event;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.MemberEvent;
import panoply.event.RegistryEvent;
import panoply.event.StateEvent;
import panoply.utils.debug.Debug;

/**
 * @author vrama
 *
 */

class idRec{
    SphereID lsid;
    SphereID rsid;
    
    public idRec(SphereID l, SphereID r)
    {
        lsid = l;
        rsid = r;
    }

    public int hashCode()
    {
        return (new String(lsid.toString() + rsid.toString())).hashCode();
    }
    
    public boolean equals(Object o)
    {
        if(o instanceof idRec)
        {
            idRec io = (idRec) o;
            if(lsid.equals(io.lsid) && rsid.equals(io.rsid))
                return true;
            else
                return false;
        }
        else
            return false;
    }
}

public class SphereCache extends EventReceiver implements Runnable {
    static final String ModuleName = "SphereCache";

    class keyRec{
        SphereID lsid;
        SphereID rsid;
        Object req;
        
        public keyRec()
        {
        }
        
        public int hashCode()
        {
            String s = new String(lsid.toString() + rsid.toString());
            if(req instanceof StateEvent)
                s = s + ((StateEvent)req).hashString();
            return s.hashCode();
        }
        
        public boolean equals(Object o)
        {
            if(o instanceof keyRec)
            {
                keyRec io = (keyRec) o;
                if(lsid.equals(io.lsid) && rsid.equals(io.rsid) && req.equals(io.req))
                    return true;
                else
                    return false;
            }
            else
                return false;
        }
    }
    Thread scthread;
    SphereManager localSM;
    PriorityBlockingQueue<Event> eventQueue;
    Hashtable<idRec, Vector> serve;
    static Hashtable<keyRec,Event> store;
    static Hashtable<idRec,keyRec> pointers;
    
    /**
     * 
     */
    public SphereCache(SphereManager sm) {
        super();
        this.localSM = sm;
        localSM.queueEvent(new RegistryEvent(this));
        eventQueue = new PriorityBlockingQueue<Event>();
        serve = new Hashtable<idRec,Vector>();
        store = new Hashtable<keyRec,Event>();
        pointers = new Hashtable<idRec,keyRec>();
        scthread = new Thread(this,"SphereCache");
        if(Debug.on) Debug.println(ModuleName, Debug.INFO, "Initialized");
        scthread.start();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				sm, 		// creatorObject
				null		// unknown conditionEvent
				);
    }

    /* (non-Javadoc)
     * @see panoply.event.EventReceiver#queueEvent(panoply.event.Event)
     */
    @Override
    public void queueEvent(Event evt) {
		logEventQueued(evt);		// logging trace for analyzer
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
        return new int[] {EventType.CACHE, EventType.MEMBERSHIP};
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
                        if(eventQueue.peek() == null)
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
                        for(int i=1;i<vat.size();i++)
                        {
                            keyRec kr = new keyRec();
                            kr.lsid = (SphereID) vat.elementAt(0);
                            kr.rsid = evt.eventproducer;
                            Vector epair = (Vector) vat.elementAt(i);
                            Event rc = (Event) epair.elementAt(0);
                            if(epair.size() == 2)
                                kr.req = epair.elementAt(1);
                            else
                                kr.req = new String("");
                            store.put(kr,rc);
                            if(i==1)
                            {
                                // Knowing that at least one entry exists in 'store' for a connection pair is enough,
                                // since we will check 'pointers' only for a hit.
                                idRec map = new idRec(kr.lsid,kr.rsid);
                                pointers.put(map,kr);
                            }
                        }
                        if(Debug.on)
                            Debug.println(ModuleName, Debug.MOREINFO, "Storing content sent by " + evt.eventproducer + 
                                    " for " + (SphereID)vat.elementAt(0));
                        continue;
                    }
                    if(evt.getSubTypeVal() == EventSubType.REQUEST)
                    {
                        if(Debug.on) Debug.println(ModuleName, Debug.MOREINFO, "Received REQUEST from " + evt.eventproducer);
                        CacheEvent cev = (CacheEvent) evt;
                        Vector vat = (Vector) cev.getAttachment();
                        SphereID[] path = (SphereID[]) vat.elementAt(0);
                        SphereID rsid = path[path.length - 1];
                        Event req = (Event) vat.elementAt(1);
                        SphereID lsid = req.eventproducer;
                        if(req.getSubTypeVal() == EventSubType.UPDATE)
                        {
                            DirectedEvent de = new DirectedEvent(req,path);
                            idRec map = new idRec(lsid,rsid);
                            Vector supd = serve.get(map);
                            if(supd == null)
                                supd = new Vector(0,1);
                            supd.addElement(de);
                            serve.put(map,supd);
                        }
                        else
                        {
                            Event resp = pick(lsid,rsid,req);
                            if(resp != null)
                            {
                                DirectedEvent de = new DirectedEvent(req,resp);
                                localSM.queueEvent(de);
                            }
                        }
                        continue;
                    }
                }
                else if(evt instanceof MemberEvent)
                {
                    MemberEvent me = (MemberEvent) evt;
                    SphereHandle sh = (SphereHandle) evt.attachment;
                    SphereID id = sh.getSphereid();
                    if(me.getSubTypeVal() == EventSubType.REGISTER)
                    {
                        Enumeration e = serve.keys();
                        while(e.hasMoreElements())
                        {
                            idRec ir = (idRec) e.nextElement();
                            if(id.equals(ir.rsid))
                            {
                                Vector supd = serve.get(ir);
                                for(int i=0;i<supd.size();i++)
                                    localSM.queueEvent((DirectedEvent)supd.elementAt(i));
                                if(Debug.on) Debug.println(ModuleName, Debug.MOREINFO, "Sending updates to " + ir.rsid);
                                serve.remove(ir);
                            }
                        }
                    }
                    continue;
                }
                else
                    if(Debug.on)
                        Debug.println(ModuleName, Debug.DETAIL, "Don't know what to do with a <" + evt + "> event! Discarding.");
            }
        }
    }

    public static boolean hit(SphereID lsid, SphereID rsid) {
        idRec v = new idRec(lsid,rsid);
        if(pointers.containsKey(v))
            return true;
        else
            return false;
    }

    public Event pick(SphereID lsid, SphereID rsid, Event req) {
        keyRec kr = new keyRec();
        kr.lsid = lsid;
        kr.req = req;
        kr.rsid = rsid;
        /*Enumeration e = store.keys();
        while(e.hasMoreElements())
        {
            keyRec ke = (keyRec) e.nextElement();
            if(kr.lsid.equals(ke.lsid) && kr.rsid.equals(ke.rsid) && kr.req.equals(ke.req))
                return store.get(ke);
        }*/
        Object val = store.get(kr);
        if(val == null)
            return null;
        else
            return (Event) val;
    }
}
