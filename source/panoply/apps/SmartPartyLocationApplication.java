package panoply.apps;

import panoply.event.Event;
import panoply.sphere.SphereApp;

public class SmartPartyLocationApplication extends SphereApp {
	
	/*
	 * Wait for Users 
	 * If # of users > 0:
	 * 		1: ask users for song sugesstions
	 * 		Pick a suggestion S
	 * 		Check cache for availability of S
	 * 		Ask SPMA for S by sending MediaQueries to SPMA
	 * 		Wait:
	 * 			if waittimer expires, loop back to 1
	 * 		Process Media Response:
	 * 			If Response = Failed, then loop back to 1
	 * 			Send ACK back with receving info (URL of ftp source)
	 * 		Wait for file to be sent
	 * 		Verify songs:
	 * 			MP3 format
	 * 		Cache songs 
	 * 		Play media 
	 * 		Register successful activity
	 * 
	 * 
	 */
	
	public SmartPartyLocationApplication() {
		System.out.println("SPLA starting...");
	}
	
	@Override
	public void queueEvent(Event evt) {
		// TODO Auto-generated method stub
	}

	/**
	 * @param args
	 */
	public static void main(String[] args) {
		// TODO Auto-generated method stub
	}
}
