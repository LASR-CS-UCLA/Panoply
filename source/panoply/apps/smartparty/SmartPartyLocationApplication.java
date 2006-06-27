package panoply.apps.smartparty;


import java.util.LinkedList;
import java.util.Queue;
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
	public static int QUEUESIZE = 2;//keep two songs in the queue
	LinkedList songs = new LinkedList();
	long time = 0;
	boolean waitingForSuggestions = false;
	boolean waitingForSearchResults = false;
	boolean waitingForDeliveryResponse = false;
	boolean needsNewSong = false;
	Vector members = new Vector();
	
	public SmartPartyLocationApplication() {
		super();
		initialize(this);
		setSphereApp(this);
		setAppName("SmartPartyLocationApplication");
		queue = new PriorityBlockingQueue();
		EventMatcher ed = EventMatcher.createEventMatcher(new int[] {EventType.MEMBERSHIP}, new String[] {"SPLASuggestion","SPLAVote","SPLAMediaPush"});            
		localsphere.queueEvent(new RegistryEvent(ed));
		queue = new PriorityBlockingQueue();
		AudioPlayingThread apt = new AudioPlayingThread(this);
		new Thread(apt).start();
		new Thread(this).start();
	}
	
	
	@Override
	public void queueEvent(Event evt) {
		synchronized(queue) {
			queue.offer(evt);
			queue.notifyAll();
		}
	}
	
	 /* Wait for Users 
	 * If # of users > 0:
	 * 		1: ask users for song sugesstions
	 * 		"MediaSuggestion" Event
	 * 			-REQUEST
	 * 			-RESPONSE
	 * 		"MediaSearch" Event
	 *			-REQUEST
	 *			-RESPONSE
	 *		"MediaDelivery" Event
	 * 			-REQUEST
	 * 			-RESPONSE
	 *		Gather suggestions in a time window 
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


	
	public void run() {
		
		
		boolean receivedMQR = false;		
		
		//determine if we have any users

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
						}
						handleMembershipEvent(evt);
					}
				}
			}
		}
	}

						//Generate MediaSuggestion request
						//set a flag indicating we're collecting suggestions
						//set a timer recording beginning of suggestion gathering
						
		
		public void handleMembershipEvent(Event evt) {
			if(evt.getSubTypeVal() == EventSubType.RESPONSE) {	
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
	
		public void requestMediaSuggestions() {
			
		}
		
		public void handleMediaSuggestions(Event mediaSuggestionEvent) {
			
			
		}
		
		public void requestMediaSearch() {
				
		}
		
		public void handleMediaSearchResponse(Event mediaSearchResponse) {
			
		}
		
		public void requestMediaDelivery() {
			
		}
		
		public void handleMediaDeliveryResponse(Event mediaDeliveryResponse) {
			
		}
}

class AudioPlayingThread implements Runnable {
	SmartPartyLocationApplication spla;
	
	public AudioPlayingThread(SmartPartyLocationApplication spla) {
		this.spla = spla;	
	}
	
	public void run() {
		while(true) {
			try {
				Thread.sleep(1000);
			} catch (InterruptedException ie) { }
			if(spla.members.size()>0 && spla.songs.size()<SmartPartyLocationApplication.QUEUESIZE) {
				spla.needsNewSong = true;
				//Alert the SPLA that we need songs in the queue
				synchronized(spla.queue) {
					spla.queue.notifyAll();
				}
			}
			if(spla.members.size()>0 && !spla.songs.isEmpty()) {
				String nextSong = (String) spla.songs.getFirst();
				SmartPartyUtils.playRemoteAudio(nextSong,SpherePrefs.getProperty("AudioOutputDevice"));
			}
		}
	}
}
