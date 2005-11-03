package panoply.sphere;


import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Serializable;
import java.util.Hashtable;
import java.util.StringTokenizer;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.*;
import panoply.utils.debug.Debug;

public class SphereState extends EventReceiver implements Serializable, Runnable {

    
    Hashtable state = new Hashtable();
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
                    String key = null;
                    String val = null;
                    try {
                         key = (String) evt.attachment;
                         if(Debug.on) Debug.println("SphereState: request for " + key);
                    } catch (ClassCastException cce) { 
                        if(Debug.on) Debug.println("SphereState: request not a string key");
                        continue; //attachment not a String--
                    }
                    val = (String) state.get(key);
                    
                    if(val == null) { //return "no such state"
                        continue;
                    } else { //we found the state, return it to the requester
                        if(Debug.on) Debug.println("SphereState: Asnwering request for " + key + ":" + val);    
                        sphereMgr.queueEvent(StateEvent.generateStateResponse(evt,new String[]{key,val}));
                        continue;
                    }
                } else if(evt.getSubType().val == EventSubType.UPDATE) {
                    
                    String key = null;
                    String val = null;
                    try {
                         key = ((String []) evt.attachment)[0];
                         val = ((String []) evt.attachment)[1];
                    } catch (ClassCastException cce) { 
                        if(Debug.on) Debug.println("SphereState: update improperly formatted");
                        continue; //attachment not a String--
                    }
                    if(Debug.on) Debug.println("SphereState: updating " + key + " to " + val );
                    //TODO: check if update is allowed
                    state.put(key,val);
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
    public String[] getUserInterest() {
        return null;
    }

    
}
