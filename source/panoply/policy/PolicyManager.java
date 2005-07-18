/* The Policy Manager, a core component of a Sphere,
 * is instantiated and started up by the Sphere Manager.
 * 
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.policy;

import java.io.*;
import java.lang.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;
import java.security.*;
import jpl.*;

import panoply.network.*;
import panoply.sphere.*;
import panoply.security.*;
import panoply.apps.*;
import panoply.event.*;
import panoply.utils.debug.*;

public class PolicyManager implements Runnable, EventReceiver {
    SphereManager localSphereManager;
    Thread pmthread; 
    PriorityBlockingQueue<Event> eventQueue;
 
	static final int MAX_QUEUE_LENGTH = 100;	// Number of entities we can simultaneously negotiate with
	static Negotiation connections[];			// Threads handling negotiation with each entity
	static Hashtable connectionMap;
	static int qlen = 0;
    
    public PolicyManager(SphereManager sm)
    {
        this.localSphereManager = sm;
        initialize();
        
        pmthread = new Thread(this);
        pmthread.start();
    }
  
    void initialize()
    {
        localSphereManager.queueEvent(new RegistryEvent(this));
		qlen = 0;
		connections = new Negotiation[MAX_QUEUE_LENGTH];
		connectionMap = new Hashtable();
        //create event queue
        eventQueue = new PriorityBlockingQueue<Event>(100);
    }
    
    //Runnable interface
    public void run()
    {
        Event evt;
        while(true)
        {
            evt = eventQueue.poll();
            if(evt == null)
            { //nothing in the queue
                try {
                    Thread.sleep(1000); //yield to other threads
                } catch (InterruptedException e) {} 
                continue; 
            } else
            {
                if(evt instanceof PolicyEvent)
                {
                    PolicyEvent pevt = (PolicyEvent)evt;
                    NegotiationMessage nme = pevt.core;
                    String esrc = pevt.eventproducer.readablename;
                    String nmsrc = nme.getSrc();
                    if(!esrc.equals(nmsrc))
                    {
                        if(Debug.on)
                            Debug.println("Policy Manager: Source IDs unmatched. Dropping event");
                        return;			// Drop event if internal and external source names don't match.
                    }
                    if(esrc.equals(Sphere.getSpherename()))
                    {
                        if(Debug.on)
                            Debug.println("Policy Manager: Event sent by me. Dropping event");
                        return;
                    }
                    else
                    {
                        Negotiation n = mapNeg(esrc);
                        if(n == null)
                        {
                            connections[qlen++] = new Negotiation();
                            connectionMap.put(esrc,connections[qlen-1]);
                        }
                        else
                        {
                            
                        }
        		        // Figure out which Negotiator thread we need to send this received event to.
                    }
                }
            }
        }
    }
    
    
    //EventReceiver interface 
    
    public void queueEvent(Event evt)
    {
        eventQueue.offer(evt);
    }
    
    public EnumSet getEventInterest()
    {
        return EnumSet.of(Event.EventType.POLICY);
    }
    
    public String[] getSupplementalEventInterest()
    {
        return null;
    }
}
