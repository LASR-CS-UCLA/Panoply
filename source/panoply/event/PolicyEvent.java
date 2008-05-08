package panoply.event;


import panoply.policy.NegotiationMessage;

public class PolicyEvent extends Event
{
    /**
     * 
     */
    private static final long serialVersionUID = 3258125851903341111L;
    public NegotiationMessage core;
    private boolean receivedResponse = false;
    
    public PolicyEvent()
    {
        super();
        this.type.val = EventType.POLICY;
    }
    
    public PolicyEvent(EventSubType subtype)
    {
        super();
        this.type.val = EventType.POLICY;
        this.subType.val = subtype.val;
    }
    
    public PolicyEvent(NegotiationMessage mesg)
    {
        super();
        core = mesg;
        this.type.val = EventType.POLICY;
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
