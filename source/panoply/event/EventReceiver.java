/*
 */
package panoply.event;

import java.util.EnumSet;

/**
 */
public interface EventReceiver {
    public void queueEvent(Event evt);
    public EnumSet<Event.EventType> getEventInterest();
    public String[] getSupplementalEventInterest();
}
