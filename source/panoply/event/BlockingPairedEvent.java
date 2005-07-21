package panoply.event;

import java.util.EnumSet;
import java.util.Random;
import java.rmi.server.*;

public class BlockingPairedEvent extends PairedEvent implements EventReceiver {
    int [] eventinterest;
    String []suppinterest;
    boolean receivedResponse = false;
    
    public BlockingPairedEvent() {
        super();
        
    }
    
    public int[] getEventInterest() {
        return eventinterest;
    }
    
    public String[] getSupplementalEventInterest() {
        return suppinterest;        
    }
    
    public void queueEvent(Event event) {
        if(event.supplemental == supplemental) receivedResponse = true;
    }

    public boolean isLive() {
        // TODO Auto-generated method stub
        return !receivedResponse;
    }
}
