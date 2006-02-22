/*
 * Interface for Sphere Advertisement modules
 */
package panoply.doorman.advertising;

import panoply.doorman.Doorman;


/*
 * Advertising needs to know:
 * - what are we advertising
 * - when are we advertising
 * 		-timing
 * 		-on demand
 * 
 * 
 * 
 */

public interface AdvertisementInterface extends Runnable {

	public void setDoorman(Doorman dm);
	public void registerAdvertisement(String advertisement);
	public void publishAdvertisement();
	public void scheduleAdvertisement(long time, boolean repeat);
	public void stopAdvertising();
	public long getFlags();
}
