/*
 */
package panoply.event;

import java.util.EnumSet;
import java.util.EventListener;

import panoply.sphere.SphereHandle;

/**
 */
public interface EventReceiver extends EventListener {
    
    public void queueEvent(Event evt);
    public int[] getEventInterest();
    public String[] getSupplementalEventInterest();
    //public boolean isLive();
    
}

