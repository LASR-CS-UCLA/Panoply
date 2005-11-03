package panoply.event;

import java.net.*;
import panoply.sphere.*;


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
	    /**
	 * 
	 */
	private static final long serialVersionUID = 3258411750645905465L;
		InetAddress ia;
    public CandidateEvent(InetAddress addr, JoinEvent je) {
        super();    // Added by RAMA
        this.type = new EventType(EventType.DOORMAN); //Doorman event
	    this.subType = new EventSubType(EventSubType.IN);  //incoming candidacy
        ia = addr;
        attachment = je;
    }
	
	public CandidateEvent(SphereHandle sh) {
        super();    // Added by RAMA
	    this.type = new EventType(EventType.DOORMAN); //Doorman event
	    this.subType = new EventSubType(EventSubType.OUT);  //outgoing candidacy
        attachment = sh;
    }
}
