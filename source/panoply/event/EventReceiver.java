/*
 */
package panoply.event;


import java.util.EventListener;


/**
 */
public abstract class EventReceiver implements EventListener {
    
    public abstract void queueEvent(Event evt);
    public abstract int[] getEventInterest();
    public abstract String[] getSupplementalEventInterest();
    public boolean isActive() { return true; } 
    
}

