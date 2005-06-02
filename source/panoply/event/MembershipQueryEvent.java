package panoply.event;

import java.util.EnumSet;

import panoply.sphere.SphereHandle;


public class MembershipQueryEvent extends BlockingPairedEvent {
    
    SphereHandle[] membershipInfo = null;
    SphereHandle target = null;
    public MembershipQueryEvent() {
        super(EventType.MEMBERSHIP,     EnumSet.of(Event.EventType.MEMBERSHIP);
        this.subType = Event.EventSubType.REQUEST;
        }
}
