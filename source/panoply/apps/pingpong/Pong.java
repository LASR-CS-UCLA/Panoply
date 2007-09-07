package panoply.apps.pingpong;


import java.util.concurrent.PriorityBlockingQueue;
import panoply.event.*;
import panoply.sphere.SphereApp;


public class Pong extends SphereApp implements Runnable 
{
	PriorityBlockingQueue<Event> eventQueue;
	static Pong pon = null;	
    public Pong()
    {
        super();
        initialize(this);
        setSphereApp(this);
        setAppName("Pong");
        Event evt = new Event();
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        eventQueue = new PriorityBlockingQueue();
        EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());            
        evt.attachment = ed;
        sendMyEvent(evt);
        Thread t = new Thread(this,"Pong");
    	t.start();
    }
    public static void main(String args[]) 
    {
        pon = new Pong();
    } 
    public void queueEvent(Event evt)
    {
    	System.out.println("***queueEvent method");
        synchronized(eventQueue) 
        {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
        }
    }
    
    public int [] getEventInterest()
    {
        return new int[] {EventType.APPLICATION};
    }

    public String[] getUserInterest()
    {
        return new String[] {"Ping"};
    }
    
    protected void sendPongEvent() 
    {
        Event pongevent = new Event();
        pongevent.setType(EventType.APPLICATION);
        pongevent.setUserType("Pong");
        System.out.println("about to send pong event");
        sendMyEvent(pongevent);
        System.out.println("sent pong event");
    }
    
    public void run()
    { System.out.println("run method");
       	while (true) 
       	{
       		System.out.println("about to send pong event");
    		sendPongEvent();
    		System.out.println("sent pong event");
    		try 
    		{
    			System.out.println("about to sleep");
    			Thread.sleep(1000);
    			System.out.println("woke up");
			} catch (InterruptedException ie) { }
    		
			System.out.println("about to create evnt");
            Event evnt;
            
            System.out.println("about to poll");
            evnt = eventQueue.poll();
            System.out.println("just polled queue");
            
            if(evnt == null)
            { //nothing in the queue
                try
                {
                    synchronized(eventQueue)
                    {
                    	System.out.println("about to wait");
                        if(eventQueue.peek() == null)
                            eventQueue.wait();
                    }
                } catch (InterruptedException e) {} 
                continue; 
            } 
            else
            {
                if(evnt.getTypeVal() == EventType.APPLICATION)
                {
                    if(evnt.getUserType().equals("Ping"))
                    {
                        System.out.println("Receiving a Ping");
                    }
                }
            }
        
    	}
    }
}
