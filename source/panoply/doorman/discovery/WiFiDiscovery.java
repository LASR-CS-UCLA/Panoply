    package panoply.doorman.discovery;

import java.util.EnumSet;
import java.util.Hashtable;
import java.util.LinkedList;

import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import org.hsqldb.lib.ArrayUtil;
import org.placelab.spotter.SpotterException;
import org.placelab.spotter.WiFiSpotter;

import panoply.apps.SphereApp; //preference container
import panoply.doorman.*;
import panoply.event.*;
import panoply.event.Event.EventType;
import panoply.network.*;


import org.placelab.core.*;

public class WiFiDiscovery extends WiFiSpotter implements DiscoveryInterface{
    
    PriorityBlockingQueue<Event> eventQueue;
    Doorman dm; //handle to external interface
    boolean running = false;
    LinkedList<BeaconMeasurement> observednets;
    BeaconMeasurement lastreport;
    long windowsize; 
    
    public WiFiDiscovery() {
        super();
        Thread T = new Thread(this);
        lastreport = null;
        observednets = new LinkedList();
        windowsize = SphereApp.getIntProperty("WifiDiscoveryWindow", 2500);
        T.start();
    }
    
    public void setDoorman(Doorman dm) {
        this.dm = dm;
    }
    
    public void startDiscovery() {
        try {
            observednets = new LinkedList();
            open();
            running = true;
        } catch (SpotterException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
            
        
    }

    public void stopDiscovery() {
        running = false;
        observednets = null;
        lastreport = null;
    }

    public void run() {
        BeaconMeasurement m = null;
        Event evt = new Event(Event.EventType.EXTERNAL,Event.EventSubType.DISCOVERY);
        while(true) {
    
            if(running) {
                try {
                    m = (BeaconMeasurement) this.getMeasurement();
                } catch (SpotterException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
                observednets.addFirst(m);
                m = foldMeasurements(observednets,windowsize);
                if(lastreport == null || !sameMeasurement(m,lastreport)) {
                    BeaconReading readings[] = m.getReadings();
                    if(readings == null) continue;
                    for(BeaconReading r : readings) 
                        System.out.println(r.toShortString());
                    evt.setAttachment(m);
                    dm.queueEvent(evt);
                    lastreport = m;
                }
            }
            Thread.yield();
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
                System.out.println("Reading does not contain " + nreadings[i].toShortString());
                return false;
            }
        return true;
    }
    
    BeaconMeasurement foldMeasurements(LinkedList list, long timewindow) {
        int lastrelevant = 0;
        BeaconReading readings[];
        BeaconMeasurement result;
        BeaconMeasurement temp;
        Object measurements[] = (Object[]) list.toArray();
        temp = (BeaconMeasurement) measurements[0];
        long current = temp.getTimestamp();
        for(int i = 1; i < measurements.length; i++) {
            temp = (BeaconMeasurement) measurements[i];    
            lastrelevant = i-1; //the last observation is relevant
            if((current- temp.getTimestamp())>timewindow) {
                break;
            }
            lastrelevant = i;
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
    
    public void queueEvent(Event evt) {
        // TODO Auto-generated method stub

    }

    public EnumSet<EventType> getEventInterest() {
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

}
