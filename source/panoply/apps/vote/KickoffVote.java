package panoply.apps.vote;

import java.util.Hashtable;
import panoply.sphere.*;
import panoply.event.*;
import java.util.concurrent.PriorityBlockingQueue;
import panoply.apps.smartparty.MediaSuggestion;

/* purpose of this class is to start the vote process once
 * eventually it will listen for a response as well
 * 
 * code similar to this will be included in SPLA on completion of vote app
 */

public class KickoffVote extends SphereApp implements Runnable{
	/**
	 * @param args
	 */
	
	static KickoffVote kv = null;
	PriorityBlockingQueue<Event> eventQueue;
	boolean waitingForResult = false;
	
	public KickoffVote(){
		super();
		initialize(this);
		setSphereApp(this);
		setAppName("KickoffVote");
		
		eventQueue = new PriorityBlockingQueue();
		
		Event evt = new Event();
		evt.setType(EventType.EVENT);
		evt.setSubType(EventSubType.REGISTER);
		EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());
		evt.attachment = ed;
		sendMyEvent(evt);
		
		System.out.println("Starting from sphere: " + getLocalSphereID().getReadablename());
		Thread t = new Thread(this, "KickoffVote");
		t.start();
	}
	
   public void queueEvent(Event evt)
    {
        synchronized(eventQueue) 
        {
            eventQueue.offer(evt); 					//Send evt into the queue
            eventQueue.notifyAll(); 				//Wake up threads 
        }
    }
	
	public static void main(String[] args) {
		// TODO Auto-generated method stub
		kv = new KickoffVote();
	}
	
	public void run() {
		System.out.println("KickoffVote started!");
		sendVoteEvent();
		
	while(true) {
			
			try{
				Thread.sleep(1000);
				
			} catch (InterruptedException e){}
			
			Event evt;
			evt = eventQueue.poll();
			if (evt == null) {
				try {
					synchronized(eventQueue){
						if(eventQueue.peek() == null)
							System.err.println("Waiting on eventQueue.");
							eventQueue.wait();
					}
				} catch(InterruptedException e){}
			}
			else if (evt.getTypeVal() == EventType.APPLICATION) {
				if (evt.getSubTypeVal() == EventSubType.RESPONSE)
					if (evt.getUserType().equals("VoteForNextSong"))
					handleVoteResponse(evt);
			}
		}
	}
	
	protected void sendVoteEvent(){
		Event ve = new Event();
		ve.setType(EventType.APPLICATION);
		ve.setSubType(EventSubType.REQUEST);
		ve.setUserType("VoteForNextSong");
		
		// attach empty history
		Hashtable history = new Hashtable();
		ve.attachment = history;
		
		sendMyEvent(ve);
		System.out.println("VoteForNextSong event sent!");
	}
	
	protected void handleVoteResponse(Event evt) {
		if (evt == null)
			return;
		MediaSuggestion ms = (MediaSuggestion) evt.attachment;

		
		System.out.println("KickoffVote received result!");
		System.out.println(ms.getSuggestionAt(0));
	}
	
	public int [] getEventInterest() {
		return new int[] {EventType.APPLICATION};
	}
	
	public String [] getUserInterest() {
		return new String[] {"VoteForNextSong"};
	}
}
