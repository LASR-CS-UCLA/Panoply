/**
 * 
 */
package panoply.event;

import panoply.sphere.SphereHandle;

/**
 * @author vrama
 *
 */
public class LocationContextEvent extends ContextEvent {

    String oldLocation = null;
    String newLocation = null;
    
    /**
     * 
     */
    public LocationContextEvent() {
        super();
    }

    /**
     * @param est
     */
    public LocationContextEvent(EventSubType est) {
        super(est);
    }

    /**
     * @param loc: current location
     */
    public LocationContextEvent(String loc) {
        super();
        oldLocation = loc;
    }

    /**
     * @param sh
     */
    public LocationContextEvent(SphereHandle sh) {
        super(sh);
    }
    
    public void setLocationChange(String loc)
    {
        newLocation = loc;
    }

    public String getNewLocation()
    {
        return newLocation;
    }

    public String getOldLocation()
    {
        return newLocation;
    }
}
