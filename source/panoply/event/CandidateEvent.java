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
	public enum CandidateType { INCOMING, OUTGOING };
	
    public CandidateEvent(InetAddress addr) {
	}
	
	public CandidateEvent(SphereHandle sh) {
	}
}
