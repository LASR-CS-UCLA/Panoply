package panoply.event;

import panoply.sphere.SphereHandle;

public class MembershipQueryResponse extends PairedEvent {

    
    public MembershipQueryResponse(SphereHandle [][]relations) {
        super();
        attachment = relations;
        
        this.type = Event.EventType.MEMBERSHIP;
        this.subType = Event.EventSubType.RESPONSE;
    }
}
