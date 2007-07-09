package panoply.apps;

import java.util.StringTokenizer;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;
import java.io.*;
import org.placelab.core.*;

import panoply.apps.analyzer.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.PanoplyLogger;
import panoply.event.*;
import panoply.sphere.*;
import panoply.utils.Measurements;
import panoply.utils.debug.Debug;
import panoply.policy.*;

public class LocationSimulator extends SphereApp implements Runnable
{
    PriorityBlockingQueue<Event> eventQueue;
    static final int EVENTCOUNT = 10000;    
    
    public LocationSimulator()
    {
        super();
        initialize(this);
        setSphereApp(this);
        setAppName("LocationSimulator");
        eventQueue = new PriorityBlockingQueue<Event>(100);
        Event evt = new Event();
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());            
        evt.attachment = ed;
        sendMyEvent(evt);
        Thread t = new Thread(this,"LocationSimulator");
        t.start();
    }
    
    public LocationSimulator(String args[])
    {
        super();
        initialize(this);
        setSphereApp(this);
		setAppName("LocationSimulator");
        eventQueue = new PriorityBlockingQueue<Event>(100);
        Event evt = new Event();
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());            
        evt.attachment = ed;
        sendMyEvent(evt);
        Thread t = new Thread(this,"LocationSimulator");
        t.start();
    }
    
    public void queueEvent(Event evt)
    {
        synchronized(eventQueue) {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
        }
    }
    
    public int [] getEventInterest()
    {
        return new int[] {EventType.APPLICATION, EventType.LOCATION};
    }

    public String[] getUserInterest()
    {
        return new String[] {"MediaView"};
    }
    
    public void run()
    {
        Event evt;
        int counter = 0;
        String currLoc = "SP_LASR_D";
        String currMac = "SP-loc2";
        String filename = "/home/vrama/Panoply-localization/10-2-LASR_E.trace";
        Event discEvt = new Event(new EventType(EventType.EXTERNAL),
                new EventSubType(EventSubType.DISCOVERY));
        discEvt.setAttachment(filename);
        sendMyEvent(discEvt);
        boolean start = true;
        //sendMyEvent(new LocationEvent(EventSubType.UPDATE,new String[] {"<init>",null,null,null}));
        while(true)
        {
            evt = eventQueue.poll();
            if(evt == null)
            { //nothing in the queue
                try {
                    synchronized(eventQueue) {
                        if(eventQueue.peek() == null)
                            eventQueue.wait();
                    }
                } catch (InterruptedException e) {} 
                continue; 
            } else
            {
                if(evt.getTypeVal() == EventType.APPLICATION)
                {
                    if(evt.getUserType().equals("MediaView"))
                    {
                        Vector vatch = (Vector) evt.getAttachment();
                        if(vatch.elementAt(1) != null)
                        {
                            if(currLoc.equals("SP_LASR_D"))
                            {
                                currLoc = "SP_LASR_E";
                                currMac = "SP-loc1";
                                filename = "/home/vrama/Panoply-localization/4-5-LASR_D.trace";
                            }
                            else
                            {
                                currLoc = "SP_LASR_D";
                                currMac = "SP-loc2";
                                filename = "/home/vrama/Panoply-localization/10-2-LASR_E.trace";
                            }
                            //sendMyEvent(new LocationEvent(EventSubType.UPDATE,
                            //        new String[] {currLoc,currMac,null,null}));
                            discEvt.setAttachment(filename);
                            sendMyEvent(discEvt);
                            counter ++;
                            if(counter == EVENTCOUNT)
                                break;
                        }
                    }
                }
                else if(evt.getTypeVal() == EventType.LOCATION
                        && evt.getSubTypeVal() == EventSubType.ADDLOCDB && start)
                {
                    sendMyEvent(discEvt);
                    start = false;
                }
            }
        }
    }
}