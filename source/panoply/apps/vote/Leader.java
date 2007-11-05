package panoply.apps.vote;

import java.util.concurrent.PriorityBlockingQueue;
import java.util.Hashtable;
import java.util.Vector;
import java.util.Timer;
import java.io.*;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;
import panoply.utils.WakeUpTimer;
import panoply.utils.WakeableTask;
import panoply.event.DirectedEvent;
import panoply.event.Event;
import panoply.event.EventType;
import panoply.event.EventSubType;
import panoply.event.EventMatcher;
import panoply.event.scopes.TtlEventScope;
import panoply.apps.smartparty.MediaSuggestionEvent;
import panoply.apps.smartparty.MediaSuggestion;
import panoply.utils.SortedVector;

public class Leader extends SphereApp implements Runnable {
	
	public static int SUGGESTIONTIMEOUT = 2500; //time to wait for suggestions
	
	static Leader aLeader = null;
	PriorityBlockingQueue<Event> eventQueue;
	
	boolean voteInProgress = false;
	boolean waitingForSuggestions = false;
	boolean suggestionsReady = false;
	boolean waitingForVotes = false;
	boolean votesReady = false;
	
	SphereID[] requestorPath = null;	
		//we will store the path back to the person who requested the vote here
	
	Hashtable history;
	SortedVector<RatedContent> results;
	
	
	Timer timer = new Timer("VoteLeader timer", true);
	
	FileWriter fstream = null;
	BufferedWriter out = null;
	
	
	public Leader() {
		super();
		initialize(this);
		setSphereApp(this);
		setAppName("Leader");
		Event evt = new Event();
		evt.setType(EventType.EVENT);
		evt.setSubType(EventSubType.REGISTER);
		EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());
		evt.attachment = ed;
		sendMyEvent(evt);
		
		eventQueue = new PriorityBlockingQueue();
		
