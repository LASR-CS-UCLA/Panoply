/*
 * Main Doorman class
 *
 */
package panoply.doorman;


import java.net.*;
import java.io.*;

import panoply.event.*;
import panoply.sphere.*;
import panoply.network.*;

/***************************************
 * Doorman
 *********
 *
 * @author kfe
 */

public class Doorman implements Runnable {
	SphereManager sm;
	Network isinet;
	protected String spherename;
	protected String sphereif;
	
	public Doorman(SphereManager spheremgr) {
	sm = spheremgr;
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
	
	}
	
	public void achievedCandidateStatus(SphereHandle sh) {
	    System.out.println("Doorman: achieved candidate status in " + sh.toString());
	    sm.queueEvent(new CandidateEvent(sh));
	}
	
	public void deliverEvent(DoormanEvent event) {
		
			
	}
	
	public String getISIgwString() {
	    return isinet.gwString();
	}
}


