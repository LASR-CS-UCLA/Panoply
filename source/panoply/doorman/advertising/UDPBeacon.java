package panoply.doorman.advertising;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.NetworkInterface;



import panoply.doorman.Doorman;
import panoply.event.AdvertisingControl;
import panoply.network.IfController;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;

public class UDPBeacon implements AdvertisementInterface {
	String beaconcontents;
	String device;
	Doorman dm;
	Thread beaconthread = null;
	public static int    BC_SPHERE_PORT = 5570;
	boolean killthread = false;
	DatagramSocket s;

	public UDPBeacon() {
		try  {
	            s = new DatagramSocket();
	            s.setBroadcast(true);
	            
	       } catch (IOException e)  {
	            e.printStackTrace();
	        }
	}
	
	public void registerAdvertisement(String advertisement) {
		beaconcontents = advertisement;
	}

	//publish a beacon right now
	public void publishAdvertisement() {
		scheduleAdvertisement(0, false);
	}

	//schedule an advertisement into the future, optionally repeat
	public void scheduleAdvertisement(long time, boolean repeat) {
		final long timetoemit = time;
		if(repeat == true) {
			if(beaconthread == null) {
				new Thread() {
					public void run() {
						while(!killthread) {
							try {
								Thread.sleep(timetoemit);
								emitAdvertisement();
							} catch(InterruptedException ie) {} ;
						}
						beaconthread = null;
					}
				}.start();
				
			} else {
				
			}
		} else {
			try {
				Thread.sleep(time);
				emitAdvertisement();
			} catch (InterruptedException ie) { };
		}
	}

	public void emitAdvertisement() {
		byte buf[] = beaconcontents.getBytes();
		NetworkInterface nif = dm.sif.getNif();
		if(nif!=null) device = nif.getDisplayName();
		else return;
		IfController ifcontrol = new IfController(device);
		DatagramPacket sendpkt = null;
		sendpkt = new DatagramPacket(buf, buf.length, ifcontrol.getBroadcastAddress(), BC_SPHERE_PORT);
		try  {
			s.send(sendpkt);
			Thread.sleep(1000);
		} catch (IOException e)  {
			Debug.println("UDPBeacon",Debug.INFO,e.getMessage());
		} catch (InterruptedException ie) {
			Debug.println("UDPBeacon",Debug.INFO,ie.getMessage());
		}
	}

		
	
	public void setDoorman(Doorman dm) {
		this.dm = dm;
	}

	public void stopAdvertising() {
		// TODO Auto-generated method stub
		
	}

	public void run() {
		// TODO Auto-generated method stub
		
	}

	public long getFlags() {
		return AdvertisingControl.UDPBC;
	}
	
}
