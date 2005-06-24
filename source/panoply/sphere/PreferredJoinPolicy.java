package panoply.sphere;

import java.util.EnumSet;
import java.util.StringTokenizer;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.*;
import panoply.event.Event.EventType;
import panoply.network.Network;
import panoply.utils.debug.*;

public class PreferredJoinPolicy implements EventReceiver, Runnable{
    String preferredSpheres;
    Vector preferred;
    int window; 
    int timeout;
    Thread myThread;
    PriorityBlockingQueue<Event> eventQueue;
    boolean hasHostingSphere = false;
    boolean seekingHostingSphere = false;
    boolean shutdown = false;
    
    
    public PreferredJoinPolicy() {
        StringTokenizer tokenizer;
        preferredSpheres = SpherePrefs.getProperty("PreferredSpheres", null);
        eventQueue = new PriorityBlockingQueue<Event>(100);
        preferred = new Vector(20);
        if(preferredSpheres == null )preferredSpheres = new String("");
        tokenizer = new StringTokenizer(preferredSpheres,",",false);
        while(tokenizer.hasMoreTokens()) {
            preferred.add(tokenizer.nextToken());
        }
        myThread = new Thread(this);
        
        myThread.start();
        seekingHostingSphere = true;
    }
    
    
    public EnumSet<Event.EventType> getEventInterest() {
        return EnumSet.of(EventType.EXTERNAL); 
    }
    
    public String[] getSupplementalEventInterest() {
        return null;
    }
    
    public void queueEvent(Event evt) {
        System.out.println("Queueing event for Join module");
        if(!seekingHostingSphere)
            return;
        if(evt.getSubType() != Event.EventSubType.DISCOVERY)
            return;
        else { 
            eventQueue.add(evt);
            myThread.interrupt();
        }
        
    }

    public void run() {
        Event evt;
        Network []nets;
        long time;
        int min = -1;
        int index = -1;
        while (!shutdown) {
            evt = eventQueue.poll();
            if (evt == null) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    
                }
                continue;
            } else {
                time = System.currentTimeMillis();
                nets = (Network[]) evt.getAttachment();
                index = -1;
                min = -1;
                if(nets.length<1) continue;

                for(int i = 0; i < nets.length; i++) 
                    for(int j = 0; j < preferred.size(); j++) {
                        if((nets[i].networkName().equals( (String) (preferred.elementAt(j))))) {
                        if(min == -1) { min = j; index = i; }
                            else if(j < min) { min = j; index = i;}
                        }
                    }
                if(min >-1) {
                    System.out.println("Found preferred network " + nets[index]);
                }

            }
        }
    }
}
