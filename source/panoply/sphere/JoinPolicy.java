package panoply.sphere;

import java.util.EnumSet;

import panoply.event.*;
import panoply.event.Event.EventType;

public class JoinPolicy implements EventReceiver{
    
    public JoinPolicy() {
        
    }
    
    public EnumSet<Event.EventType> getEventInterest() {
        return EnumSet.of(EventType.EXTERNAL); 
    }
    
    public String[] getSupplementalEventInterest() {
        return null;
    }
    
    public void queueEvent(Event evt) {
        
    }
}
