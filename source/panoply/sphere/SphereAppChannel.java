package panoply.sphere;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.NotSerializableException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.Socket;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Random;
import java.util.Vector;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;

import analyzer.log.AnalyzerEventParameter;

import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.CodeID;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.event.CacheEvent;
import panoply.event.DirectedEvent;
import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.JoinEvent;
import panoply.event.PolicyEvent;
import panoply.event.RegistryEvent;
import panoply.utils.debug.Debug;

public class SphereAppChannel extends EventReceiver implements Runnable {
    static final String ModuleName = "SphereAppChannel";
	Socket sock = null;
	Event event = null;
	SphereAppInterface localSphere = null;
	ObjectInputStream ois = null;
	ObjectOutputStream oos = null;
	Vector attachedEventDispatchers = null;
	boolean killed = false;
	long lastsentevent = 0;
	SphereID appsid = null;
	boolean setappsid = false;
    Vector expired = new Vector(0,1);
    LinkedBlockingQueue eventQueue;
	String sacID = new String("SAC");
	static final int CACHE_SIZE = 10000;
    static Hashtable<eventPolicyRec,Boolean> policyCache = new Hashtable<eventPolicyRec,Boolean>(CACHE_SIZE,1);
    static Vector<eventPolicyRec> policyCacheOrdering = new Vector<eventPolicyRec>(0,1);
    static int eventCounter = 0;
    static long eventProcTime = 0;
    static long totalFilterTime = 0;
    
    class eventPolicyRec {
        SphereID source;
        EventType et;
        EventSubType est;
        String ut;
        
        public eventPolicyRec(SphereID sid, EventType eet, EventSubType eest, String eut)
        {
            source = sid;
            et = eet;
            est = eest;
            ut = eut;
        }
        
        public eventPolicyRec(Event evt)
        {
            source = evt.sourcesphere;
            et = evt.getType();
            est = evt.getSubType();
            ut = evt.getUserType();
        }
        
        public boolean equals(Object oepr)
        {
            if(oepr == null)
                return false;
            if(oepr instanceof eventPolicyRec)
            {
                eventPolicyRec epr = (eventPolicyRec) oepr;
                if(!source.equals(epr.source))
                    return false;
                if(et.val != epr.et.val)
                    return false;
                if(est.val != epr.est.val)
                    return false;
                if(!ut.equals(epr.ut))
                    return false;
                return true;
            }
            else
                return false;
        }
        
        public int hashCode()
        {
            return (source.toString() + et.toString() + est.toString() + ut).hashCode();
        }
    }
    
    class qSAC extends Thread {
		boolean running = true;
        public qSAC(String name)
        {
			super(name);
        }
        
        // Cache Replacement Policy: First-In-First-Out (FIFO)
        void updatePolicyCache(eventPolicyRec epr, boolean bval)
        {
            if(policyCache.size() == CACHE_SIZE)
            {
                // Get entry at the head of the FIFO queue
                eventPolicyRec firstIn = policyCacheOrdering.remove(0);
                policyCache.remove(firstIn);
            }
            policyCache.put(epr,bval);
            policyCacheOrdering.addElement(epr);
        }
        
