package panoply.doorman.discovery;

import java.util.EnumSet;
import java.util.concurrent.PriorityBlockingQueue;

import org.placelab.spotter.SpotterException;
import org.placelab.spotter.WiFiSpotter;

import panoply.doorman.*;
import panoply.event.*;
import panoply.event.Event.EventType;
import org.placelab.core.*;

public class WiFiDiscovery extends WiFiSpotter implements DiscoveryInterface  {
    
    PriorityBlockingQueue<Event> eventQueue;
    Doorman dm; //Doorman handle
    boolean running = false;
    
    public WiFiDiscovery() {
        super(2000);
        Thread T = new Thread(this);
        T.start();
    }
    
    public void setDoorman(Doorman dm) {
        this.dm = dm;
    }
    
    public void startDiscovery() {
        try {
            open();
            running = true;
        } catch (SpotterException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
            
        
    }

    public void stopDiscovery() {
        running = false;
    }

    public void run() {
        BeaconMeasurement m = null;
        WiFiReading r;
        Event evt;
        while(true) {
    
            if(running) {
                try {
                    m = (BeaconMeasurement) this.getMeasurement();
                } catch (SpotterException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
                evt = new Event(Event.EventType.DOORMAN,Event.EventSubType.DISCOVERY);
                evt.setAttachment(m);
                dm.queueEvent(evt);
//                for(int i = 0; i < m.numberOfReadings(); i++) {
//                    r = (WiFiReading) m.getReading(i);
//                    System.out.println(pad(r.getId(), 20)
//                            + pad(r.getSsid(), 30) + pad("" + r.getRssi(), 10));
//                }
            }
            Thread.yield();
        }
        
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