	      try{
	    	    // Create file 
	    	    fstream = new FileWriter("Vote.log");
	    	    out = new BufferedWriter(fstream);
	      }catch (Exception e){//Catch exception if any
	    	      System.err.println("Exception: " + e.getMessage());
	      }
		Thread t = new Thread(this, "Leader");
		t.start();
	}
	
	public void queueEvent(Event evt){
		synchronized(eventQueue){
			eventQueue.offer(evt);
			eventQueue.notifyAll();
		}
	}

	public int [] getEventInterest() {
		return new int[] {EventType.APPLICATION};
	}
	
	public String[] getUserInterest() {
		return new String[] {"VoteForNextSong", "MediaSuggestion", "Vote"};
	}
	
	public static void main(String args[]) {
		aLeader = new Leader();
	}
	
	public void run() {
		System.out.println("Run method of Leader.");
		while(true) {
			
			try{
				Thread.sleep(1000);
				
			} catch (InterruptedException e){}
			
			Event evt;
			evt = eventQueue.poll();
			if (evt == null) {
				// handle anything that needs handling
				
				if (waitingForSuggestions && suggestionsReady)
					handleMediaSuggestions(null);
				
				if (waitingForVotes && votesReady)
					handleVoteResponse(null);
				
				try {
					synchronized(eventQueue){
						if(eventQueue.peek() == null)
							eventQueue.wait();
					}
				} catch(InterruptedException e){}
				
			}
			
			else if (evt.getTypeVal() == EventType.APPLICATION) {
				
				if (evt.getSubTypeVal() == EventSubType.REQUEST){
					
					if (!voteInProgress && evt.getUserType().equals("VoteForNextSong")) {
						handleVoteForNextSongRequest(evt);
					}
														
				} else if (evt.getSubTypeVal() == EventSubType.RESPONSE) {
					
					if (waitingForSuggestions && evt.getUserType().equals("MediaSuggestion"))
						handleMediaSuggestions(evt);
					
					else if (waitingForVotes && evt.getUserType().equals("Vote")){
						handleVoteResponse(evt);
					}
					
					else
						System.out.println("WARNING! Leader received unhandled event!");
				}
				
			}
		}
	}
	
	// takes an incoming request for a new song
	// sends out MediaSuggestionEvent
	// taken from panoply.apps.smartparty.SmartPartyLocationApplication
	protected void handleVoteForNextSongRequest(Event evt) {
		if (!voteInProgress){
			voteInProgress = true;
			
			evt.resetVisit();
			requestorPath = SphereID.extractPath(evt.getPath());
						
			results = new SortedVector<RatedContent>();
			
			history = (Hashtable) evt.attachment;
			MediaSuggestionEvent msr = new MediaSuggestionEvent(history, 0);
			msr.setScope(new TtlEventScope(2));
			
			sendMyEvent(msr);
			System.out.println("Sent MediaSuggestion request event!");
			
			
			//create a wakeup task that sets the suggestions ready flag and pings the queue
			WakeUpTimer wt = new WakeUpTimer(new WakeableTask() {
				public void waken() {
					suggestionsReady = true;
					synchronized(eventQueue) {
						eventQueue.notifyAll(); //wake the queue
						}
					}
				});
			//Schedule a timer task to ping us when timer has elapsed
			timer.schedule(wt,SUGGESTIONTIMEOUT);
			waitingForSuggestions = true;
		}
	}

	protected void handleMediaSuggestions(Event mediaSuggestionEvent) {
		if (mediaSuggestionEvent == null) { //timer completed
			if (results.size() == 0) {
				System.out.println(getLocalSphereID() + ": no suggestions on ballot.");
				
				//reset state
				suggestionsReady = false;
				waitingForSuggestions = false;
				voteInProgress = false;
				return;
			}
			
			System.out.println("We have " + results.size() + " suggestions on ballot.");
			try{
				out.write("We have " + results.size() + " suggestions on ballot." );
				out.newLine();
			} catch (IOException e) {}
			
			// done waiting for suggestions for ballot.
			suggestionsReady = false;
			waitingForSuggestions = false;
			
			if (results.size() == 1) {
				sendVoteWinner();
				return;
			}
			
			sendOutBallot();
			
			//create a wakeup task that sets the suggestions ready flag and pings the queue
			WakeUpTimer wt = new WakeUpTimer(new WakeableTask() {
				public void waken() {
					votesReady = true;
					synchronized(eventQueue) {
						eventQueue.notifyAll(); //wake the queue
						}
					}
				});
			//Schedule a timer task to ping us when timer has elapsed
			timer.schedule(wt,SUGGESTIONTIMEOUT);
			waitingForVotes = true;
			
		} else {	//add suggestion to ballot
			System.out.println(this.getLocalSphereID() + " got a suggestion response!");
			assert(mediaSuggestionEvent.attachment!=null);
			MediaSuggestion ms = (MediaSuggestion) mediaSuggestionEvent.attachment;
			
			assert(ms.getSuggestionAt(0)!=null);
			RatedContent rc = new RatedContent(ms.getSuggestionAt(0),0);
			
			//make sure we don't already have this suggestion.
			if (!results.contains(rc))
				results.insert(rc);
		}
	}
	
	protected void sendOutBallot() {
		waitingForVotes = true;
		
		
		
		Vector<String> ballot = new Vector<String>();
		for (RatedContent rc : results) {
			rc.setRating(0);
			ballot.add(rc.getName());
		}
		
		Event evt = new Event();
		evt.setType(EventType.APPLICATION);
		evt.setSubType(EventSubType.REQUEST);
		evt.setUserType("Vote");
		evt.setScope(new TtlEventScope(2));
		evt.attachment = ballot;
		System.out.println("Ballot is: " + ballot);
		
		try{
			out.write("Ballot is: " + ballot);
			out.newLine();
		} catch (IOException e) {}
		
		sendMyEvent(evt);		
	}
	
	protected void handleVoteResponse(Event voteResponse) {
		if (voteResponse == null) { //timer completed

			// done waiting for votes for this round.
			votesReady = false;
			waitingForVotes = false;
			
			results.reSort();
			
			if (results.size() / 2 == 1) {
				//this was the last round of voting
				sendVoteWinner();
				return;
			}
			
			int newBallotSize = results.size() / 2;
			SortedVector<RatedContent> newBallot = new SortedVector<RatedContent>();
			for (int i = 0; i < newBallotSize; i++)
				newBallot.insert(results.elementAt(i));
			
			results = newBallot;
			
			sendOutBallot();
			
			//create a wakeup task that sets the suggestions ready flag and pings the queue
			WakeUpTimer wt = new WakeUpTimer(new WakeableTask() {
				public void waken() {
					votesReady = true;
					synchronized(eventQueue) {
						eventQueue.notifyAll(); //wake the queue
						}
					}
				});
			//Schedule a timer task to ping us when timer has elapsed
			timer.schedule(wt,SUGGESTIONTIMEOUT);
			waitingForVotes = true;
		} else {
			
			Hashtable<String,Integer> ballot = (Hashtable<String,Integer>) voteResponse.attachment;
			
			if (ballot.size() != results.size())
				return;	//this ballot is not for this voting round... probably late response.
			
			for(String s : ballot.keySet()) {
				int thesePoints = ballot.get(s);
				
				RatedContent rc = new RatedContent(s,0);
				int i = results.indexOf(rc);
				double ourRating = results.elementAt(i).getRating();
				
				results.elementAt(i).setRating(thesePoints + ourRating);
			}
			
			System.out.println(results);
			try{
				out.write(results.toString());
				out.newLine();
			} catch (IOException e) {}
		}
			
	}
	
	protected void sendVoteWinner() {
		
		Vector<String> winner = new Vector<String>();
		winner.add(results.elementAt(0).getName());
		MediaSuggestion ms = new MediaSuggestion(winner, getLocalSphereID(), 0);
		
		try{
			out.write("Winner is: " + winner.elementAt(0));
			out.newLine();
			out.flush();
			fstream.flush();
		} catch (IOException e) {}
		
		Event evt = new Event();
		evt.setType(EventType.APPLICATION);
		evt.setSubType(EventSubType.RESPONSE);
		evt.setUserType("VoteForNextSong");
		evt.setAttachment(ms);
		
		DirectedEvent de = new DirectedEvent(evt, requestorPath);
		sendMyEvent(de);
		
		voteInProgress = false;
		requestorPath = null;
		results = null;
	}
}
