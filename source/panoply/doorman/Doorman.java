/*
 * Created on Nov 18, 2004
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.doorman;


import java.net.*;
import java.io.*;

import panoply.event.*;
import panoply.sphere.*;

/***************************************
 * Doorman
 *********
 *
 * @author kfe
 */
public class Doorman implements Runnable {
	SphereManager sm;
	
	public Doorman(SphereManager spheremgr) {
		sm = spheremgr;
	ExternalSphereInterface esi = new ExternalSphereInterface(this);
	//DiscoveryManager discmgr = new DiscoveryManager();
	//AdvertManager advertmgr = new AdvertManager();
	JoinManager joinmgr = new JoinManager();
	
	
	//connect to local sphere manager
	}	

	public static void main(String args[]) {
		Doorman doorman = new Doorman(null);
		Thread t = new Thread(doorman);
		t.start();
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
	
	
	public void deliverEvent(DoormanEvent event) {
		
			
	}
	
}


