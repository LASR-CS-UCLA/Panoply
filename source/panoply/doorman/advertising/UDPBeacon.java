package panoply.doorman.advertising;

import panoply.doorman.Doorman;

public class UDPBeacon implements AdvertisementInterface {
	String beaconcontents;
	public void registerAdvertisement(String advertisement) {
		beaconcontents = advertisement;
	}

	//publish a beacon right now
	public void publishAdvertisement() {
		scheduleAdvertisement(0, false);
	}

	//schedule an advertisement into the future, optionally repeat
	public void scheduleAdvertisement(long time, boolean repeat) {
		
	}

	public void setDoorman(Doorman dm) {
		// TODO Auto-generated method stub
		
	}

	public void stopAdvertising() {
		// TODO Auto-generated method stub
		
	}

	public void run() {
		// TODO Auto-generated method stub
		
	}

	
}
