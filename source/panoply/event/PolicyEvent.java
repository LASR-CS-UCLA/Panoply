package panoply.event;

public class PolicyEvent extends Event
{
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
    
}
