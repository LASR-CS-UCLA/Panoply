package panoply.event;

import java.util.EnumSet;
import java.util.Random;
import java.rmi.server.*;

public class BlockingPairedEvent extends Event implements EventReceiver {
    EnumSet<Event.EventType> eventinterest;
    UID uid;
    String []suppinterest;
    
    
    
    public BlockingPairedEvent(Event.EventType etype, String supplemental, EnumSet<Event.EventType> eventinterest, String[]suppinterest) {
        super(etype, supplemental);
        this.eventinterest = eventinterest;
        this.suppinterest = suppinterest; 
        uid = new UID();
    }
    
    public EnumSet<Event.EventType> getEventInterest() {
        return eventinterest;
    }
    
    public String[] getSupplementalEventInterest() {
        return suppinterest;        
    }
    
    public void queueEvent(Event event) {
        
    }
}
