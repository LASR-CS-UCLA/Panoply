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
public class MemberEvent extends Event {
	public enum Relation {PARENT, CHILD};
    public Relation relation;
    public MemberEvent(Relation re, SphereHandle sh) {
        this.type = Event.EventType.MEMBERSHIP; //Doorman event
	    this.subType = Event.EventSubType.UPDATE;  //incoming candidacy
        this.relation = re;
        attachment = sh;
    }
	
}
