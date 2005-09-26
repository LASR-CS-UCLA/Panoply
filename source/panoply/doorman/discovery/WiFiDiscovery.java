    package panoply.doorman.discovery;

import java.util.EnumSet;

import java.util.LinkedList;

import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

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

public class WiFiDiscovery extends WiFiSpotter implements DiscoveryInterface{
    
    PriorityBlockingQueue<Event> eventQueue;
    Doorman dm; //handle to external interface
    boolean running = false;
    LinkedList<BeaconMeasurement> observednets;
    BeaconMeasurement lastreport;
    long windowsize;
    long scanfreq;
    Thread wfthread;
    public WiFiDiscovery() {
        super();
        wfthread = new Thread(this);
        lastreport = null;
        observednets = new LinkedList();
        
        //how much history to keep, in milliseconds
        windowsize = SpherePrefs.getIntProperty("WifiDiscoveryWindow", 2500);
        
        //scan frequency in milliseconds
        scanfreq = SpherePrefs.getIntProperty("WifiScanFrequency", 2000);
        
        wfthread.start();
    }
    
    public void setDoorman(Doorman dm) {
        this.dm = dm;
    }
    
    public void startDiscovery() {
        if(Debug.on) Debug.println("WiFiDiscovery: starting discovery");
        try {
            observednets = new LinkedList();
            lastreport = null;
            open();
            running = true;
            synchronized(wfthread) {
                wfthread.notifyAll();
            }
            
        } catch (SpotterException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
            
        
    }

    public void stopDiscovery() {
        running = false;
        //observednets = null;
        lastreport = null;
        //close();
    }

    public void run() {
        BeaconMeasurement m = null;
        Event evt = null;
        while(true) {
    
            while(running) {
                try {
                    //if(Debug.on) Debug.println("WiFiDiscovery: Getting measurements");
                    m = (BeaconMeasurement) this.getMeasurement();
                } catch (SpotterException e) {
                    e.printStackTrace();
                }
                //System.out.println(m.toLogString());
                if(m == null) continue;
                observednets.addFirst(m); //add to history
                m = foldMeasurements(observednets,windowsize); 
                // fold recent observations into a single measurement
                if(!running) continue;
                if(lastreport == null || !sameMeasurement(m,lastreport)) {
                    BeaconReading readings[] = m.getReadings();
                    if(readings == null) continue;
                    
                     // for(BeaconReading wfr : readings)
                     //     System.out.println(((WiFiReading) wfr).toLogString());
                    evt = new Event(new EventType(EventType.EXTERNAL),new EventSubType(EventSubType.DISCOVERY));
                    evt.setAttachment(createNetworks(readings));
                    if(!running) continue;
                    dm.queueEvent(evt);
                    lastreport = m;
                }
				try {
                    Thread.sleep(scanfreq);
                } catch (InterruptedException e) {
                }
                
            }
            try {
                synchronized(wfthread) {
                    if(Debug.on) Debug.println("WiFiDiscovery: waiting");
                    wfthread.wait();
                    if(Debug.on) Debug.println("WiFiDiscovery: awoke");
                }
            } catch (InterruptedException e) {
             
            }
          
        }
        
    }
    
    boolean sameMeasurement(BeaconMeasurement m, BeaconMeasurement n) {
        
        BeaconReading mreadings[] = m.getReadings();
        BeaconReading nreadings[] = n.getReadings();

        if(mreadings == null || nreadings == null) return false;
        //if obviously different, exit early
        if(nreadings.length != mreadings.length) return false;
        Vector mstrings = new Vector(mreadings.length);
        
        
        for(int i = 0; i<mreadings.length; i++) { 
            mstrings.add(mreadings[i].toShortString());
            //System.out.println(mreadings[i].toShortString());
        }
        for(int i = 0; i<nreadings.length; i++) 
            if(!mstrings.contains(nreadings[i].toShortString())) {
                //System.out.println("Reading does not contain " + nreadings[i].toShortString());
                return false;
            }
        return true;
    }
    
    BeaconMeasurement foldMeasurements(LinkedList list, long timewindow) {
        int lastrelevant = 0;
        BeaconReading readings[];
        BeaconMeasurement result;
        BeaconMeasurement temp;
        Object measurements[] = list.toArray();
        temp = (BeaconMeasurement) measurements[0];
        long current = temp.getTimestamp();
        
        for(int i = 1; i < measurements.length; i++) {
            temp = (BeaconMeasurement) measurements[i];    
            lastrelevant = i-1; //the last observation is relevant
            if((current- temp.getTimestamp())>timewindow) {
                break;
            }
        }

        //clean up linked list, removing old and irrelevant entries
        
        for(int i = lastrelevant+1; i<measurements.length; i++) {
            list.removeLast();
        }
        
        result = (BeaconMeasurement) measurements[0];
        for(int i = 1; i<=lastrelevant; i++) {
            temp = (BeaconMeasurement) measurements[i];
            readings = temp.getReadings();
            if(readings == null) break;
            for(BeaconReading r : readings) {
                result.addReading(r);
            }
        }
        return result;
    }
    
    protected Network[] createNetworks(BeaconReading[] readings) {
        Network networks[] = new Network[readings.length];
        WiFiReading wfr;
        for(int i = 0; i<readings.length; i++) {
            wfr = (WiFiReading) readings[i];
            networks[i] = new Network(Network.Nettype.IEEE80211, wfr.getSsid(), wfr.getBssid(), wfr.getIsInfrastructure(), wfr.getWepEnabled());
        }
        return networks;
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

}
