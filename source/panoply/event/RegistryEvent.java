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
public class RegistryEvent extends Event {
	public RegistryEvent(EventReceiver er) {
        super();
        this.type = Event.EventType.EVENT;
        this.subType = Event.EventSubType.REGISTER;
        this.attachment = er;
	}
        
        }
    
