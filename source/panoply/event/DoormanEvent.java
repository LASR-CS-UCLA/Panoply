/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class DoormanEvent extends Event {
	public DoormanEvent() {
        super();
        this.type = Event.EventType.DOORMAN;
        
	}
    public DoormanEvent(Event.EventSubType subtype) {
        super();
        this.type = Event.EventType.DOORMAN;
        this.subType = subtype;
        
    }
}
