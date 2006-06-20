package panoply.apps.smartparty;


import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;
import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.MembershipQueryEvent;
import panoply.event.RegistryEvent;
import panoply.iface.Interface;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereHandle;
import panoply.sphere.SpherePrefs;

public class SmartPartyLocationApplication extends SphereApp implements Runnable {
	PriorityBlockingQueue queue;
	
	public SmartPartyLocationApplication() {
		super();
		initialize(this);
		setSphereApp(this);
		setAppName("SmartPartyLocationApplication");
		queue = new PriorityBlockingQueue();
		EventMatcher ed = EventMatcher.createEventMatcher(new int[] {EventType.MEMBERSHIP}, new String[] {"SPLASuggestion","SPLAVote","SPLAMediaPush"});            
		localsphere.queueEvent(new RegistryEvent(ed));
		queue = new PriorityBlockingQueue();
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
		Vector members = new Vector();
		/*
		 * Wait for Users 
		 * If # of users > 0:
		 * 		1: ask users for song sugesstions
		 * 		Pick a suggestion S
		 * 		Check cache for availability of S
		 * 		Ask SPMA for S by sending MediaQueries to SPMA
		 * 		Wait:
		 * 			if waittimer expires, loop back to 1
		 * 		Process Media Response:
		 * 			If Response = Failed, then loop back to 1
		 * 			Send ACK back with receving info (URL of ftp source)
		 * 		Wait for file to be sent
		 * 		Verify songs:
		 * 			MP3 format
		 * 		Cache songs 
		 * 		Play media 
		 * 		Register successful activity
		 * 
		 * 
		 */

		//determine if we have any users
		boolean receivedMQR = false;
		MembershipQueryEvent mqe = new MembershipQueryEvent();
		localsphere.queueEvent(mqe);

		while(true) {
			synchronized(queue) {
				Event evt = (Event) queue.poll();
				if(evt == null) {
					try {
						queue.wait(5000);
					} catch(InterruptedException ie) {
						System.out.println("Wait interrupted");
					}
				} else {
					System.out.println("Got an event");
					if(evt.getTypeVal() == EventType.MEMBERSHIP) {
						if(evt.getSubTypeVal() == EventSubType.RESPONSE) {
							receivedMQR = true;
							
							SphereHandle [][]relations = (SphereHandle[][]) evt.attachment;
							for(int i = 0;i<relations.length;i++)
							for(int j = 0; j<relations[1].length; j++) { 
								if(!members.contains(relations[1][j]))
									members.add(relations[1][j]);
								System.out.println("Members : " + members.size());
								//System.out.println("Relation ("+i+","+j+"): "+relations[i][j]);
							}
						} else if(evt.getSubTypeVal() == EventSubType.REGISTER) {
							System.out.println("Found a member");
							members.add(evt.getAttachment());
							System.out.println("Members : " + members.size());
						}
						else if (evt.getSubTypeVal() == EventSubType.UNREGISTER) {
							members.remove(evt.getAttachment());
							System.out.println("Members : " + members.size());
						}
					}
					if(members.size()>0)
						SmartPartyUtils.playRemoteAudio("/mnt/*mp3",SpherePrefs.getProperty("AudioOutputDevice"));

				}
			}
		}
//		System.out.println("SPULA exiting");
	}
}