        public void run() {
            Event evt;
            while(running)
            {
                evt = (Event) eventQueue.poll();
                if(evt == null)
                { //nothing in the queue
                    try {
                        synchronized(eventQueue) {
                            if(eventQueue.peek() == null)
                                eventQueue.wait();
                        }
                    } catch (InterruptedException e) {e.printStackTrace();} 
                    continue; 
                } else
                {
                	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventPolled(
                			CodeID.P_SPHERE_APP_CHANNEL_POLL, evt, this);
                    //this event was created by the application, don't queue it to the app
                	
					if(evt.eventproducer.equals(appsid)) {
                        if(Debug.on) Debug.print(ModuleName, Debug.INFO, "Dropping event produced by app " + appsid);
                        continue;
                    }
                    
                    //Testing purposes
                    String negTest = SpherePrefs.getProperty("NegotiationTesting");
                    long filterTime = 0;
                    if(negTest != null && negTest.equals("on") && eventCounter < 10000)
                    {
                        if(eventCounter == 0)
                            eventProcTime = System.currentTimeMillis();
                        filterTime = System.currentTimeMillis();
                    }
                    
                    // Check policy cache before trying to run a query
                    eventPolicyRec epr = new eventPolicyRec(evt);
                    String usePolCache = SpherePrefs.getProperty("UsePolicyCache");
                    Boolean pass;
                    if(usePolCache != null && usePolCache.equals("yes"))
                        pass = policyCache.get(epr);
                    else
                        pass = null;
                    String approve = "";
                    
					if(pass == null)
                    {
                        if(Debug.on) Debug.print(ModuleName, Debug.INFO, "Policy test for event " + evt + " REQUIRED");
                        // Intercept events for policy mediation
    					if(Debug.on) Debug.println("SphereAppChannel",Debug.WARNING,"Sending event from " + evt.eventproducer + " to policy for eval " + evt);
                        PolicyEvent pe = new PolicyEvent(new EventSubType(EventSubType.QUERY));
                        Vector pq = new Vector(2,0);
                        pq.addElement(appsid);
                        pq.addElement(evt);
                        pe.setAttachment(pq);
                        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
                        		CodeID.P_SPHERE_APP_CHANNEL_POLICY_QUERY_CREATE,		// protocolID
                        		pe, 		// createdObject
                        		this, 		// creatorObject
                        		evt, 		// conditionEvent
                        		null		// no extraParameter
                        		);
                        
                        // Add something here to force it to wait for approval.
                        try{
                            boolean sentQuery = false;
                            while(true)
                            {
                                synchronized(localSphere.sm.policymanager.evtPermit)
                                {
                                    if(!sentQuery) {
                                    	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
                                    			CodeID.P_SPHERE_APP_CHANNEL_POLICY_QUERY_SEND,		// protocolID
                                    			pe, 			// analyzerEventInterface
                                    			this, 			// forwarder
                                    			localSphere.sm.policymanager, // receiver
                                    			null			// no conditionEvent
                                    			);
                                        localSphere.sm.policymanager.queueEvent(pe);
                                        sentQuery = true;
                                    }
    								if(Debug.on) Debug.println("SphereAppChannel",Debug.WARNING,"Waiting for policy evaluation");
    								localSphere.sm.policymanager.evtPermit.wait();
    								
                                    approve = localSphere.sm.policymanager.evtPermit.get(appsid);
                                    if(approve != null) {
                                        break;
                                    }
                                }
                            }
                        } catch(InterruptedException ie) {ie.printStackTrace();}
                        if(usePolCache != null && usePolCache.equals("yes"))
                        {
                            if(approve.equals("yes"))
                                updatePolicyCache(epr,true);
                            else
                                updatePolicyCache(epr,false);
                        }
                    }
                    else
                    {
                        if(Debug.on) Debug.print(ModuleName, Debug.INFO, "Policy test for event " + evt + " BYPASSED");
                        if(pass)
                            approve = "yes";
                        else
                            approve = "no";
                    }
                    if(!approve.equals("yes")) { 
                        if(Debug.on) Debug.print(ModuleName, Debug.INFO, "Policy forced dropping event intended for app " + appsid);
                        
                        //Testing purposes
                        negTest = SpherePrefs.getProperty("NegotiationTesting");
                        if(negTest != null && negTest.equals("on") && eventCounter < 10000)
                        {
                            filterTime = System.currentTimeMillis() - filterTime;
                            totalFilterTime = totalFilterTime + filterTime;
                            eventCounter++;
                            if(eventCounter == 10000)
                            {
                                eventProcTime = System.currentTimeMillis() - eventProcTime;
                                try{
                                    java.io.FileWriter fw = new java.io.FileWriter("evtProcTimes",true);
                                    fw.append(totalFilterTime + " " + eventProcTime + "\n");
                                    fw.close();
                                    (new java.io.File("/home/vrama/semaphore")).createNewFile();
                                } catch(IOException ioe) {ioe.printStackTrace();}
                                eventCounter = 0;
                                eventProcTime = 0;
                                totalFilterTime = 0;
                            }
                        }
                        
                        continue;
                    }
                    else
                        if(Debug.on) Debug.print(ModuleName, Debug.INFO, "Policy permitted sending event to app " + appsid);
                    
                    //Testing purposes
                    negTest = SpherePrefs.getProperty("NegotiationTesting");
                    if(negTest != null && negTest.equals("on") && eventCounter < 10000)
                    {
                        filterTime = System.currentTimeMillis() - filterTime;
                        totalFilterTime = totalFilterTime + filterTime;
                        eventCounter++;
                        if(eventCounter == 10000)
                        {
                            eventProcTime = System.currentTimeMillis() - eventProcTime;
                            try{
                                java.io.FileWriter fw = new java.io.FileWriter("evtProcTimes",true);
                                fw.append(totalFilterTime + " " + eventProcTime + "\n");
                                fw.close();
                                (new java.io.File("/home/vrama/semaphore")).createNewFile();
                            } catch(IOException ioe) {ioe.printStackTrace();}
                            eventCounter = 0;
                            eventProcTime = 0;
                            totalFilterTime = 0;
                        }
                    }
                    
                    long eventhash = evt.hashCode();
                    //this event is a duplicate, ignore
                    if(eventhash == lastsentevent) {
                        if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Event is last seen, dropping");
                        continue;
                    } else lastsentevent = eventhash;
                    
                    try{
                        try { 
                            // Trap Member UNREGISTER Event; checked for pre-cached content; if present, don't let app know.
                            if(evt.getType().val == EventType.MEMBERSHIP && evt.getSubType().val == EventSubType.UNREGISTER)
                            {
                                if((evt.getAttachment()) instanceof SphereHandle)
                                {
                                    SphereHandle sh = (SphereHandle)evt.getAttachment();
                                    if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO, appsid + " ; " + sh.getSphereid());
                                    boolean chit = SphereCache.hit(appsid,sh.getSphereid());
                                    if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO, appsid + " ; " + sh.getSphereid());
                                    if(chit)
                                    {
                                        expired.addElement(sh.getSphereid());
                                        continue;
                                    }
                                }
                            }
                            if(evt.getType().val == EventType.MEMBERSHIP && evt.getSubType().val == EventSubType.REGISTER)
                            {
                                if((evt.getAttachment()) instanceof SphereHandle)
                                {
                                    SphereHandle sh = (SphereHandle)evt.getAttachment();
                                    if(expired.contains(sh.getSphereid()))
                                        expired.remove(sh.getSphereid());
                                }
                            }
							/*
							if(!(evt.attachment instanceof Serializable))
									System.out.println("Event attachment not serializable!");
							else {*/
							if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Serializing event to application " + evt);
							if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
									CodeID.P_SPHERE_APP_CHANNEL_SEND_OOS, evt, this, oos, null);
								oos.writeObject(evt);
                            	oos.flush();
								oos.reset();
								Thread.yield();
							//}
                        } catch(NotSerializableException nse) {
                        	SphereHandle sh = (SphereHandle) evt.attachment;
							if(Debug.on) Debug.println("SphereAppChannel",Debug.WARNING,"Tried to send non-serializable event " + evt.getClass() + " "+ evt + " attachment="+evt.attachment.getClass()+" "+evt.attachment+" "+nse);							
						} catch(SocketException se) {
                            oos.close(); 
                            ois.close(); 
                            sock.close(); 
                            if(!killed) {
                                killed = true;
                                localSphere.sm.queueEvent(new Event(new EventType(EventType.EVENT), new EventSubType(EventSubType.UPDATE)));
                            }
                            
                        } 
                    } catch (IOException ie) {
                        if(!killed) {
                            ie.printStackTrace();
                            killed = true;
                            localSphere.sm.queueEvent(new Event(new EventType(EventType.EVENT), new EventSubType(EventSubType.UPDATE)));
                        }
                    }
                }
            }
        }
    }
    qSAC qthread;

    /**
	 * Non-public constructor can only be used by panoply.sphere.*
	 * Creates a SphereAppChannel over a specified socket, 
	 * with the specified appl. interface.
	 * @param s
	 * @param caller
	 */
	
	SphereAppChannel(Socket s, SphereAppInterface caller) {
		sock = s;
		localSphere = caller;		
		attachedEventDispatchers = new Vector();
        eventQueue = new LinkedBlockingQueue();
		Random rng = new Random();
		sacID = sacID + rng.nextDouble();
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectAssociated(
				CodeID.P_SPHERE_APP_CHANNEL_SPHEREID,		// protocolID
				this, 										// sourceObject
				localSphere.sm.sid, 						// destObject
				null, 										// conditionEvent
				new AnalyzerEventParameter(ParameterName.SphereManager, localSphere.sm)	// extraParameter
				);
 		
        qthread = new qSAC("SphereAppChannel QueueHandler");
        qthread.start();
	}
	
	public void run() {
		try {   
			ois = new ObjectInputStream(sock.getInputStream());
			oos = new ObjectOutputStream(sock.getOutputStream());
			oos.writeObject(localSphere.sm.sid);
			oos.flush();
		} catch (IOException ioe) {ioe.printStackTrace();}
		try {
			while(!killed) {
				try {
					//oos.flush();
					event = (Event) ois.readObject();
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
							CodeID.P_SPHERE_APP_CHANNEL_RECV_FROM_OOS,		// protocolID
							event,		// analyzerEventInterface
							ois, 		// sender
							this, 		// receiver
							null		// conditionEvent
							);
                    event.sourcesphere = localSphere.sm.sid;    // Set sphereID for outgoing event
                    if(event.getTypeVal() == EventType.DIRECTED)
                    {
                        DirectedEvent de = (DirectedEvent) event;
                        Event emb = de.getEmbeddedEvent();
                        emb.sourcesphere = localSphere.sm.sid;    // Set sphereID for outgoing event
                        de.embedEvent(emb);
                        event = de;
                    }
					
				} catch (ClassNotFoundException cnfe) {cnfe.printStackTrace();}
				//catch (ClassCastException cce) { Debug.println("SphereAppChannel: Event class cast problem"); } //umm.... not an event?
				catch (EOFException eof) {
					oos.close(); 
					ois.close(); 
					sock.close(); 
					if(!killed) {
						killed = true;
						localSphere.sm.queueEvent(new Event(new EventType(EventType.EVENT), new EventSubType(EventSubType.UPDATE)));
					}
					continue;
				}
				
				if(event !=null) {
					if(event.eventproducer==null) event.eventproducer = new SphereID(sacID);
					if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Got event from application "  + event.eventproducer + ": " + event.toString());
					
					if(!setappsid) {
						appsid = event.eventproducer; //
						setappsid = true;

						if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectAssociated(
								CodeID.P_SPHERE_APP_CHANNEL_APPID,			// protocolID
								this, 										// sourceObject
								appsid,				 						// destObject
								event, 										// conditionEvent
								new AnalyzerEventParameter(ParameterName.SphereID, localSphere.sm.sid)	// extraParameter
								);
					}
					event.producingobject = this;

					//If the event is paired, we need to tell the EventProcessor to watch for the paired partner
					if(event.paired) { 
						final String eventuid = event.getUniqueID().toString(); 
						//create the EventMatcher that matches our event
						EventMatcher ed = new EventMatcher() {
							public int [] getEventInterest() { return null; };
							public String[] getSupplementalEventInterest() { 
								String sei[] = new String[1];
								sei[0] = eventuid;
								//if(Debug.on) Debug.println("(SphereAppChannel) EventProcessor: Checking UID on supplementary: " + sei[0]);
								return sei;
							}
						};
						//create a new reg event that registers for our pair
						RegistryEvent re = new RegistryEvent(ed);
						if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
								CodeID.P_SPHERE_APP_CHANNEL_EVENT_REG_CREATE,
								re,			// createdObject
								this, 		// creatorObject
								event,		// conditionEvent
								new AnalyzerEventParameter(ParameterName.EventReceiver, this)		// pram
								);
						processEvent(re); //send the new reg event out
					}
					processEvent(event); //send the event out
					Thread.yield();
				}
			}
		} catch (IOException ie) { }
		finally { 
			try {
				if(!killed) {
					killed = true;
					localSphere.sm.queueEvent(new Event(new EventType(EventType.EVENT), new EventSubType(EventSubType.UPDATE)));
				}
				oos.close(); ois.close(); sock.close();
			} catch (IOException ie) { ie.printStackTrace();}
		}
		qthread.running = false;
		synchronized(eventQueue) {
			eventQueue.notifyAll();
		}
	}
	
	/**
	 * Process incoming registration events, replacing the attachement with a handle to the current channel.
	 * This will be used by the EventProcessor to make sure the events get to the appropriate app.
	 * @param evt
	 */
	public void processEvent(Event evt) {
		if(evt.getTypeVal() == EventType.EVENT && evt.getSubTypeVal() == EventSubType.REGISTER) {
         
	         if (Debug.on) {
	             Debug.println(ModuleName,Debug.INFO,"Attaching application channel to event");
	         }
	         
	         attachedEventDispatchers.add(evt.attachment);

         evt.attachment = this;
		}
		
        if(evt instanceof DirectedEvent && !expired.isEmpty())
        {
            DirectedEvent de = (DirectedEvent) evt;
            Vector path = new Vector(0,1);
            while(de.hasNextSphere())
                path.addElement(de.getNextSphere());
            SphereID[] sid;
            if(path.size() == 0)
                sid = null;
            else
                sid = new SphereID[path.size()];
            for(int i=0;i<path.size();i++)
                sid[i] = (SphereID) path.elementAt(i);
            if(sid != null && expired.contains(sid[sid.length -1]))
            {
                Vector vat = new Vector(0,1);
                vat.addElement(sid);
                vat.addElement(de.extractEvent());
                CacheEvent ce = new CacheEvent(vat);
                ce.setSubType(EventSubType.REQUEST);
                localSphere.receivedAppEvent(ce);
                return;
            }
        }

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
				CodeID.P_SPHERE_APP_CHANNEL_SEND_SPHEREAPPINT,				// protocolID
				evt,				// analyzerEventInterface
				this, 				// sender
				localSphere,		// receiver
				null,				// condition
				new AnalyzerEventParameter(ParameterName.EventReceiver, this)	// param
				);
		localSphere.receivedAppEvent(evt);
		
     }
    
    public void queueEvent(Event evt)
    {
		logEventQueued(evt);		// logging trace for analyzer
        synchronized(eventQueue) {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
        }
    }
	
	
	//TODO: need to actually query applications...
	
	public boolean mayEnterRescueMode() {
		return true;
	}
	
	//Events for this application are written out over our ObjectOutputStream
	/*public void queueEvent(Event evt) {
		
		//this event was created by the application, don't queue it to the app
		if(evt.eventproducer.equals(appsid)) {
			if(Debug.on) Debug.print(ModuleName, Debug.INFO, "Dropping event produced by app " + appsid);
			return;
		}
		
        // Intercept events for policy mediation
        PolicyEvent pe = new PolicyEvent(new EventSubType(EventSubType.QUERY));
        Vector pq = new Vector(2,0);
        pq.addElement(appsid);
        pq.addElement(evt);
        pe.setAttachment(pq);
        localSphere.sm.policymanager.queueEvent(pe);
        // Add something here to force it to wait for approval.
        String approve = "";
        try{
            while(true)
            {
                synchronized(localSphere.sm.policymanager.evtPermit)
                {
                    localSphere.sm.policymanager.evtPermit.wait();
                    approve = localSphere.sm.policymanager.evtPermit.get(appsid);
                    if(approve != null)
                        break;
                }
            }
        } catch(InterruptedException ie) {ie.printStackTrace();}
        if(!approve.equals("yes"))
        {
            if(Debug.on) Debug.print(ModuleName, Debug.INFO, "Policy forced dropping event intended for app " + appsid);
            return;
        }
        
		long eventhash = evt.hashCode();
		//this event is a duplicate, ignore
		if(eventhash == lastsentevent) {
			return;
		} else lastsentevent = eventhash;
		
		try{
			try { 
                // Trap Member UNREGISTER Event; checked for pre-cached content; if present, don't let app know.
                if(evt.getType().val == EventType.MEMBERSHIP && evt.getSubType().val == EventSubType.UNREGISTER)
                {
                    if((evt.getAttachment()) instanceof SphereHandle)
                    {
                        SphereHandle sh = (SphereHandle)evt.getAttachment();
                        if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO, appsid + " ; " + sh.getSphereid());
                        boolean chit = SphereCache.hit(appsid,sh.getSphereid());
                        if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO, appsid + " ; " + sh.getSphereid());
                        if(chit)
                        {
                            expired.addElement(sh.getSphereid());
                            return;
                        }
                    }
                }
                if(evt.getType().val == EventType.MEMBERSHIP && evt.getSubType().val == EventSubType.REGISTER)
                {
                    if((evt.getAttachment()) instanceof SphereHandle)
                    {
                        SphereHandle sh = (SphereHandle)evt.getAttachment();
                        if(expired.contains(sh.getSphereid()))
                            expired.remove(sh.getSphereid());
                    }
                }
				oos.writeObject(evt);
				oos.flush();
			} catch(SocketException se) {
				oos.close(); 
				ois.close(); 
				sock.close(); 
				if(!killed) {
					killed = true;
					localSphere.sm.queueEvent(new Event(new EventType(EventType.EVENT), new EventSubType(EventSubType.UPDATE)));
				}
				
			} 
		} catch (IOException ie) {
			if(!killed) {
				ie.printStackTrace();
				killed = true;
				localSphere.sm.queueEvent(new Event(new EventType(EventType.EVENT), new EventSubType(EventSubType.UPDATE)));
			}
		}
	}*/
	
	public int [] getEventInterest() {
		//if(Debug.on) Debug.println("SphereAppChannel: called aggregate getEventInterest");
		int numints=0;
		Vector supplEventInterest = new Vector();
		Enumeration attached = attachedEventDispatchers.elements();
		while(attached.hasMoreElements()) {
			EventMatcher ed = (EventMatcher) attached.nextElement();
			supplEventInterest.add(ed.getEventInterest());
		}
		Enumeration ints = supplEventInterest.elements();
		
		while(ints.hasMoreElements()) {
			int []entry = (int[]) ints.nextElement();   
			if(entry==null) continue;
			numints+=entry.length;
		}
		
		int retval[] = new int[numints];
		numints = 0;
		ints = supplEventInterest.elements();
		while(ints.hasMoreElements()) {
			int []entry = (int[]) ints.nextElement();
			if(entry == null) continue;
			for(int i = 0;i<entry.length;i++)
				retval[numints++] = entry[i];
		}
		return retval;   
	}
	
	
	/* (non-Javadoc)
	 * @see panoply.event.EventReceiver#getSupplementalEventInterest()
	 */
	public String[] getUserInterest() {
		//if(Debug.on) Debug.println("SphereAppChannel: called aggregate getSupplEventInterest");
		int numstrings=0;
		Vector supplEventInterest = new Vector();
		Enumeration attached = attachedEventDispatchers.elements();
		while(attached.hasMoreElements()) {
			EventMatcher ed = (EventMatcher) attached.nextElement();
			supplEventInterest.add(ed.getSupplementalEventInterest());
		}
		Enumeration strings = supplEventInterest.elements();
		
		while(strings.hasMoreElements()) {
			String []entry = (String[]) strings.nextElement();
			if(entry == null) continue;
			numstrings+=entry.length;
		}
		
		String retval[] = new String[numstrings];
		numstrings = 0;
		strings = supplEventInterest.elements();
		while(strings.hasMoreElements()) {
			String []entry = (String[]) strings.nextElement();
			if(entry == null) continue;
			for(int i = 0;i<entry.length;i++)
				retval[numstrings++] = entry[i];
		}
		return retval;   
	}
	
	public boolean isActive() {
		return !killed;
	}
		
	@Override
	public int getType() {
		return EventReceiver.APPLICATION;
	}
	
	 
}
