package panoply.doorman.discovery;

import java.util.LinkedList;

import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import java.util.Timer;
import java.util.TimerTask;

import org.placelab.spotter.SpotterException;
import org.placelab.spotter.WiFiSpotter;
import org.placelab.core.WiFiReading;


import panoply.doorman.*;
import panoply.event.*;
import panoply.event.EventType;
import panoply.network.*;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;


import org.placelab.core.*;

public class WiFiDiscovery extends TimerTask implements DiscoveryInterface {
    static final String ModuleName = "WiFiDiscovery";

    PriorityBlockingQueue<Event> eventQueue;
    Doorman dm; //handle to external interface
    boolean running = false;
    BeaconMeasurement lastMeasurement;
    long scanfreq;
    Timer wfdTimer;
    WiFiSpotter wfs;

    public WiFiDiscovery() {
	super();
	wfs = new WiFiSpotter();

        lastMeasurement = null;
        
        //scan frequency in milliseconds
        scanfreq = SpherePrefs.getIntProperty("WifiScanFrequency", 2000);
    }
    
    public void setDoorman(Doorman dm) {
        this.dm = dm;
    }
    
    public void startDiscovery() {
	if(!running) {
	    if(Debug.on) Debug.println(ModuleName, Debug.INFO, 
				       "starting discovery");
	    try {
		lastMeasurement = null;
		wfs.open();
		running = true;

		if(wfdTimer != null)   //if a timer already exists
		    wfdTimer.cancel(); //make sure its tasks have been canceled
		
		
		wfdTimer = new Timer("WiFiTimer", true);
		
		wfdTimer.scheduleAtFixedRate(this, 0, scanfreq);
	    } catch (SpotterException e) {
		if(Debug.on) Debug.println(ModuleName, Debug.WARNING,
					   "Failed to open spotter.");
		e.printStackTrace();
	    }
	}
    }

    public void stopDiscovery() {
	    if(Debug.on) Debug.println(ModuleName, Debug.INFO, 
	       "stopping discovery");

		wfdTimer. cancel();
		wfdTimer = null;

        running = false;
        lastMeasurement = null;

        wfs.close();
		if(Debug.on) Debug.println(ModuleName, Debug.INFO, 
	       "stopped discovery");

    }

    public void run() {
	if(!running) return;

        BeaconMeasurement m = null;
        Event evt = null;
	
	try {
	    if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
				       "Getting measurements");
	    m = (BeaconMeasurement) wfs.getMeasurement();
	} catch (SpotterException e) {
	    e.printStackTrace();
	}

	assert(m != null);
	if(m.numberOfReadings() == 0 &&
	   lastMeasurement != null && 
	   lastMeasurement.numberOfReadings() == 0) { 
	    if(Debug.on) Debug.println(ModuleName, Debug.INFO,
				       "Dropping empty measurement");
	    return;
	}
		
	evt = new Event(new EventType(EventType.EXTERNAL),
			new EventSubType(EventSubType.DISCOVERY));
	evt.setAttachment(m);
	
	if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
				   "Queueing measurements");
	dm.queueEvent(evt);
	
	lastMeasurement = m;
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
