/*
 */
package panoply.event;

import java.util.EnumSet;
import java.util.EventListener;

import panoply.sphere.SphereHandle;

/**
 */
public interface EventReceiver extends EventListener {
    public SphereHandle getSphereHandle();
    public void queueEvent(Event evt);
    public EnumSet<Event.EventType> getEventInterest();
    public String[] getSupplementalEventInterest();
}
