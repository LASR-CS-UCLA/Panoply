package panoply.doorman.advertising;

import java.net.*;
import java.io.*;

import panoply.doorman.Doorman;
import panoply.event.AdvertisingControl;
import panoply.network.IfController;
import panoply.network.PanoplyNetworkInterface;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;
import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;

public class MulticastBeacon extends DefaultStatelessAnalyzerObject implements AdvertisementInterface {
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
	IfController ifcontrol = null;
	public MulticastBeacon() {
		
		try  {
			 	group = InetAddress.getByName(MC_SPHERE_GROUP);
	            s = new MulticastSocket(MC_SPHERE_PORT);
	            if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
	            //s.joinGroup(group);
	       } catch (IOException e)  {
	            e.printStackTrace();
	        }
	
	}
	
	public void registerAdvertisement(String advertisement) {
		beaconcontents = advertisement;
	}



	//schedule an advertisement into the future, optionally repeat
	public void scheduleAdvertisement(String beaconmsg, long time, boolean repeat) {
		final String beacon = new String(beaconmsg);
		final long timetoemit = time;
		if(repeat == true) {
			if(beaconthread == null) {
				new Thread("Scheduled Multicast Advertisement") {
					public void run() {
						while(!killthread) {
							try {
								Thread.sleep(timetoemit);
								if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
										PanoplyAnalyzerEventTypes.MULCAST_BEACON_EMIT_AD,	// eventtype
										this				// processor
										);
								emitAdvertisement(beacon);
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
				emitAdvertisement(beacon);
			} catch (InterruptedException ie) { };
		}
	}

	public void emitAdvertisement(String beacon) {
		byte buf[] = beacon.getBytes();
		if(ifcontrol==null) {
			PanoplyNetworkInterface nif = dm.sif.getNif();
			if(nif!=null) device = nif.getDisplayName();
			else return;
			
			ifcontrol = IfController.getIfController(device);
		}
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				ifcontrol,	// createdObject
				this, 		// creatorObject
				null		// no causer
				);
		
		
       DatagramPacket send = new DatagramPacket(buf, buf.length, group, MC_SPHERE_PORT);
		try  {
			s.joinGroup(group);
			s.send(send);
			s.leaveGroup(group);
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


    
