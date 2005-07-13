package panoply.event;

public class PolicyEvent extends Event
{
    public PolicyEvent()
    {
        super();
        this.type = Event.EventType.POLICY;
    }
    
    public PolicyEvent(EventReceiver er)
    {
        super();
        this.type = Event.EventType.POLICY;
        this.attachment = er;
    }
    
    public PolicyEvent(Event.EventSubType subtype)
    {
        super();
        this.type = Event.EventType.POLICY;
        this.subType = subtype;
    }
    
}
