package panoply.event;

import java.util.EnumSet;
import java.util.Random;
import java.rmi.server.*;

public class BlockingPairedEvent extends PairedEvent implements EventReceiver {
    EnumSet<Event.EventType> eventinterest;
    String []suppinterest;
    
    
    public BlockingPairedEvent() {
        super();
        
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
