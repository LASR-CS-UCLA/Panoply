/*
 */
package panoply.event;

import java.util.EnumSet;
import java.util.EventListener;

import panoply.sphere.SphereHandle;

/**
 */
public abstract class EventReceiver implements EventListener {
    
    public abstract void queueEvent(Event evt);
    public abstract int[] getEventInterest();
    public abstract String[] getSupplementalEventInterest();
    public boolean isActive() { return true; } 
    
}

