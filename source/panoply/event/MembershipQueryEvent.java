package panoply.event;

import java.util.EnumSet;

import panoply.sphere.SphereHandle;
import panoply.utils.debug.Debug;


public class MembershipQueryEvent extends BlockingPairedEvent {
    
    SphereHandle[] membershipInfo = null;
    SphereHandle target = null;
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
            Thread.yield();
        }
    }

    public void queueEvent(Event event) {
        if(event.supplemental.equals(suppinterest[0])) {
            receivedResponse = true;
            membershipInfo = (SphereHandle[]) event.attachment;
            if(Debug.on) Debug.println("Got a response.");
        }
    }
}
