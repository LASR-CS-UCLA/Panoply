package panoply.event;

import java.net.*;
import panoply.sphere.*;
import panoply.network.*;

/*
 * Created on Feb 13, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class CandidateEvent extends DoormanEvent {
	    InetAddress ia;
    public CandidateEvent(InetAddress addr, JoinEvent je) {
        this.type = Event.EventType.DOORMAN; //Doorman event
	    this.subType = Event.EventSubType.IN;  //incoming candidacy
        ia = addr;
        attachment = je;
    }
	
	public CandidateEvent(SphereHandle sh) {
	    this.type = Event.EventType.DOORMAN; //Doorman event
	    this.subType = Event.EventSubType.OUT;  //outgoing candidacy
        attachment = sh;
    }
}
