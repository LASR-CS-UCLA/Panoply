package panoply.event;

import java.util.EnumSet;

public class BlockingPairedEvent extends Event implements EventReceiver {
    EnumSet<Event.EventType> eventinterest;
    String []supplemental;
     
    public BlockingPairedEvent(EnumSet<Event.EventType> eventinterest, String []supplemental) {
        this.eventinterest = eventinterest;
        this.supplemental = supplemental;
    }
    
    public EnumSet<Event.EventType> getEventInterest() {
        return eventinterest;
    }
    
    public String[] getSupplementalEventInterest() {
        return supplemental;        
    }
    
    public void queueEvent(Event event) {
        
    }
}
