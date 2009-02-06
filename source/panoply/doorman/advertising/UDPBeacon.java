package panoply.doorman.advertising;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;

import panoply.doorman.Doorman;
import panoply.event.AdvertisingControl;
import panoply.network.IfController;
import panoply.network.PanoplyNetworkInterface;
import panoply.utils.debug.Debug;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;
import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;

public class UDPBeacon extends DefaultStatelessAnalyzerObject implements AdvertisementInterface {
	String beaconcontents;
	String device;
	Doorman dm;
	Thread beaconthread = null;
	public static int    BC_SPHERE_PORT = 5570;
	boolean killthread = false;
	DatagramSocket s;
	IfController ifcontrol = null;
	public UDPBeacon() {
		try  {
	            s = new DatagramSocket();
	            s.setBroadcast(true);
	            if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
	            
	       } catch (IOException e)  {
	            e.printStackTrace();
	        }
		   
	}
	
	public void registerAdvertisement(String advertisement) {
		beaconcontents = advertisement;
	}


	//schedule an advertisement into the future, optionally repeat
	public void scheduleAdvertisement(String beacon, long time, boolean repeat) {
		final long timetoemit = time;
		final String beaconmsg = new String(beacon);
		if(repeat == true) {
			if(beaconthread == null) {
				new Thread("Scheduled UDP Advertisement") {
					public void run() {
						while(!killthread) {
							try {
								Thread.sleep(timetoemit);
								if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
										PanoplyAnalyzerEventTypes.UDP_BEACON_EMIT_AD,	// eventtype
										this	// processor
										);
								emitAdvertisement(beaconmsg);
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
				emitAdvertisement(beaconmsg);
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

			if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectAssociated(
					null,		// protocolID, 
					ifcontrol,	// sourceObject
					this, 		// destObject
					null		// conditionEvent
					);
		}
		
		/*
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				ifcontrol,	// createdObject
				this, 		// creatorObject
				null		// no causer
				);
				*/
		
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
