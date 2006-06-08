package panoply.apps;

import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;
import panoply.event.DirectedEvent;
import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.MembershipQueryEvent;
import panoply.event.MembershipQueryResponse;
import panoply.event.RegistryEvent;
import panoply.iface.Interface;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;
import panoply.sphere.SpherePrefs;
import panoply.utils.StringOps;

public class SmartPartyMasterApplication extends SphereApp implements Runnable {
	
	
	PriorityBlockingQueue queue = new PriorityBlockingQueue();
	
	public SmartPartyMasterApplication() {
	    super();
        initialize(this);
        setSphereApp(this);
		setAppName("SmartPartyMasterApplication");
		//try { Thread.sleep(2000); } catch (InterruptedException ie) {}
		Thread interfaceThread = new Thread(sphereappname + ": InterfaceThread") {
			public void run() {
				EventMatcher ed = EventMatcher.createEventMatcher(new int[] {EventType.MEMBERSHIP}, new String[] {"MediaControl"});            
				localsphere.deliverEvent(new RegistryEvent(ed));
				//localsphere.flushEvents();
		        Interface.createAndStart();
			}
			
		};
		interfaceThread.start();
		
		new Thread(this).start();
	}
	
	
	@Override
	public void queueEvent(Event evt) {
		synchronized(queue) {
			queue.offer(evt);
			queue.notifyAll();
		}
		
	}
	
	public void run() {
		 /* -Find specified Location spheres
		  * -Verify that they have appropriate media services
		  * -launch new instances of SPULA in each sphere*/
		
		boolean receivedMQR = false;
		String locations[] = StringOps.parseSerialArray(SpherePrefs.getProperty("PartyLocations",""));
		
		Vector partyLocations = new Vector();
		for(int i = 0;i<locations.length;i++) {
			System.out.println("Looking for " + locations[i]);
			partyLocations.add(locations[i]);
		}
		
		MembershipQueryEvent mqe = new MembershipQueryEvent();
		localsphere.deliverEvent(mqe);
		
		
		while(!receivedMQR) {
			synchronized(queue) {
				Event evt = (Event) queue.poll();
				if(evt == null) {
					try {
						queue.wait();
					} catch(InterruptedException ie) {}
				} else {
					
					if(evt.getTypeVal() == EventType.MEMBERSHIP) {
						if(evt.getSubTypeVal() == EventSubType.RESPONSE) {
								receivedMQR = true;
							
								SphereHandle [][]relations = (SphereHandle[][]) evt.attachment;
								
									for(int j = 0; j<relations[1].length; j++) {
										//System.out.println("Relation ("+i+","+j+"): "+relations[1][j]);
										if(partyLocations.contains(relations[1][j].getSphereid().getReadablename())) {
											System.out.println("Found party location " + relations[1][j].getSphereid().getReadablename());
											DirectedEvent de = new DirectedEvent(new Event(),new SphereID[] {relations[1][j].getSphereid()});
											localsphere.deliverEvent(de);
										}
										else
											System.out.println("Location " + relations[1][j].getSphereid().getReadablename() + " not a party location.");
									}
								
								}
						}
					
					}
				}
			}
		
		
		 /* Wait for incoming users
		 * 		-negotiate
		 * 		-provide map
		 * 		-maintain cxn
		 * 
		 *  -- also wait for new incoming locations that are 
		 *     participating in the party
		 *     
		 * Fair queuing of MediaResponses? How to handle?
		 */ 

		while(true) {
			synchronized(queue) {
				Event evt = (Event) queue.poll();
				if(evt == null) {
					try {
						queue.wait();
					} catch(InterruptedException ie) {}
				} else {
					
					if(evt.getTypeVal() == EventType.MEMBERSHIP) {
						System.out.println("Received a MEMBERSHIP event");
					}
				}
			}
		
		}
		//check queue for incoming events
	}
	
	public static void main(String args[]) {
		SmartPartyMasterApplication spma = new SmartPartyMasterApplication();
	}
}
