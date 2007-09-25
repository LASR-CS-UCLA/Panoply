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

public class GroupChangeObserver extends SphereApp implements Runnable
{
    PriorityBlockingQueue<Event> eventQueue;
    long leave;
    long join;
    long stop;
    long start;
    final int iterations = 10000;
    boolean startMeasuring = false;
    
    public GroupChangeObserver()
    {
        super();
        initialize(this);
        setSphereApp(this);
        setAppName("GroupChangeObserver");
        eventQueue = new PriorityBlockingQueue<Event>(100);
        Event evt = new Event();
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());            
        evt.attachment = ed;
        sendMyEvent(evt);
        System.out.println("Starting app with ID: " + getAppID());
        Thread t = new Thread(this,"GroupChangeObserver");
        t.start();
    }
    
    public GroupChangeObserver(String args[])
    {
        super();
        initialize(this);
        setSphereApp(this);
		setAppName("GroupChangeObserver");
        eventQueue = new PriorityBlockingQueue<Event>(100);
        Event evt = new Event();
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());            
        evt.attachment = ed;
        sendMyEvent(evt);
        System.out.println("Starting app with ID: " + getAppID());
        Thread t = new Thread(this,"GroupChangeObserver");
        t.start();
    }
    
    public void queueEvent(Event evt)
    {
		if (logEventQueued(evt)){
			// logging trace for analyzer
	        synchronized(eventQueue) {
	            eventQueue.offer(evt);
	            eventQueue.notifyAll();
	        }
		}
    }
    
    public int [] getEventInterest()
    {
        return new int[] {EventType.MEMBERSHIP, EventType.APPLICATION};
    }

    public String[] getUserInterest()
    {
        return new String[] {"MediaView"};
    }
    
    public void run()
    {
        Event evt;
        int counter = 0;
        String currLoc = "";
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
                System.out.println("GCO: " + evt.eventproducer + "," + evt.sourcesphere + "," + evt);
                if(evt.getTypeVal() == EventType.MEMBERSHIP)
                {
                    if(currLoc.equals("") && !evt.sourcesphere.toString().contains("UCLA"))
                        currLoc = evt.sourcesphere.toString();
                    if(evt.getSubTypeVal() == EventSubType.UNREGISTER &&
                            evt.sourcesphere.toString().equals(currLoc))
                    {
                        leave = System.currentTimeMillis();
                        startMeasuring = true;
                    }
                    else if(evt.getSubTypeVal() == EventSubType.REGISTER &&
                            !evt.sourcesphere.toString().equals(currLoc))
                    {
                        if(startMeasuring)
                        {
                            join = System.currentTimeMillis();
                            currLoc = evt.sourcesphere.toString();
                        }
                    }
                }
                else if(evt.getTypeVal() == EventType.APPLICATION)
                {
                    if(evt.getUserType().equals("MediaView") && startMeasuring)
                    {
                        Vector vatch = (Vector) evt.getAttachment();
                        if(vatch.elementAt(1) == null)
                        {
                            if(currLoc.equals(""))
                                currLoc = evt.eventproducer.toString();
                            if(currLoc.equals(evt.eventproducer.toString()))
                                stop = System.currentTimeMillis();
                        }
                        else
                        {
                            if(!currLoc.equals(evt.eventproducer.toString()))
                            {
                                currLoc = evt.eventproducer.toString();
                                start = System.currentTimeMillis();
                            }
                            System.err.println("Audio Stop Time: " + (stop-leave));
                            System.err.println("Rejoin Time: " + (join-stop));
                            System.err.println("Audio Start Time: " + (start-join));
                            System.err.println("Total Transition Time: " + (start-leave));
                            counter++;
                            if(counter == iterations)
                                break;
                        }
                    }
                }
            }
        }
    }
    
    public static void main(String args[])
    {
        new GroupChangeObserver();
    }
}