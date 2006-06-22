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
    Hashtable WiFiModes;
    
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

    public LocationEvent(int subType, Hashtable wifiobs, Hashtable wifimod, String[] location) {
        super();
        type.val = EventType.LOCATION;
        this.subType.val = subType;

        WiFiObservations = (Hashtable) wifiobs.clone();
        WiFiModes = (Hashtable) wifimod.clone();
        setAttachment(location);
    }
    
    public Hashtable getObservations()
    {
        return WiFiObservations;
    }

    public Hashtable getModes()
    {
        return WiFiModes;
    }

}
