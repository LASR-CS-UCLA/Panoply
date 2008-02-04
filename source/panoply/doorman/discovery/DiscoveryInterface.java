/*
 * Interface for Sphere Discovery Modules
 */

package panoply.doorman.discovery;
import panoply.doorman.*;
import analyzer.*;
import analyzer.object.AnalyzerObject;
/**
 * @author kfe
 */
public interface DiscoveryInterface extends Runnable, AnalyzerObject {
    
    abstract public void setDoorman(Doorman dm);
    abstract public void startDiscovery();
	abstract public void stopDiscovery();
    abstract public int getFlags();
	abstract public boolean getAutoStart();
}
