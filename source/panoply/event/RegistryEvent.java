/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;

/**
 * Registry events register an event receiver with a sphere.
 * 
 * @author kfe
 */
public class RegistryEvent extends Event {
	
    public RegistryEvent(EventReceiver er) {
        super();
        this.type.val = EventType.EVENT;
        this.subType.val = EventSubType.REGISTER;
        this.attachment = er;
	}
	
	public RegistryEvent(EventReceiver er, Event event) {
        super();
        this.type.val = EventType.EVENT;
        this.subType.val = EventSubType.REGISTER;
        this.attachment = er;
		this.visitedSpheres = event.visitedSpheres;
	}
    
	
    public RegistryEvent(EventMatcher er) {
        super();
        this.type.val = EventType.EVENT;
        this.subType.val = EventSubType.REGISTER;
        this.attachment = er;
    } 
}
    
