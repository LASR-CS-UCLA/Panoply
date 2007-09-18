package panoply.apps;

import java.util.StringTokenizer;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;
import java.io.*;
import org.placelab.core.*;

import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.event.*;
import panoply.sphere.*;
import panoply.utils.Measurements;
import panoply.utils.debug.Debug;
import panoply.policy.*;

public class LocationSimulator extends SphereApp implements Runnable
{
    PriorityBlockingQueue<Event> eventQueue;
    static final int EVENTCOUNT = 500;    
    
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
    
    private Vector fileToReadings(String filename)
    {
        Vector list = new Vector(0,1);
        try{
            FileReader fr = new FileReader(filename);
            BufferedReader br = new BufferedReader(fr);
            while(true)
            {
                String next = br.readLine();
                if(next == null)
                    break;
                next = next.trim();
                list.addElement(next);
            }
        } catch(FileNotFoundException fnfe) {fnfe.printStackTrace();}
        catch(IOException ioe) {ioe.printStackTrace();}
        return list;
    }
    
    public void run()
    {
        Event evt;
        int counter = 0;
        String filename = "/home/vrama/Panoply-localization/10-2-LASR_E.trace";
        Event discEvt = new Event(new EventType(EventType.EXTERNAL),
                new EventSubType(EventSubType.DISCOVERY));
        discEvt.setAttachment(fileToReadings(filename));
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
                        System.out.println("LocationSimulator: " + evt.sourcesphere + " ; " + evt);
                        Vector vatch = (Vector) evt.getAttachment();
                        if(vatch.elementAt(1) != null)
                        {
                            if(evt.sourcesphere.getReadablename().equals("LASR_D"))
                                filename = "/home/vrama/Panoply-localization/10-2-LASR_E.trace";
                            else
                                filename = "/home/vrama/Panoply-localization/4-5-LASR_D.trace";
                            discEvt.setAttachment(fileToReadings(filename));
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