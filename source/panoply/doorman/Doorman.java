/*
 * Main Doorman class
 *
 */
package panoply.doorman;


import java.net.*;
import java.util.EnumSet;

import panoply.event.*;
import panoply.sphere.*;
import panoply.network.*;

/***************************************
 * Doorman
 *********
 *
 * @author kfe
 */

public class Doorman implements Runnable, EventReceiver {
	SphereManager sm;
	Network isinet;
	protected String spherename;
	protected String sphereif;
	
	public Doorman(SphereManager spheremgr) {
    Event registryevent = new Event(); //create registry event so we get our events
    registryevent.type = Event.EventType.EVENT;
    registryevent.subType = Event.EventSubType.REGISTER;
    registryevent.attachment = this;
	sm = spheremgr;
	sm.queueEvent(registryevent);
	spherename = sm.spherename;
	sphereif = sm.sphereif;
	
	isinet = sm.getISInet(); //Get the external SphereManager network structure
	//start our external Sphere Interface
	ExternalSphereInterface esi = new ExternalSphereInterface(this);

	//start the discovery and advertisement managers
	//DiscoveryManager discmgr = new DiscoveryManager();
	//AdvertManager advertmgr = new AdvertManager();

	//Start the join manager so we don't have to do lots of extra crypto init work.
	JoinManager joinmgr = new JoinManager(this);
	}	

	
	public void run() {
		//Event handler
	}
	
	public void discoveredSphere(SphereHandle handle) {
		//we found a sphere
	}
	
	public void acquiredCandidate(InetAddress ia) { 
		//alert the sphere manager that we have a new candidate	
	    sm.queueEvent(new CandidateEvent(ia));
	}
	
	public void achievedCandidateStatus(SphereHandle sh) {
	    System.out.println("Doorman: achieved candidate status in " + sh.toString());
	    sm.queueEvent(new CandidateEvent(sh));
	}
	
	public void deliverEvent(DoormanEvent event) {
		
			
	}
	
	public void queueEvent(Event evt) {
        System.out.println("Doorman received an event");

    }

    public EnumSet<Event.EventType> getEventInterest() {
        // TODO Auto-generated method stub
        return EnumSet.of(Event.EventType.DOORMAN);
    }

    /* (non-Javadoc)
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


