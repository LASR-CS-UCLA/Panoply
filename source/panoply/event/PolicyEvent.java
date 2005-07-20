package panoply.event;

import java.util.EnumSet;
import panoply.policy.NegotiationMessage;

public class PolicyEvent extends Event
{
    NegotiationMessage core;
    private boolean receivedResponse = false;
    
    public PolicyEvent()
    {
        super();
        this.type = Event.EventType.POLICY;
    }
    
    public PolicyEvent(Event.EventSubType subtype)
    {
        super();
        this.type = Event.EventType.POLICY;
        this.subType = subtype;
    }
    
    public PolicyEvent(NegotiationMessage mesg)
    {
        super();
        core = mesg;
        this.type = Event.EventType.POLICY;
        // Need to reconcile subtype with message type in the near future.
        //this.subType = mesg.getType();
    }
    
    public NegotiationMessage coreMessage()
    {
        if(core == null)
            return null;
        return core;
    }
}
