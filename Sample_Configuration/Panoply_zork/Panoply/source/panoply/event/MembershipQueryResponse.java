package panoply.event;

import panoply.sphere.SphereHandle;

public class MembershipQueryResponse extends PairedEvent {

    
    public MembershipQueryResponse(SphereHandle [][]relations) {
        super();
        attachment = relations;
        
        this.type.val = EventType.MEMBERSHIP;
        this.subType.val = EventSubType.RESPONSE;
    }
}
