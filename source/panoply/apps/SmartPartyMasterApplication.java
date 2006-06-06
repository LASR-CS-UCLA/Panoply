package panoply.apps;

import panoply.event.Event;
import panoply.sphere.SphereApp;

public class SmartPartyMasterApplication extends SphereApp {

	/*
	 * Find specified Location spheres, launch new instances
	 * 	of SPULA in each sphere
	 * 
	 * Wait for incoming users
	 * 		-negotiate
	 * 		-provide map
	 * 		-maintain cxn
	 * 
	 * Fair queuing of MediaResponses? How to handle?
	 * 
	 * 
	 */
	
	public SmartPartyMasterApplication() {
		
		
	}
	
	@Override
	public void queueEvent(Event evt) {
		// TODO Auto-generated method stub
		
	}
	
	public static void main(String args[]) {
		
	}
}
