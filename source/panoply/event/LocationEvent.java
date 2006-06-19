package panoply.event;

import java.util.Hashtable;



/*
 * Created on Oct 05, 2005
 *
 */

/**
 * @author matt
 *
 */
public class LocationEvent extends Event {
    
    Hashtable WiFiObservations;
    
    public LocationEvent() {
        super();
        type.val = EventType.LOCATION;
    }
    
    public LocationEvent(int subType) {
        super();
        type.val = EventType.LOCATION;
        this.subType.val = subType;
    }
    
    public LocationEvent(int subType, String[] location) {
        super();
        type.val = EventType.LOCATION;
        this.subType.val = subType;

        setAttachment(location);
    }

    public LocationEvent(int subType, Hashtable wifi, String[] location) {
        super();
        type.val = EventType.LOCATION;
        this.subType.val = subType;

        WiFiObservations = (Hashtable) wifi.clone();
        setAttachment(location);
    }
    
    public Hashtable getObservations()
    {
        return WiFiObservations;
    }

}
