/*
 * Interface for Sphere Discovery Modules
 */

package panoply.doorman.discovery;
import panoply.doorman.*;
/**
 * @author kfe
 */
public interface DiscoveryInterface extends Runnable {
    
    abstract public void setDoorman(Doorman dm);
    abstract public void startDiscovery();
	abstract public void stopDiscovery();
    abstract public int getFlags();
	abstract public boolean getAutoStart();
}
