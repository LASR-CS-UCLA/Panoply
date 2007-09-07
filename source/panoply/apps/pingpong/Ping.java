package panoply.apps.pingpong;

import java.util.concurrent.PriorityBlockingQueue;
import panoply.event.*;
import panoply.sphere.SphereApp;

public class Ping extends SphereApp implements Runnable 
{
	/*
	 *    07-10-2007
	 */
	PriorityBlockingQueue<Event> eventQueue; 		//Create Priority Blocking Queue of type Event objects
	static Ping pin = null; 						//Create ping object that currently isn't in use
	
    public Ping()
    {
        super();
        initialize(this);
        setSphereApp(this);
        setAppName("Ping"); 						//Set name to "Ping"
        Event evt = new Event(); 					//Allocate space for new object of type Event
        evt.setType(EventType.EVENT); 				//Set eventtype to type EVENT
        evt.setSubType(EventSubType.REGISTER); 		//Set event subtype to type REGISTER
        EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest()); 
										        	//Create object of type EventMatcher
										        	//set eventinterest and userinterest                                                                                          
        evt.attachment = ed; 						//set new eventmatcher object as attachment for Event
        eventQueue = new PriorityBlockingQueue(); 	//Allocate space for eventqueue
        sendMyEvent(evt); 							//Send evt to the sphere 
        System.out.println("Starting from sphere: " + getLocalSphereID().getReadablename()); //Output to determine which sphere Ping is running from
        Thread t = new Thread(this,"Ping");			//Create a new thread
        t.start(); 									//Start the thread
    }
    public static void main(String args[]) 
    {
        pin = new Ping(); 							//Create a new Ping object
    }  
    public void queueEvent(Event evt)
    {
    	System.out.println("***Entering queueEvent");
        synchronized(eventQueue) 
        {
            eventQueue.offer(evt); 					//Send evt into the queue
            eventQueue.notifyAll(); 				//Wake up threads 
            System.out.println("notified");
        }
    }
    
    public int [] getEventInterest()
    {
    	return new int[] {EventType.APPLICATION}; 
    }

    public String[] getUserInterest()
    {
        return new String[] {"Pong"};
    }
    
    protected void sendPingEvent() 
    {
        Event pingevent = new Event(); 				//Create new event named pingevent
        pingevent.setType(EventType.APPLICATION); 	//Set pingevent's type to APPLICATION
        pingevent.setUserType("Ping"); 				//Set pingevent's usertype to "Ping"
        sendMyEvent(pingevent); 					//Send event to sphere
        System.out.println("Sent ping event");
    }
    
    public void run()
    { 
    	System.out.println("run method");
    	while (true)
    	{
    		System.out.println("about to send ping event");
    		sendPingEvent();
    		try   
    		{	
    			//if nothing is happening then sleep, else break
    			Thread.sleep(1000); 
			} catch (InterruptedException ie) { }
    	  	
    		Event evnt;
        
    		evnt = eventQueue.poll();
            if(evnt == null)
            { 	
            	//nothing in the queue
                try 
                {
                    synchronized(eventQueue) 
                    {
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
                	//If Ping finds a Pong event then output pong message
                    if(evnt.getUserType().equals("Pong"))
                    {
                        System.out.println("Received a Pong");
                    }
                }
            }
        
    	}	
    }
}
