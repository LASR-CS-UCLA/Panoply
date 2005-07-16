package panoply.event;

import java.util.EnumSet;
import panoply.policy.NegotiationMessage;

public class PolicyEvent extends Event implements EventReceiver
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
    
    public void waitForResponse()
    {
        while(!receivedResponse)
        {
        }
    }

    public void queueEvent(Event event)
    {
        if(event.uid.equals(this.uid))
        {
            receivedResponse = true;
        }
    }
    
    public EnumSet<Event.EventType> getEventInterest()
    {
        //return EnumSet.of(Event.EventType.POLICY);
        return null;
    }
    
    public String[] getSupplementalEventInterest()
    {
        return null;
    }

}
