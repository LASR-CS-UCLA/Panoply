package panoply.event;

import panoply.sphere.*;

/*
 * Created on Oct 05, 2005
 *
 */

/**
 * @author matt
 *
 */
public class LocationEvent extends Event {
    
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

}
