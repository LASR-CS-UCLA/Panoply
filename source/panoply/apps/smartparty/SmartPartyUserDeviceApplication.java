package panoply.apps.smartparty;

import panoply.event.Event;



public class SmartPartyUserDeviceApplication extends panoply.sphere.SphereApp {
	
	/*
	 * Observe WiFi Beacons 				(VM?)
	 * Coorelate Beacons with Vouchers  	(VM?)
	 * Use valid voucher to configure network
	 * Register new membership from voucher
	 * 			-Join SM sphere using membership (should be automatic)
	 * 				-negotiate
	 * Get map from SPMA
	 * Integrate map with local map
	 * 
	 * While not in a location:
	 * 	Localize and connect to appropriate location
	 * 
	 * 	Thread1:	
	 * 		While in a location:
	 * 			Wait for SPULA query for song suggestion
	 * 			Make a suggestion
	 * 		
	 *  Thread2:
	 *  	Process MediaQuery
	 *  	If we have media, send MediaResponse
	 *  	If MediaResponse is acked, send media
	 */
	
	
	/**
	 * @param args
	 */
	public static void main(String[] args) {
		// TODO Auto-generated method stub
	}

	@Override
	public void queueEvent(Event evt) {
		// TODO Auto-generated method stub
		
	}
}
