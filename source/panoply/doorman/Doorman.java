/*
 * Main Doorman class
 *
 */
package panoply.doorman;

import java.net.*;
import java.util.EnumSet;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.doorman.discovery.*;
import panoply.event.*;
import panoply.sphere.*;
import panoply.network.*;
import panoply.utils.debug.*;

/*******************************************************************************
 * Doorman ********
 * 
 * @author kfe
 */

public class Doorman extends EventReceiver implements Runnable {
    SphereManager sm;

    Network isinet;

    protected String spherename;

    protected String sphereif;

    public boolean esistarted = false;
    public boolean findconnections = true;
    
    JoinManager joinmgr;

    PriorityBlockingQueue<Event> eventQueue;

    DiscoveryManager discmgr;

    ExternalSphereInterface esi = null;

    Thread dmthread;
    public SphereInterface sif;
    
    public Doorman(SphereManager spheremgr) {
        Event registryevent = new Event(); // create registry event so we get
        // our events
        eventQueue = new PriorityBlockingQueue<Event>(100); // thread safe queue
        // for events

        registryevent.setType(EventType.EVENT);
        registryevent.setSubType(EventSubType.REGISTER);
        registryevent.setAttachment(this);
        sm = spheremgr;
        sm.queueEvent(registryevent);
        spherename = sm.spherename;
        sphereif = sm.sphereif;
        sif = sm.netif; //grab a local copy of the SphereInterface
        
        // TODO: isinet might be null?? coordinate ESI/ISI
        isinet = sm.getISInet(); // Get the external SphereManager network
        // structure

        // start the discovery and advertisement managers
        discmgr = new DiscoveryManager(this);	
        // AdvertManager advertmgr = new AdvertManager(this);

        // Start the join manager so we don't have to do lots of extra crypto
        // init work.
        joinmgr = new JoinManager(this, sm);

        // TODO: this needs better management
        // if the selected network interface for the DM is bound, start the ESI
        // QUESTION: multiple ESIs?
        if (sm.netif.isBound)// && sm.netif.hasRoute() && sm.netif.routeAvailable())
            this.startESI();

        dmthread = new Thread(this);
        dmthread.start();
        sm.dmlaunched = true; // set the flag to let apps know the doorman is
        // launched

    }

    protected void startESI() {
        // start our external Sphere Interface

        esi = new ExternalSphereInterface(this, sm);
        esistarted = true;
    }

    public void rebindESI() {
        esi.rebind();
    }
    
    public void run() {
        Event evt;
        while (true) {
            
                evt = eventQueue.poll();
                if (evt == null) {

                    try {
                        synchronized(eventQueue) {
                        eventQueue.wait();  
                        }
                        } catch (InterruptedException e) {
                        if (Debug.on)
                            Debug.println("Doorman: waking up");
                        continue;
                    }
                

                continue;
            } else {
                if (evt.getTypeVal() == EventType.DOORMAN) { // DOORMAN
                    // events stop
                    // here
                    if (evt.getSubTypeVal() == EventSubType.REQUEST) {
                        if (evt instanceof JoinEvent) {
                            JoinEvent je = (JoinEvent) evt;
                            if (Debug.on)
                                Debug.println("Doorman: got join request for "
                                        + je.getNetwork());
                            try {
                                //are we connected and configured?
                                if(!(sif.hasRoute() && sif.routeAvailable())) {  
                                    discmgr.pause();
                                    //queueEvent(new ConnectivityUpdate(EventSubType.PAUSE));
                                    Debug.println("Doorman: configuring interface");
                                //configure interface

                                //Check interface class
                                //sif.getNif().
                                
                                //if wireless, config wireless settings
                                if(Debug.on) Debug.println("Doorman: setting wireless SSID to " + je.getNetwork().networkName());
                                WiFiController wf = new WiFiController(sif.getNif().getDisplayName());
                                wf.SetWiFiParameters(je.getNetwork().networkName());
                               
                                //get or set address
                                IfController ic = new IfController(sif.getNif().getDisplayName());
                                if(Debug.on) Debug.println("Doorman: starting DHCP");
                                ic.startDHCP();
                                if(!sif.hasRoute() || !sif.routeAvailable()) {
                                    Debug.println("Doorman: can't get address!");
                                    discmgr.unpause();
                                    continue;
                                    }
                                if(Debug.on) Debug.println("Doorman: DHCP succeeded");
                                }
                                discmgr.unpause();
                                //attempt to join to the specified sphere
                                Debug.println("Doorman: joining network********");

                                //TODO: refactor this into a queueEvent call to the join manager
                                joinmgr.join(new SphereHandle(je.getNetwork()));
                                
                                Debug.println("Doorman: finished join***********");
                            } catch (UnknownHostException uhe) {
                                sm.queueEvent(new DoormanEvent(
                                        new EventSubType(EventSubType.ERROR)));

                                // we can't resolve the specified
                                // sphere, generate an error
                                // TODO: include a reference to the
                                // original event
                            } catch (SocketException se) {
                                if(Debug.on) Debug.println("Doorman: network exception, resetting network");
                                //network is down, attempt to fix
                                
                                //resubmit event
                            }
                            Debug.println("Doorman: finished join***********");
                            if(Debug.on) Debug.println("Doorman: continuing");
                            continue;
                        }
                        continue;
                    } else if (evt.getSubTypeVal() == EventSubType.DISCOVERY) {
                        if (evt instanceof DiscoveryControl) {
                            if(Debug.on) Debug.println("Got DISCOVERY event of type " + (EventSubType) evt.getAttachment());
                            if (((EventSubType) evt.attachment).val == EventSubType.STOP)
                                discmgr.stop();
                            else if (((EventSubType) evt.attachment).val == EventSubType.START)
                                discmgr.start();
                        }

                        continue;
                    }
                    continue; // DOORMAN event stop at DOORMAN, do not
                    // propagate
                }
                sm.queueEvent(evt); // pass the event up
            }
        }
    }

    public void discoveredSphere(SphereHandle handle) {
        // we found a sphere
    }

    public void acquiredCandidate(InetAddress ia, JoinEvent je) {
        // alert the sphere manager that we have a new candidate
    	CandidateEvent ce = new CandidateEvent(ia, je);
        if(Debug.on)
            Debug.println("Doorman: Candidate Event producer is " + ce.eventproducer);
    	ce.eventproducer = new SphereID(Sphere.getSpherename());
        if(Debug.on)
            Debug.println("Doorman: Candidate Event producer is " + ce.eventproducer);
        sm.queueEvent(ce);
    }

    public void achievedCandidateStatus(SphereHandle sh, JoinEvent response) {
        sm.queueEvent(new CandidateEvent(sh));
    }

    public  void queueEvent(Event evt) {
        synchronized(eventQueue) {
        eventQueue.offer(evt);
        eventQueue.notifyAll();
        }
        
    }

    public int[] getEventInterest() {
        // TODO Auto-generated method stub
        return new int[] {EventType.DOORMAN};
    }

    /*
     * (non-Javadoc)
     * 
     * @see panoply.event.EventReceiver#getSupplementalEventInterest()
     */
    public String[] getSupplementalEventInterest() {
        // TODO Auto-generated method stub
        return null;
    }

    public String getISIgwString() {
        return isinet.gwString();
    }

    public boolean isLive() {
        // local components will return true
        return true;
    }
}
