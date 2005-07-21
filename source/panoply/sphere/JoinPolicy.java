package panoply.sphere;

import java.util.EnumSet;

import panoply.event.*;
import panoply.event.EventType;

public class JoinPolicy implements EventReceiver{
    
    public JoinPolicy() {
        
    }
    
    public int [] getEventInterest() {
        return new int[] {EventType.EXTERNAL}; 
    }
    
    public String[] getSupplementalEventInterest() {
        return null;
    }
    
    public void queueEvent(Event evt) {
        
    }
}
