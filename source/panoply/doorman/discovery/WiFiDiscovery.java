package panoply.doorman.discovery;

import java.util.concurrent.PriorityBlockingQueue;

import java.util.Timer;
import java.util.TimerTask;

import org.placelab.spotter.SpotterException;
import org.placelab.spotter.WiFiSpotter;


import panoply.doorman.*;
import panoply.event.*;
import panoply.event.EventType;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;
import panoply.event.EventSender;
import panoply.apps.analyzer.*;


import org.placelab.core.*;

public class WiFiDiscovery extends TimerTask implements DiscoveryInterface {
	static final String ModuleName = "WiFiDiscovery";

	PriorityBlockingQueue<Event> eventQueue;
	Doorman dm; //handle to external interface
	EventSender eventSender = null;
	boolean running = false;
	BeaconMeasurement lastMeasurement;
	long scanfreq;
	Timer wfdTimer;
	WiFiSpotter wfs;
	
	
	public WiFiDiscovery() {
		super();
		System.setProperty("placelab.wifi_device",SpherePrefs.getProperty("NetworkInterface","eth1"));
		eventSender = new EventSender();
		PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyTraceLogger.on) anaEvent = PanoplyTraceLogger.logPanoplyObjectCreated(this);
		wfs = new WiFiSpotter();
		
		try {
			wfs.open();
		} catch(SpotterException se) {
			se.printStackTrace();
		}
		wfs.close();
		lastMeasurement = null;

		//scan frequency in milliseconds
		scanfreq = SpherePrefs.getIntProperty("WifiScanFrequency", 2000);

		wfdTimer = new Timer("WiFiTimer", true);
		wfdTimer.scheduleAtFixedRate(this, 0, scanfreq);
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyObjectCreated(wfdTimer, this, anaEvent);
	}

	public void setDoorman(Doorman dm) {
		this.dm = dm;
		eventSender.setOutgoingEventHandler(dm);
	}

	public void startDiscovery() {
		synchronized(wfs) {
			if(!running) {
				if(Debug.on) Debug.println(ModuleName, Debug.INFO, 
										   "starting discovery");
				try {
					lastMeasurement = null;
					wfs.open();
					running = true;
					if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyExtraEvent(
							DefaultPanoplyExtraEventTypes.PANOPLY_WIFI_START_DISCOVERY,
							this,						// creator
							this,						// sender
							wfs,	// receiver
							PanoplyAnalyzerEvent.EVENTSTATUS_PROCESSED,
							null							// condition causer
							);

					// these lines don't do what we want them to.
					//if(wfdTimer != null)
					//wfdTimer.cancel();
				} catch (SpotterException e) {
					if(Debug.on) Debug.println(ModuleName, Debug.WARNING,
											   "Failed to open spotter.");
					e.printStackTrace();
				}
			}
		}
	}

	public void stopDiscovery() {
		// these lines don't do what we want them to.
		//	wfdTimer.cancel();
		//	wfdTimer = null;

		synchronized(wfs) {
			running = false;
			lastMeasurement = null;

			wfs.close();
			if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyExtraEvent(
					DefaultPanoplyExtraEventTypes.PANOPLY_WIFI_STOP_DISCOVERY,
					this,						// creator
					this,						// sender
					wfs,	// receiver
					PanoplyAnalyzerEvent.EVENTSTATUS_PROCESSED,
					null							// condition causer
					);
		}
	}

	public void run() {
		synchronized(wfs) {
			if(!running) return;

			BeaconMeasurement m = null;
			Event evt = null;
			PanoplyAnalyzerEvent anaEvent = null;

			try {
				if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
										   "Getting measurements");
				m = (BeaconMeasurement) wfs.getMeasurement();
				
				if (PanoplyTraceLogger.on) anaEvent = PanoplyTraceLogger.logPanoplyExtraEvent(
						DefaultPanoplyExtraEventTypes.PANOPLY_WIFI_MEASUREMENT,
						wfs,						// creator
						wfs,						// sender
						this,						// receiver
						PanoplyAnalyzerEvent.EVENTSTATUS_RECVED,
						null						// condition causer
						);
				
			} catch (SpotterException e) {
				e.printStackTrace();
				return;
			}

			//System.out.println(m.numberOfReadings());
			assert(m != null);
			if(m.numberOfReadings() == 0 &&
			   lastMeasurement != null && 
			   lastMeasurement.numberOfReadings() == 0) { 
				if(Debug.on) Debug.println(ModuleName, Debug.INFO,
										   "Dropping empty measurement");
				if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyExtraEvent(
						DefaultPanoplyExtraEventTypes.PANOPLY_WIFI_MEASUREMENT,
						wfs,						// creator
						wfs,						// sender
						this,						// receiver
						PanoplyAnalyzerEvent.EVENTSTATUS_IGNORE,
						anaEvent					// condition causer
						);				
				return;
			}

			if(m.numberOfReadings() == 1) { 
				if(Debug.on) Debug.println(ModuleName, Debug.WARNING,
										   "Singleton measurement");
				//return;
			}
			
			if (PanoplyTraceLogger.on) anaEvent = PanoplyTraceLogger.logPanoplyExtraEvent(
					DefaultPanoplyExtraEventTypes.PANOPLY_WIFI_MEASUREMENT,
					wfs,						// creator
					wfs,						// sender
					this,						// receiver
					PanoplyAnalyzerEvent.EVENTSTATUS_PROCESSED,
					anaEvent					// condition causer
					);				

	
			evt = new Event(new EventType(EventType.EXTERNAL),
							new EventSubType(EventSubType.DISCOVERY));
			evt.setAttachment(m);

			if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
									   "Queueing measurements");
			eventSender.sendMyEvent(evt, anaEvent);

			lastMeasurement = m;
		}
	}

	public void queueEvent(Event evt) {
		// TODO Auto-generated method stub

	}

	public int[] getEventInterest() {
		// TODO Auto-generated method stub
		return null;
	}

	public String[] getSupplementalEventInterest() {
		// TODO Auto-generated method stub
		return null;
	}

	public static String pad(String str, int len) {
		StringBuffer sb = new StringBuffer(str);
		for (int i=str.length(); i < len; i++) {
			sb.append(" ");
		}
		return sb.toString();
	}

	public boolean isLive() {
		// TODO Auto-generated method stub
		return true;
	}

	public boolean getAutoStart() { return true; }
	public int getFlags() { return DiscoveryControl.PHY; }
}

