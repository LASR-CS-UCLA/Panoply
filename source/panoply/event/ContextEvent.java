/**
 * 
 */
package panoply.event;

import panoply.sphere.SphereHandle;

/**
 * @author vrama
 *
 */
public class ContextEvent extends Event {

    /**
     * No Event subtype: indicates that the event is being advertised.
     * Anyone who is interested can read and make use of the context information.
     */
    public ContextEvent() {
        super();
        this.type = new EventType(EventType.CONTEXT);
    }

    /**
     * @param est: can be REQUEST or UPDATE (which is equivalent to response or broadcast)
     */
    public ContextEvent(EventSubType est) {
        super();
        this.type = new EventType(EventType.CONTEXT);
        this.subType = est;
    }

    /**
     * a way of subscribing for Context Events
     * @param sh: 
     */
    public ContextEvent(SphereHandle sh) {
        super();
        this.type = new EventType(EventType.CONTEXT);
        this.subType = new EventSubType(EventSubType.REQUEST);
        this.setAttachment(sh);
        paired = true;
    }
    
    public static Event generateContextResponse(ContextEvent req, ContextEvent resp) {
        if(req.getPath().size()>1) { //event made multiple hops
            req.resetVisit();
        }
            return new DirectedEvent(req,resp);
    }
}
