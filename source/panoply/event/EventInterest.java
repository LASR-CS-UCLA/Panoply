/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;

import java.io.Serializable;


/**

 */
public class EventInterest extends Event{
    public EventInterest(Object attachment) {
        type=Event.EventType.EVENT;
        subType=Event.EventSubType.REGISTER;
        this.attachment=attachment;
    }
}
