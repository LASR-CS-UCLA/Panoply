package panoply.doorman.advertising;

import java.net.*;
import java.io.*;

import panoply.doorman.Doorman;
import panoply.event.AdvertisingControl;
import panoply.network.IfController;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;

public class MulticastBeacon implements AdvertisementInterface {
	String beaconcontents;
	String device;
	Doorman dm;
	InetAddress group;
	Thread beaconthread = null;
	public static int    BC_SPHERE_PORT = 5570;
	boolean killthread = false;
	MulticastSocket s;
	public static String MC_SPHERE_GROUP = "225.1.1.1";
    public static int    MC_SPHERE_PORT = 5560;
    
	public MulticastBeacon() {
		
		try  {
			 	group = InetAddress.getByName(MC_SPHERE_GROUP);
	            s = new MulticastSocket(MC_SPHERE_PORT);
	            //s.joinGroup(group);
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
		Debug.println("MulticastBeacon",Debug.DETAIL,"Emitting advertisement");
        DatagramPacket send = new DatagramPacket(buf, buf.length, group, MC_SPHERE_PORT);
		try  {
			s.joinGroup(group);
			s.send(send);
			Thread.sleep(1000);
		} catch (IOException e)  {
			Debug.println("MulticastBeacon",Debug.INFO,e.getMessage());
		} catch (InterruptedException ie) {
			Debug.println("MulticastBeacon",Debug.INFO,ie.getMessage());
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
		return AdvertisingControl.UDPMC;
	}
	
}


    
