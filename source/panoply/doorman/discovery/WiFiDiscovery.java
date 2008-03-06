package panoply.doorman.discovery;

import java.util.concurrent.PriorityBlockingQueue;

import java.util.Timer;
import java.util.TimerTask;

import org.placelab.spotter.SpotterException;
import org.placelab.spotter.WiFiSpotter;


import panoply.doorman.*;
import panoply.event.*;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;
import panoply.event.EventSender;

import analyzer.*;
import analyzer.event.*;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectState;
import analyzer.object.AnalyzerObjectType;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;


import org.placelab.core.*;

public class WiFiDiscovery extends TimerTask implements DiscoveryInterface, AnalyzerObject {
	static final String ModuleName = "WiFiDiscovery";

	PriorityBlockingQueue<Event> eventQueue;
	Doorman dm; //handle to external interface
	EventSender eventSender = null;
	boolean running = false;
	BeaconMeasurement lastMeasurement;
	long scanfreq;
	Timer wfdTimer;
	WiFiSpotter wfs;
	
	String uniqueIDString = (new java.rmi.dgc.VMID()).toString();
	AnalyzerObjectType objectType = new AnalyzerObjectType(this.getClass().getCanonicalName());
	
	
	public WiFiDiscovery() {
		super();
		String netDevice = SpherePrefs.getProperty("NetworkDevice","eth1");
		System.setProperty("placelab.wifi_device",SpherePrefs.getProperty("LocalizationDevice",netDevice));
		eventSender = new EventSender();
		PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyObjectCreated(this);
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
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(wfdTimer, this, anaEvent);
	}
	
	public String getAnalyzerObjectID(){
		return uniqueIDString;
	}
	
	public AnalyzerObjectType getAnalyzerObjectType(){
		return objectType;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAttribute()
	 */
	public String getAnalyzerObjectAttribute(){
		return null;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAttribute(java.lang.String)
	 */
	public void setAnalyzerObjectAttribute(String newattr){
	}

	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#isObjectStateAllowed()
	 */
	public boolean isObjectStateAllowed(){
		// TODO Auto-generated method stub
		return false;
	}
	
	/*
	 * (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectState()
	 * implement AnalyzerObject
	 * 
	 * not used now
	 * 
	 */
	public AnalyzerObjectState getAnalyzerObjectState(){
		return null;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAnalyzerObjectState(analyzer.AnalyzerObjectState)
	 * 
	 * not used now
	 * 
	 */
	public void setAnalyzerObjectState(AnalyzerObjectState newState){
		
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getDisplayTitle()
	 */
	public String getDisplayTitle(){
		return toString();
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
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
							PanoplyAnalyzerEventTypes.PANOPLY_WIFI_START_DISCOVERY,	// eventtype
							this,		// sender/creator
							wfs			// receiver
							);
					
					wfs.open();
					running = true;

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
			
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
					PanoplyAnalyzerEventTypes.PANOPLY_WIFI_STOP_DISCOVERY,	// eventtype
					this,		// sender/creator
					wfs		// receiver
					);

			wfs.close();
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
				
				if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventRecved(
						null,	// protocolID
						PanoplyAnalyzerEventTypes.PANOPLY_WIFI_MEASUREMENT,	// eventtype
						wfs,	// sender
						this,	// receiver
						null	// unknown causer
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
				if (PanoplyLogger.on) PanoplyLogger.logPanoplySameEvent(
						anaEvent,					// analyzer event above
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
			
			if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventProcessed(
					null,
					PanoplyAnalyzerEventTypes.PANOPLY_WIFI_MEASUREMENT, // analyzerEventInterface
					wfs, 		// sender
					this, 		// processor
					anaEvent,	// conditionEvent
					null		// no param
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

