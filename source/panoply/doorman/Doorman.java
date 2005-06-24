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

public class Doorman implements Runnable, EventReceiver {
    SphereManager sm;

    Network isinet;

    protected String spherename;

    protected String sphereif;

    public boolean esistarted = false;

    JoinManager joinmgr;

    PriorityBlockingQueue<Event> eventQueue;

    DiscoveryManager discmgr;

    ExternalSphereInterface esi = null;

    Thread dmthread;

    public Doorman(SphereManager spheremgr) {
        Event registryevent = new Event(); // create registry event so we get
        // our events
        eventQueue = new PriorityBlockingQueue<Event>(100); // thread safe queue
        // for events

        registryevent.setType(Event.EventType.EVENT);
        registryevent.setSubType(Event.EventSubType.REGISTER);
        registryevent.setAttachment(this);
        sm = spheremgr;
        sm.queueEvent(registryevent);
        spherename = sm.spherename;
        sphereif = sm.sphereif;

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
        if (sm.netif.isBound)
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

    public void run() {
        Event evt;
        while (true) {
            
                evt = eventQueue.poll();
                if (evt == null) {

                    try {
                        synchronized(eventQueue) {
                        eventQueue.wait();  //Thread.sleep(15000);
                        }
                        } catch (InterruptedException e) {
                        if (Debug.on)
                            Debug.println("Doorman: waking up");
                        continue;
                    }
                

                continue;
            } else {
                if (evt.getType() == Event.EventType.DOORMAN) { // DOORMAN
                    // events stop
                    // here
                    if (evt.getSubType() == Event.EventSubType.REQUEST) {
                        if (evt instanceof JoinEvent) {
                            JoinEvent je = (JoinEvent) evt;
                            if (Debug.on)
                                Debug.println("Doorman: got join request for "
                                        + je.getNetwork());
                            try {
                                joinmgr.join(new SphereHandle(je.getNetwork()));
                            } catch (UnknownHostException uhe) {
                                sm.queueEvent(new DoormanEvent(
                                        Event.EventSubType.ERROR));

                                // we can't resolve the specified
                                // sphere, generate an error
                                // TODO: include a reference to the
                                // original event
                            }
                            continue;
                        }
                        continue;
                    } else if (evt.getSubType() == Event.EventSubType.DISCOVERY) {
                        if (evt instanceof DiscoveryControl) {
                            if (evt.getAttachment() == Event.EventSubType.STOP)
                                discmgr.stop();
                            else if (evt.getAttachment() == Event.EventSubType.START)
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
        sm.queueEvent(new CandidateEvent(ia, je));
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

    public EnumSet<Event.EventType> getEventInterest() {
        // TODO Auto-generated method stub
        return EnumSet.of(Event.EventType.DOORMAN);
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
}
