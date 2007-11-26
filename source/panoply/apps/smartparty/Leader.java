package panoply.apps.smartparty;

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
import panoply.utils.debug.Debug;

public class Leader extends SphereApp implements Runnable {
	
	public static int SUGGESTIONTIMEOUT = 2500; //time to wait for responses from SPUDAs
												// this time is used for balloting and each round of voting
	static String moduleName = "Leader";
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
		return new String[] {SmartPartyConstants.voteForNextSong, SmartPartyConstants.mediaSuggestion, SmartPartyConstants.mediaVote};
	}
	
	public static void main(String args[]) {
		aLeader = new Leader();
	}
	
	public void run() {
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"Run method of Leader.");
		while(true) {
			synchronized(eventQueue){
				Event evt = eventQueue.poll();
				
				if (evt == null) {
					// handle anything that needs handling
					
					if (waitingForSuggestions && suggestionsReady){
						handleMediaSuggestions(null);
						continue;
					}
					if (waitingForVotes && votesReady){
						handleMediaVoteEvent(null);
						continue;
					}
					
					try {
						eventQueue.wait(500);
					} catch(InterruptedException e){}
				} else {
					if (evt.getTypeVal() == EventType.APPLICATION) {
						if (evt.getUserType().equals(SmartPartyConstants.voteForNextSong)){
							if(Debug.on) Debug.println(moduleName,Debug.INFO,"Handling VoteForNextSong event.");
							handleVoteForNextSongEvent(evt);
							if(Debug.on) Debug.println(moduleName,Debug.INFO,"Handled VoteForNextSong event.");
						}
						else if (evt.getUserType().equals(SmartPartyConstants.mediaSuggestion)){
							if(Debug.on) Debug.println(moduleName,Debug.INFO,"Handlng MediaSuggestion event.");
							handleMediaSuggestions(evt);
							if(Debug.on) Debug.println(moduleName,Debug.INFO,"Handled MediaSuggestion event.");
						}
						else if (evt.getUserType().equals(SmartPartyConstants.mediaVote)) {
							if(Debug.on) Debug.println(moduleName,Debug.INFO,"Handling MediaVote event.");
							handleMediaVoteEvent(evt);
							if(Debug.on) Debug.println(moduleName,Debug.INFO,"Handled MediaVote event.");
						}
					}
					else if(Debug.on) Debug.println(moduleName,Debug.WARNING,"Leader received unhandled event of user type: " + evt.getUserType());
				}
			}
		}
	}
	
	// takes an incoming request for a new song
	// sends out MediaSuggestionEvent
	// taken from panoply.apps.smartparty.SmartPartyLocationApplication
	protected void handleVoteForNextSongEvent(Event evt) {
		
		// we only handle REQUESTs
		if (evt.getSubTypeVal() != EventSubType.REQUEST)
			return;
		
		if (voteInProgress) {
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"Recieved another REQUEST,VoteForNextSong: voteInProgress");
			return;
		}

		voteInProgress = true;
		
		evt.resetVisit();
		requestorPath = SphereID.extractPath(evt.getPath());
					
		results = new SortedVector<RatedContent>();
		
		history = (Hashtable) evt.attachment;
		MediaSuggestionEvent msr = new MediaSuggestionEvent(history, 0);
		msr.setScope(new TtlEventScope(2));
		
		sendMyEvent(msr);
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"Sent MediaSuggestion event!");
		
		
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

	protected void handleMediaSuggestions(Event mediaSuggestionEvent) {
		
		// we don't care if we're not waiting for suggestions.
		if (!waitingForSuggestions || !voteInProgress)
			return;
		
		// we only handle responses.
		if (mediaSuggestionEvent != null && mediaSuggestionEvent.getSubTypeVal() != EventSubType.RESPONSE)
			return;
		
		if (mediaSuggestionEvent == null) { //timer completed
			if (results.size() == 0) {
				if(Debug.on) Debug.println(moduleName,Debug.INFO,"No suggestions on ballot.");
				
				//respond with no suggestion
				sendVoteWinner(false);
				
				//reset state
				suggestionsReady = false;
				waitingForSuggestions = false;
				voteInProgress = false;
				return;
			}
			
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"We have " + results.size() + " suggestions on ballot.");
			try{
				out.write("We have " + results.size() + " suggestions on ballot." );
				out.newLine();
			} catch (IOException e) {}
			
			// done waiting for suggestions for ballot.
			suggestionsReady = false;
			waitingForSuggestions = false;
			
			//if there is only one song on the ballot, it's the automatic winner
			//no need to take a vote on that.
			if (results.size() == 1) {
				sendVoteWinner(true);
				return;
			}
			
			sendVoteRefresh();
			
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
			if(Debug.on) Debug.println(moduleName,Debug.INFO, "Recieved a suggestion response!");
			assert(mediaSuggestionEvent.attachment!=null);
			MediaSuggestion ms = (MediaSuggestion) mediaSuggestionEvent.attachment;
			
			assert(ms.getSuggestionAt(0)!=null);
			RatedContent rc = new RatedContent(ms.getSuggestionAt(0),0);
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"Suggestion was " + ms.getSuggestionAt(0));
			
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
		evt.setUserType(SmartPartyConstants.mediaVote);
		evt.setScope(new TtlEventScope(2));
		evt.attachment = ballot;
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"Ballot is: " + ballot);
		
		try{
			out.write("Ballot is: " + ballot);
			out.newLine();
		} catch (IOException e) {}
		
		sendMyEvent(evt);		
	}
	
	protected void handleMediaVoteEvent(Event voteResponse) {
		
		// We don't care if we weren't waiting on votes.
		if (!waitingForVotes || !voteInProgress)
			return;
		
		// we only care about responses.
		if (voteResponse!= null && voteResponse.getSubTypeVal() != EventSubType.RESPONSE)
			return;
		
		if (voteResponse == null) { //timer completed

			// done waiting for votes for this round.
			votesReady = false;
			waitingForVotes = false;
			
			results.reSort();
			
			if (results.size() / 2 == 1) {
				//this was the last round of voting
				//next round would wind up being a vote on one song.
				sendVoteWinner(true);
				return;
			}
			
			int newBallotSize = results.size() / 2;
			SortedVector<RatedContent> newBallot = new SortedVector<RatedContent>();
			for (int i = 0; i < newBallotSize; i++)
				newBallot.insert(results.elementAt(i));
			
			results = newBallot;
			
			sendVoteRefresh();
			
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
			
			if(Debug.on) Debug.println(moduleName,Debug.INFO,results.toString());
			try{
				out.write(results.toString());
				out.newLine();
			} catch (IOException e) {}
		}
			
	}
	
	protected void sendVoteRefresh() {
		// let SPLA know that we're still alive and kickin
		// Send back event saying we're not dead
		Event evt = new Event();
		evt.setType(EventType.APPLICATION);
		evt.setSubType(EventSubType.REFRESH);	
		evt.setUserType(SmartPartyConstants.voteForNextSong);
		evt.setScope(new TtlEventScope(0));
		
		DirectedEvent de = new DirectedEvent(evt, requestorPath);
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"Sending VoteForNextSong refresh to show Leader is alive.");
		sendMyEvent(de);
	}

	protected void sendVoteWinner(boolean winnerExists) {
		
		MediaSuggestion ms;
		if (winnerExists){
			Vector<String> winner = new Vector<String>();
			winner.add(results.elementAt(0).getName());
			ms = new MediaSuggestion(winner, getLocalSphereID(), 0);
			
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"Winner in vote is: " + winner.elementAt(0));
			
			try{
				out.write("Winner is: " + winner.elementAt(0));
				out.newLine();
				out.flush();
				fstream.flush();
			} catch (IOException e) {}
		}else{
			ms = null;
			
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"Winner does not exist, ballot was empty.");
		}
		Event evt = new Event();
		evt.setType(EventType.APPLICATION);
		
		if (winnerExists)
			evt.setSubType(EventSubType.RESPONSE);
		else
			evt.setSubType(EventSubType.FAILURE);	
		
		evt.setUserType(SmartPartyConstants.voteForNextSong);
		evt.setAttachment(ms);
		evt.setScope(new TtlEventScope(0));
		
		DirectedEvent de = new DirectedEvent(evt, requestorPath);
		sendMyEvent(de);
		
		voteInProgress = false;
		requestorPath = null;
		results = null;
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"State reset, ready for next VoteForNextSong.");
	}
}
