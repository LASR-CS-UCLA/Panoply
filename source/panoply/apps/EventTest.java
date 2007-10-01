
package panoply.apps;

import java.net.URL;
import java.util.Enumeration;
import gnu.io.*;
import panoply.apps.smartparty.SmartPartyConstants;
import panoply.apps.smartparty.SmartPartyMasterApplication;
import panoply.event.*;
import panoply.iface.*;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;


public class EventTest extends SphereApp implements Runnable {
    boolean sender = false;
    int count = 0;
	private long startTime;
    public EventTest(boolean eventSender) {
        super();
        if(eventSender) this.sender = true;
        initialize(this);
        setSphereApp(this);
        overrideProducerReset();
		setAppName(this.getClass().getCanonicalName());
		 EventMatcher ed = EventMatcher.createEventMatcher(new int[] {
	                EventType.APPLICATION}, new String[] {
	        "EventTest"});            
	        sendMyEvent (new RegistryEvent(ed)); 
		
    	new Thread(this).start();
	}

    public void handleEvent(Event evt) {
    	System.out.println("Got event");
    }
    

    public static void main(String args[]) {
        EventTest et = null;
        System.out.println(args.length);
    	if(args.length>0)
        	et = new EventTest(true);
    	else
    		et = new EventTest(false);
	}
    
	 public void run() {
		System.out.println("EventTest running...");
 	                
		if(sender) {
			System.out.println("I am the sender!");
			while(true) {
			for(int i = 0 ; i<1000; i++) {
				//if(i%100 == 0) System.out.println("Sending event " + i);
				//Event testEvent = new Event(new EventType(EventType.STATE),new EventSubType(EventSubType.START));
				Event testEvent = new Event(new EventType(EventType.APPLICATION),"EventTest");
				testEvent.eventproducer = new SphereID("foo",false);
				sendMyEvent(testEvent);
				}	
			}
		}
			
      
	 }
	
	 
    @Override
	public void queueEvent(Event evt)  {
    		if(count == 0) {
    			startTime = System.currentTimeMillis();
    			System.out.println("Receiving events");
    		}
    		count++;
    		
			if(count == 1000) {
				System.out.println("AppEventTime:"+(System.currentTimeMillis()-startTime));
				count = 0;
			}
    }
	
    @Override
	public int [] getEventInterest() { 
        return new int[] {EventType.APPLICATION};
    }
    @Override
	public String[] getUserInterest() { 
        String interest[] = new String[1];
        interest[0] = new String("EventTest");
        return interest;
        
    }
}
