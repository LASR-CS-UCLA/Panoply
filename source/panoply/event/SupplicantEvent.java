/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;

import java.net.InetAddress;

import panoply.sphere.SphereHandle;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class SupplicantEvent extends DoormanEvent {

	
    public SupplicantEvent() {
        
    }
    public SupplicantEvent(InetAddress addr) {
        this.type = Event.EventType.DOORMAN; //Doorman event
	    this.subType = Event.EventSubType.IN;  //incoming candidacy
    }
	
	public SupplicantEvent(SphereHandle sh) {
	    this.type = Event.EventType.DOORMAN; //Doorman event
	    this.subType = Event.EventSubType.OUT;  //outgoing candidacy
	}
}

