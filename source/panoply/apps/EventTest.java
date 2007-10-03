
package panoply.apps;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutput;
import java.io.ObjectOutputStream;
import java.net.URL;
import java.util.Enumeration;
import gnu.io.*;
import panoply.apps.smartparty.SmartPartyConstants;
import panoply.apps.smartparty.SmartPartyMasterApplication;
import panoply.event.*;
import panoply.event.scopes.TtlEventScope;
import panoply.iface.*;
import panoply.sphere.Sphere;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;


public class EventTest extends SphereApp implements Runnable {
    boolean sender = false;
    int count = 0;
	private long startTime;
	
	public EventTest() {
		this(true);
	}
    public EventTest(boolean eventSender) {
        super();
        System.out.println("in constructor");
        if(eventSender) this.sender = true;
        initialize(this);
        setSphereApp(this);
        //overrideProducerReset();
		setAppName(this.getClass().getCanonicalName());
		 EventMatcher ed = EventMatcher.createEventMatcher(new int[] {
	                EventType.APPLICATION}, new String[] {
	        "EventTest"});            
	        sendMyEvent (new RegistryEvent(ed)); 
	    //System.out.println("AppOverhead:"+(System.currentTimeMillis()-Sphere.appLaunchTime));
	    //Sphere.appLaunchTime = -1;
	    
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
 	    for(int i = 0; i<5 ; i++) {
			System.out.println(System.currentTimeMillis());
			try { Thread.sleep(1000); } catch (InterruptedException ie) {}
 	    }
		
		if(sender) {
			System.out.println("I am the sender!");
			while(true) {
				System.out.println(System.currentTimeMillis());
				for(int i = 0 ; i<1000; i++) {
				//if(i%100 == 0) System.out.println("Sending event " + i);
				//Event testEvent = new Event(new EventType(EventType.STATE),new EventSubType(EventSubType.START));
				Event testEvent = new Event(new EventType(EventType.APPLICATION),"EventTest");
				//testEvent.eventproducer = new SphereID("foo",false);
				testEvent.setScope(new TtlEventScope(2));
				sendMyEvent(testEvent);
				}
				System.exit(0);
			}
		}
			
      
	 }
	
	 
    private void printEventSize(Event testEvent) {
    	byte [] ba = null;
    	
    	try { 
    		ByteArrayOutputStream baos = new ByteArrayOutputStream();
    		ObjectOutputStream oos = new ObjectOutputStream(baos);
    		oos.writeObject(testEvent);
    		oos.close();
    		ba = baos.toByteArray();
    		System.out.println(ba.length);
    	} catch (IOException ioe) {
    		
    	}
		
	}

	@Override
	public void queueEvent(Event evt)  {
    		if(count == 0) {
    			startTime = System.currentTimeMillis();
    			System.out.println("Receiving events");
    			//System.out.println(System.currentTimeMillis());
    		}
    		count++;
    		
			if(count == 1000) {
				System.out.println("AppEventTime:"+(System.currentTimeMillis()));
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
