/*
 * Interface for Sphere Discovery Modules
 */

package panoply.doorman.discovery;
import panoply.doorman.*;
/**
 * @author kfe
 */
public interface DiscoveryInterface extends panoply.event.EventReceiver, Runnable {
    
    abstract public void setDoorman(Doorman dm);
    abstract public void startDiscovery();
	abstract public void stopDiscovery();
    
}
