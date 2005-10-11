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
	/**
     * 
     */
    private static final long serialVersionUID = 3546366140872734264L;
    public DoormanEvent() {
        super();
        this.type.val = EventType.DOORMAN;
        
	}
    public DoormanEvent(EventSubType subtype) {
        super();
        this.type.val = EventType.DOORMAN;
        this.subType.val = subtype.val;
        
    }
}
