package panoply.apps.vote;

import java.io.File;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.Vector;
import java.util.Hashtable;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;
import panoply.sphere.SpherePrefs;
import panoply.event.*;
import panoply.event.scopes.TtlEventScope;
import panoply.apps.vote.MediaPrefs;

public class Voter extends SphereApp implements Runnable {
	
	static Voter aVoter = null;
	MediaPrefs mprefs;
	Hashtable<String,String> mediaMap = new Hashtable<String,String>();
	PriorityBlockingQueue<Event> eventQueue;
	
	public int[] getEventInterest() {
		return new int[] {EventType.APPLICATION};
	}
	
	public String[] getUserInterest() {
		return new String[] {"Vote"};
	}
	
	public void queueEvent(Event evt){
		System.err.println("Queueing Event...");
		synchronized(eventQueue){
			eventQueue.offer(evt);
			eventQueue.notifyAll();
		}
	}
	
	public Voter() {
		super();
		initialize(this);
		setSphereApp(this);
		setAppName("Voter");
		
		// build up our mediaPrefs
		// this is needed to fill out ballot based on our preferences
		mprefs = new MediaPrefs();
		initializeMediaMap(SpherePrefs.getProperty("MediaDir","MediaDir"));
        mprefs.addMedia(mediaMap);
		
        // register our interests
		Event evt = new Event();
		evt.setType(EventType.EVENT);
		evt.setSubType(EventSubType.REGISTER);
		EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());
		evt.attachment = ed;
		sendMyEvent(evt);
		
		eventQueue = new PriorityBlockingQueue();
		
		Thread t = new Thread(this, "Voter");
		t.start();
	}
	
	public static void main(String[] args) {
		aVoter = new Voter();
	}
	
	public void run() {
		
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
				if (evt.getSubTypeVal() == EventSubType.REQUEST)
					if (evt.getUserType().equals("Vote"))
					handleVoteRequest(evt);
			}
		}
		
	}
	
	protected void handleVoteRequest(Event evt) {
		System.out.println("Vote request received by voter!");
		
		Vector<String> ballot = (Vector<String>) evt.attachment;
		System.out.println("Ballot contains: " + (Vector<String>) evt.attachment);
		
		Hashtable<String,Integer> filledBallot = mprefs.fillOutBallot(ballot, 100);
		
		System.out.println("We'll send back these results: ");
		System.out.println(filledBallot);
		
		Event voteResponse = new Event();
		voteResponse.setType(EventType.APPLICATION);
		voteResponse.setSubType(EventSubType.RESPONSE);
		voteResponse.setUserType("Vote");
		voteResponse.setScope(new TtlEventScope(1));
		voteResponse.setAttachment(filledBallot);
		
		evt.resetVisit();
		DirectedEvent de = new DirectedEvent(voteResponse, SphereID.extractPath(evt.getPath()));
		sendMyEvent(de, evt);
	}
	
    void initializeMediaMap(String mediaDir) {
        
        File mediaDirFile = new File(mediaDir);
        if(!mediaDirFile.isDirectory()) {
            System.out.println(mediaDirFile + " is not a directory! Exiting...");
            System.exit(1);
        }
        
        File files[] = mediaDirFile.listFiles();
        
        for(int i = 0;i<files.length;i++) {
            if(files[i].isDirectory()) 
                initializeMediaMap(files[i].getAbsolutePath());
            else
                mediaMap.put(files[i].getName(),mediaDir+File.separatorChar +files[i].getName());
            
        }
        
    }
}
