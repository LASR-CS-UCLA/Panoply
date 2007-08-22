package panoply.apps;

import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;
import panoply.event.*;
import panoply.iface.Interface;
import panoply.sphere.*;
import panoply.utils.*;

public class WiFiTestApp extends SphereApp implements Runnable {
	
	
	PriorityBlockingQueue queue = new PriorityBlockingQueue();
	
	public WiFiTestApp() {
	    super();
        initialize(this);
        setSphereApp(this);
		setAppName("WiFiTestApp");
		//try { Thread.sleep(2000); } catch (InterruptedException ie) {}
		Thread interfaceThread = new Thread(sphereappname + ": InterfaceThread") {
			public void run() {
				EventMatcher ed = EventMatcher.createEventMatcher(new int[] {EventType.EXTERNAL}, null);            
		        sendMyEvent (new RegistryEvent(ed));
				
				//localsphere.flushEvents();
		       // Interface.createAndStart();
			}
			
		};
		interfaceThread.start();
		
		new Thread(this).start();
	}
	
	
	@Override
	public void queueEvent(Event evt) {
		logEventQueued(evt);		// logging trace for analyzer
		synchronized(queue) {
			queue.offer(evt);
			queue.notifyAll();
		}
		
	}
	
	public void run() {
		System.out.println("WiFiTestApp running");
		while(true) {
			synchronized(queue) {
				Event evt = (Event) queue.poll();
				if(evt == null) {
					try {
						queue.wait();
					} catch(InterruptedException ie) {}
				} else {
					
					if(evt.getTypeVal() == EventType.EXTERNAL) {
						System.out.println(evt);
						//PanoplyTraceLogger.logPanoplyEvent(evt,0);	
					}
				}
			}
		
		}
		//check queue for incoming events
	}
	
	public static void main(String args[]) {
		WiFiTestApp spma = new WiFiTestApp();
	}
}
