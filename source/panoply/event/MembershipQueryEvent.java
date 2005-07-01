package panoply.event;

import java.util.EnumSet;

import panoply.sphere.SphereHandle;
import panoply.utils.debug.Debug;


public class MembershipQueryEvent extends BlockingPairedEvent {
    
    //public SphereHandle[][] membershipInfo = null;
    //SphereHandle target = null;
    private boolean receivedResponse = false;
    public MembershipQueryEvent() {
        super();
        this.type = Event.EventType.MEMBERSHIP;
        this.subType = Event.EventSubType.REQUEST;
        //supplemental = uid.toString();
        //suppinterest = new String[1];
        //suppinterest[0] = uid.toString();
        eventinterest = EnumSet.of(Event.EventType.MEMBERSHIP);
        }

    public void waitForResponse() {
        while(!receivedResponse) {
            //try {
            //    Thread.sleep(500);
            //} catch (InterruptedException e) {
            //}
        }
    }

    public void queueEvent(Event event) {
        if(event.uid.equals(this.uid)) {
            receivedResponse = true;
            //membershipInfo = (SphereHandle[][]) event.attachment;
        }
    }
}
