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

import panoply.event.*;
import panoply.utils.debug.Debug;

public class SphereState extends EventReceiver implements Serializable, Runnable {

    
    Hashtable state = new Hashtable();
	Hashtable namespaces = new Hashtable();
    Hashtable spherecachestatus = new Hashtable();  //RAMA -- maps sphereID to true or false, depending on whether 
                                                    //pre-cached content has been send to that sphere.
    SphereManager sphereMgr;
    Sphere localSphere;
    int[] eventinterest = new int[] { EventType.STATE }; 
    Thread t;
    PriorityBlockingQueue eventQueue;
    boolean killed = false;
    
    
    public SphereState(SphereManager sm, Sphere sphere) {
        super();
        sphereMgr = sm;
        localSphere = sphere;
        eventQueue = new PriorityBlockingQueue();
        if(Debug.on) Debug.println("SphereState: Starting");
        sphereMgr.queueEvent(new RegistryEvent(this));
        t = new Thread(this);
        t.start();
        
    }
    
    public void run() {
        if(Debug.on) Debug.println("SphereState: running");
        Event evt;
        //inject local info
        String sphereClass = SpherePrefs.getProperty("SphereClass","undefined");
        if(Debug.on) Debug.println("SphereState: setting SphereClass to " + sphereClass);
        state.put("SphereClass",sphereClass);
        if(Debug.on) Debug.println("SphereState: setting SphereName to " + localSphere.spherename);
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
            System.out.println("Parsing Sphere State Files");
            StringTokenizer st = new StringTokenizer(statevarfiles,",;");
            while(st.hasMoreTokens()) {
                
                String key = st.nextToken();
                String filename = st.nextToken();
                System.out.println("Parsing Sphere State File " + filename + " for key " + key );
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
					if(Debug.on) Debug.println("SphereState: inserting " + newkey + " into ns " + nsname);
					Hashtable ns = (Hashtable) namespaces.get(nsname);
					if(ns==null) {
						if(Debug.on) Debug.println("SphereState: ns doesn't exist, creating");
						ns = new Hashtable();
						ns.put(newkey,sb.toString().trim());
						namespaces.put(nsname,ns);
					} else ns.put(newkey,sb.toString().trim());
				} else
				state.put(key, sb.toString().trim());
            }
        }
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
							if(Debug.on) Debug.println("SphereState: using NS " + ns);
						} else
						key = (String) evt.attachment;
                         if(Debug.on) Debug.println("SphereState: request for " + key);
                    } catch (ClassCastException cce) { 
                        if(Debug.on) Debug.println("SphereState: request not a string key");
                        continue; //attachment not a String--
                    }
					if(ns==null)
						val = (String) state.get(key);
					else {
						
						Hashtable nshash = (Hashtable) namespaces.get(ns);
						if(nshash==null) if(Debug.on) Debug.println("SphereState: request specified NS but none exists");
						if(nshash!=null) {
							if(!key.equals("*"))
								val = (String) nshash.get(key);
							else {
								Enumeration allkeys = nshash.keys();
								if(Debug.on) Debug.println("Sphere namespace: " + ns + " has " + nshash.size() + " keys");
								String []avpairs = new String[2*nshash.size()];
								int ctr = 0;
								while(allkeys.hasMoreElements()) {
									avpairs[ctr] = (String) allkeys.nextElement();
									avpairs[ctr+1] = (String) nshash.get(avpairs[ctr]);
									System.out.println("SphereState: storing " + avpairs[ctr]+","+avpairs[ctr+1]);
									ctr+=2;
								}
								sphereMgr.queueEvent(StateEvent.generateStateResponse(evt,avpairs));
                                checkCacheAndSend(evt);
                                /*Object stat = spherecachestatus.get(evt.eventproducer.toString());
                                //if(Debug.on) Debug.println("SphereState: Cache status: " + evt.eventproducer + " ; " + stat);
                                if(stat == null || (stat.toString()).equals("false"))
                                {
                                    String cacstat = SpherePrefs.getProperty("PreCacheFiles");
                                    //if(Debug.on) Debug.println("SphereState: Cache String property value = " + cacstat);
                                    if(cacstat != null)
                                    {
                                        String[] capairs = new String[2];
                                        StateEvent cresp;
                                        StringTokenizer cst = new StringTokenizer(cacstat,",");
                                        String ckey = cst.nextToken();
                                        int cindex = ckey.indexOf(':');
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
                                        Vector vat = new Vector(0,1);
                                        vat.addElement(evt.eventproducer);
                                        vat.addElement(sc);
                                        creq.eventproducer = evt.eventproducer;
                                        vat.addElement(creq);
                                        CacheEvent ce = new CacheEvent(vat);
                                        ce.setSubType(EventSubType.RESPONSE);
                                        sphereMgr.queueEvent(new DirectedEvent(evt,ce));
                                        spherecachestatus.put(evt.eventproducer.toString(),"true");
                                    }
                                }*/
								continue;
							}
						}
						
					}
                    if(val == null) { //return "no such state"
						//continue;
                    } else { //we found the state, return it to the requester
                        sphereMgr.queueEvent(StateEvent.generateStateResponse(evt,new String[]{key,val}));
                        //continue;
                    }
                    checkCacheAndSend(evt);
                    /*Object stat = spherecachestatus.get(evt.eventproducer.toString());
                    //if(Debug.on) Debug.println("SphereState: Cache status: " + evt.eventproducer + " ; " + stat);
                    if(stat == null || (stat.toString()).equals("false"))
                    {
                        String cacstat = SpherePrefs.getProperty("PreCacheFiles");
                        //if(Debug.on) Debug.println("SphereState: Cache String property value = " + cacstat);
                        if(cacstat != null)
                        {
                            String[] capairs = new String[2];
                            StateEvent cresp;
                            StringTokenizer cst = new StringTokenizer(cacstat,",");
                            String ckey = cst.nextToken();
                            int cindex = ckey.indexOf(':');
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
                            Vector vat = new Vector(0,1);
                            vat.addElement(evt.eventproducer);
                            vat.addElement(sc);
                            creq.eventproducer = evt.eventproducer;
                            vat.addElement(creq);
                            CacheEvent ce = new CacheEvent(vat);
                            ce.setSubType(EventSubType.RESPONSE);
                            sphereMgr.queueEvent(new DirectedEvent(evt,ce));
                            spherecachestatus.put(evt.eventproducer.toString(),"true");
                        }
                    }*/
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
                        if(Debug.on) Debug.println("SphereState: update improperly formatted");
                        continue; //attachment not a String--
                    }
                    if(Debug.on) Debug.println("SphereState: updating " + key + " to " + val );
                    //TODO: check if update is allowed
					if(params.length>2) { //we have a specified variable NS
						Hashtable ns = (Hashtable) namespaces.get(params[2]); //lookup the namespace
						if(ns == null) { //if it doesn't exist, create it
							if(Debug.on) Debug.println("SphereState: namespace " + params[2] + " does not exist, creating" );;
							ns = new Hashtable();
							ns.put(key,val);
							namespaces.put(params[2],ns);
						}
						else ns.put(key,val); //put the key into the namespace
					} else state.put(key,val); //no namespace, put into sphere state
                }
        } //killed
    }

    private void checkCacheAndSend(Event evt)
    {
        Object stat = spherecachestatus.get(evt.eventproducer.toString());
        //if(Debug.on) Debug.println("SphereState: Cache status: " + evt.eventproducer + " ; " + stat);
        if(stat == null || (stat.toString()).equals("false"))
        {
            String cacstat = SpherePrefs.getProperty("PreCacheFiles");
            //if(Debug.on) Debug.println("SphereState: Cache String property value = " + cacstat);
            if(cacstat != null)
            {
                String[] capairs = new String[2];
                StateEvent cresp;
                StringTokenizer cst = new StringTokenizer(cacstat,",");
                String ckey = cst.nextToken();
                int cindex = ckey.indexOf(':');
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
                Vector vat = new Vector(0,1);
                vat.addElement(evt.eventproducer);
                vat.addElement(sc);
                creq.eventproducer = evt.eventproducer;
                vat.addElement(creq);
                CacheEvent ce = new CacheEvent(vat);
                ce.setSubType(EventSubType.RESPONSE);
                sphereMgr.queueEvent(new DirectedEvent(evt,ce));
                spherecachestatus.put(evt.eventproducer.toString(),"true");
            }
        }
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
    public String[] getUserInterest() {
        return null;
    }

    
}
