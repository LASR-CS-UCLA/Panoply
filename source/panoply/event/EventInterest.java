/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;




/**

 */
public class EventInterest extends Event{
    public EventInterest(String[] keys) {
        type.val=EventType.EVENT;
        subType.val=EventSubType.REGISTER;
        this.attachment=keys;
    }
}
