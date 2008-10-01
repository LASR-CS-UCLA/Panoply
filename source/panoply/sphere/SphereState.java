package panoply.sphere;


import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Serializable;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.StringTokenizer;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.event.*;
import panoply.utils.debug.Debug;

public class SphereState extends EventReceiver implements Serializable, Runnable {

    
    Hashtable state = new Hashtable();
	Hashtable namespaces = new Hashtable();
	
	static final boolean policyFilter = false;      //RAMA -- Flag indicating whether or not events ought to be filtered through the policy engine.
    Hashtable spherecachestatus = new Hashtable();  //RAMA -- Maps sphereID to true or false, depending on whether pre-cached content has been send to that sphere.
    SphereManager sphereMgr;
    Sphere localSphere;
    int[] eventinterest = new int[] { EventType.STATE }; 
    Thread t;
    PriorityBlockingQueue eventQueue;
    boolean killed = false;
    
    PriorityBlockingQueue filterQueue;
    static final String ModuleName = "SphereState";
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
                evt = (Event) filterQueue.poll();
                if(evt == null)
                { //nothing in the queue
                    try {
                        synchronized(filterQueue) {
                            if(filterQueue.peek() == null)
                                filterQueue.wait();
                        }
                    } catch (InterruptedException e) {e.printStackTrace();} 
                    continue; 
                } else
                {
                    if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventPolled(null, evt, this);
                    
                    SphereID appsid = sphereMgr.sid;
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
                        if(Debug.on) Debug.println(ModuleName,Debug.WARNING,"Sending event from " + evt.eventproducer + " to policy for eval " + evt);
                        PolicyEvent pe = new PolicyEvent(new EventSubType(EventSubType.QUERY));
                        Vector pq = new Vector(2,0);
                        pq.addElement(appsid);
                        pq.addElement(evt);
                        pe.setAttachment(pq);
                        
                        // Add something here to force it to wait for approval.
                        try{
                            boolean sentQuery = false;
                            while(true)
                            {
                                synchronized(sphereMgr.policymanager.evtPermit)
                                {
                                    if(!sentQuery) {
                                        sphereMgr.policymanager.queueEvent(pe);
                                        sentQuery = true;
                                    }
                                    if(Debug.on) Debug.println("SphereState",Debug.WARNING,"Waiting for policy evaluation");
                                    sphereMgr.policymanager.evtPermit.wait();
                                    
                                    approve = sphereMgr.policymanager.evtPermit.get(appsid);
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
                        continue;
                    }
                    else
                    {
                        if(Debug.on) Debug.print(ModuleName, Debug.INFO, "Policy permitted sending event to app " + appsid);
                        queueLocalEvent(evt);
                    }
                }
            }
        }
    }
    qSAC qthread;

    
    public SphereState(SphereManager sm, Sphere sphere) {
        super();
        sphereMgr = sm;
        localSphere = sphere;
        eventQueue = new PriorityBlockingQueue();
        if(Debug.on) Debug.println("SphereState: Starting");

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				sm,			// creatorObject
				sm			// unknown conditionEvent
				);
		
        sphereMgr.queueEvent(new RegistryEvent(this));
        
        if(policyFilter)
        {
            // Filter out events before reaching the state manager
            filterQueue = new PriorityBlockingQueue();
            qthread = new qSAC("SphereState Filter");
            qthread.start();
        }
        else
            filterQueue = eventQueue;
        
        t = new Thread(this,"SphereState");
        t.start();
        
    }
    
	public void put(Object key, Object val) {
		synchronized(state) {
			state.put(key,val);
		}
	}
	
	public Object get(String key) {
		if(state.containsKey(key)) 
			return state.get(key);
		else return null;
	}
	
    public void run() {
        if(Debug.on) Debug.println("SphereState",Debug.INFO,"running");
        Event evt;
        //inject local info
        String sphereClass = SpherePrefs.getProperty("SphereType","undefined");
        if(Debug.on) Debug.println("SphereState",Debug.INFO,"setting SphereType to " + sphereClass);
		synchronized(state) {
		state.put("SphereType",sphereClass);
        if(Debug.on) Debug.println("SphereState",Debug.INFO,"setting SphereName to " + localSphere.spherename);
        state.put("SphereName",localSphere.spherename);
		
        String statevars = SpherePrefs.getProperty("SphereState", "");
        if(statevars.length() > 0) { //we have defined state variables
            StringTokenizer st = new StringTokenizer(statevars,",;");
            while(st.hasMoreTokens()) {
				String key = st.nextToken().trim();
				String val = st.nextToken().trim();
				if(Debug.on) Debug.println("SphereState", Debug.INFO, "inserting " + key +","+val);
                state.put(key,val);
            }
        }
        String statevarfiles = SpherePrefs.getProperty("SphereStateFiles", "");
        
        if(statevarfiles.length() > 0) { //we have defined state variables
            //System.out.println("Parsing Sphere State Files");
            StringTokenizer st = new StringTokenizer(statevarfiles,",;");
            while(st.hasMoreTokens()) {
                
                String key = st.nextToken();
                String filename = st.nextToken();
              //  System.out.println("Parsing Sphere State File " + filename + " for key " + key );
                BufferedReader br;
                try {

                br = new BufferedReader(new InputStreamReader(new FileInputStream(new File(filename))));
                } catch (FileNotFoundException fnfe) {
                    System.err.println("Can't open " + filename + " for reading.");
                    continue;
                }
                StringBuffer sb = new StringBuffer();
                try {
                    while(br.ready()) { 
                        sb.append(br.readLine()); 
                        }
                } catch (IOException ie) { ie.printStackTrace(); }    
                int nsindex = key.indexOf(':');
				if(nsindex >=0) {
					String nsname = key.substring(0,nsindex);
					String newkey = key.substring(nsindex+1,key.length());
					if(Debug.on) Debug.println("SphereState",Debug.INFO,"inserting " + newkey + " into ns " + nsname);
					Hashtable ns = (Hashtable) namespaces.get(nsname);
					if(ns==null) {
						if(Debug.on) Debug.println("SphereState",Debug.INFO,"ns doesn't exist, creating");
						ns = new Hashtable();
						ns.put(newkey,sb.toString().trim());
						namespaces.put(nsname,ns);
					} else ns.put(newkey,sb.toString().trim());
				} else
				state.put(key, sb.toString().trim());
            	}
			}
        }
        while(!killed) {    
                evt = (Event) eventQueue.poll();
                if (evt == null) {
                    try {
                        synchronized(eventQueue) {
                            if(eventQueue.peek() == null)
                                eventQueue.wait();  
                            }
                        } catch (InterruptedException e) {
                            if (Debug.on) Debug.println("SphereState",Debug.INFO,"waking up");
                            continue;
                        }
                } else if(evt.getSubType().val == EventSubType.REQUEST) {
                    StateEvent se = (StateEvent) evt;
					String key = null;
                    String val = null;
					String ns = null;
                    try {
						if(se.usesNamespace()) {
							String []params = (String[]) evt.attachment;
							key = params[0];
							ns = params[1];
							if(Debug.on) Debug.println("SphereState",Debug.INFO,"using NS " + ns);
						} else
						key = (String) evt.attachment;
                         if(Debug.on) Debug.println("SphereState",Debug.INFO,"request for " + key);
                    } catch (ClassCastException cce) { 
                        if(Debug.on) Debug.println("SphereState",Debug.INFO," request not a string key");
                        continue; //attachment not a String--
                    }
					if(ns==null)
						val = (String) state.get(key);
					else {
						
						Hashtable nshash = (Hashtable) namespaces.get(ns);
						if(nshash==null) if(Debug.on) Debug.println("SphereState",Debug.INFO,"request specified NS but none exists");
						if(nshash!=null) {
							if(!key.equals("*"))
								val = (String) nshash.get(key);
							else {
								Enumeration allkeys = nshash.keys();
								if(Debug.on) Debug.println("SphereState",Debug.INFO, ns + " has " + nshash.size() + " keys");
								String []avpairs = new String[2*nshash.size()];
								int ctr = 0;
								while(allkeys.hasMoreElements()) {
									avpairs[ctr] = (String) allkeys.nextElement();
									avpairs[ctr+1] = (String) nshash.get(avpairs[ctr]);
									//System.out.println("SphereState: storing " + avpairs[ctr]+","+avpairs[ctr+1]);
									ctr+=2;
								}
								sphereMgr.queueEvent(StateEvent.generateStateResponse(evt,avpairs));
                                if(!(evt.eventproducer.toString()).equals(sphereMgr.sid.toString()))
                                    checkCacheAndSend(evt);
								continue;
							}
						}
						
					}
                    if(val == null) { //return "no such state"
			            if(Debug.on) Debug.println("SphereState",Debug.INFO,"no value found");
						//continue;
                    } else { //we found the state, return it to the requester
						if(Debug.on) Debug.println("SphereState",Debug.INFO,"Queuing response " + val);
                        sphereMgr.queueEvent(StateEvent.generateStateResponse(evt,new String[]{key,val}));
                        //continue;
                    }
                    if(!(evt.eventproducer.toString()).equals(sphereMgr.sid.toString()))
                        checkCacheAndSend(evt);
                    continue;
                } else if(evt.getSubType().val == EventSubType.UPDATE) {
                    
                    String key = null;
                    String val = null;
					String []params;
					try {
						 params = (String []) evt.attachment; 
                         key = params[0];
                         val = params[1];
                    } catch (ClassCastException cce) { 
                        if(Debug.on) Debug.println("SphereState",Debug.WARNING," update improperly formatted");
                        continue; //attachment not a String--
                    }
                    if(Debug.on) Debug.println("SphereState",Debug.INFO,"updating " + key + " to " + val );
                    //TODO: check if update is allowed
					if(params.length>2) { //we have a specified variable NS
						Hashtable ns = (Hashtable) namespaces.get(params[2]); //lookup the namespace
						if(ns == null) { //if it doesn't exist, create it
							if(Debug.on) Debug.println("SphereState",Debug.INFO,"namespace " + params[2] + " does not exist, creating" );;
							ns = new Hashtable();
				
							ns.put(key,val);
							synchronized(namespaces) {
								namespaces.put(params[2],ns);
							}
						}
						else {
							synchronized(ns) {
							ns.put(key,val); //put the key into the namespace
							}
						}
					} else {
						synchronized(state) {
							state.put(key,val); //no namespace, put into sphere state
						}
					}
                }
        } //killed
        if(policyFilter)
        {
            qthread.running = false;
            synchronized(filterQueue) {
                filterQueue.notifyAll();
            }
        }
    }

    private void checkCacheAndSend(Event evt)
    {
        Object stat = spherecachestatus.get(evt.eventproducer.toString());
        if(Debug.on) Debug.println("SphereState",Debug.INFO,"Cache status: " + evt.eventproducer + " ; " + stat);
        if(stat == null || (stat.toString()).equals("false"))
        {
            String cacstat = SpherePrefs.getProperty("PreCacheFiles");
            if(Debug.on) Debug.println("SphereState",Debug.INFO,"Cache String property value = " + cacstat);
            if(cacstat != null)
            {
                Vector vat = new Vector(0,1);
                vat.addElement(evt.eventproducer);
                StringTokenizer cst = new StringTokenizer(cacstat,",");
                while(cst.hasMoreTokens())
                {
                    String ckey = cst.nextToken();
                    int cindex = ckey.indexOf(':');
                    String[] capairs = new String[2];
                    StateEvent cresp = null;
                    StateEvent creq = null;
                    if(cindex >= 0)
                    {
                        String cns = ckey.substring(0,cindex);
                        String cnkey = ckey.substring(cindex+1,ckey.length());
                        Hashtable chns = (Hashtable) namespaces.get(cns);
                        capairs[0] = cnkey;
                        capairs[1] = (String) chns.get(cnkey);
                        cresp = new StateEvent(cnkey,cns);
                        creq = new StateEvent(cnkey,cns);
                    }
                    else
                    {
                        capairs[0] = ckey;
                        capairs[1] = (String) state.get(ckey);
                        cresp = new StateEvent(ckey);
                        creq = new StateEvent(ckey,null);
                    }
                    StateEvent sc = new StateEvent(cresp,capairs);
                    Vector epair = new Vector(2,0);
                    epair.addElement(sc);
                    creq.eventproducer = evt.eventproducer;
                    epair.addElement(creq);
                    vat.addElement(epair);
                }
                if(vat.size() > 1)
                {
                    CacheEvent ce = new CacheEvent(vat);
                    ce.setSubType(EventSubType.RESPONSE);
                    sphereMgr.queueEvent(new DirectedEvent(evt,ce));
                    spherecachestatus.put(evt.eventproducer.toString(),"true");
                }
            }
        }
    }
    
    public void queueLocalEvent(Event evt) {
        logEventQueued(evt);        // logging trace for analyzer
        synchronized(eventQueue) {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
        }
    }
    
    public void queueEvent(Event evt) {
		logEventQueued(evt);		// logging trace for analyzer
        synchronized(filterQueue) {
            filterQueue.offer(evt);
            filterQueue.notifyAll();
        }
    }

    @Override
    public int[] getEventInterest() {
        return eventinterest;
    }
    

    @Override
    public String[] getUserInterest() {
        return null;
    }

    
}
