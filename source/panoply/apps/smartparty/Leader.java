package panoply.apps.smartparty;

import java.util.concurrent.PriorityBlockingQueue;
import java.util.Hashtable;
import java.util.Vector;
import java.util.Timer;
import java.io.*;
import analyzer.log.AnalyzerEventParameter;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerPreConditionWrapperObject;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereAppInterface;
import panoply.sphere.SphereID;
import panoply.sphere.SpherePrefs;
import panoply.utils.WakeUpTimer;
import panoply.utils.WakeableTask;
import panoply.event.DirectedEvent;
import panoply.event.Event;
import panoply.event.EventType;
import panoply.event.EventSubType;
import panoply.event.EventMatcher;
import panoply.event.scopes.TtlEventScope;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.CodeID;
import panoply.apps.smartparty.MediaSuggestion;
import panoply.utils.SortedVector;
import panoply.utils.debug.Debug;

public class Leader extends SphereApp implements Runnable {
	
	public static int NOMINATIONTIMEOUT = 2500; //time to wait for responses from SPUDAs
												// this time is used for balloting and each round of voting
	static String moduleName = "Leader";
	static Leader aLeader = null;
	PriorityBlockingQueue<Event> eventQueue;
	
	boolean voteInProgress = false;
	boolean waitingForNominations = false;
	boolean nominationsReady = false;
	boolean waitingForVotes = false;
	boolean votesReady = false;
	boolean useOldProtocol;
	
	SphereID[] requestorPath = null;	
		//we will store the path back to the person who requested the vote here
	
	MediaHistory history;
	SortedVector<RatedContent> results;
	
	
	Timer timer = new Timer("VoteLeader timer", true);
	
	FileWriter fstream = null;
	BufferedWriter out = null;
	
	//*********************************************************
	//************** ANALYZER logging purpose *****************
	//*********************************************************

	Object thisclassinstance = this;
	
	// the last timeout event for media search, before request media delivery
	PanoplyAnalyzerEvent analyzerEventMediaNominationTimeout = null;		
	// all media search response received, before the time out happened 
	Vector<AnalyzerObject> analyzerObjectMediaNominationResponseList = null;
	
	// the last timeout event for media search, before request media delivery
	PanoplyAnalyzerEvent analyzerEventMediaVoteTimeout = null;		
	// all media search response received, before the time out happened 
	Vector<AnalyzerObject> analyzerObjectMediaVoteResponseList = null;
	
	
	
	/*
	static Hashtable<String, Vector<AnalyzerObject>> mediaResponseEventsMap = new Hashtable();
	static Hashtable<String, PanoplyAnalyzerEvent> mediaCachingEventMap = new Hashtable();
	*/
	 

	//*********************************************************
	//************** END OF ANALYZER logging purpose **********
	//*********************************************************
	
	
	public Leader(String portnumberstr) {
		super();

		// NAM NGUYEN this line is to created bug, comment out for no bug
		// portnumberstr = null;
		
		if (portnumberstr==null) initialize(this);
		else initialize(this, Integer.parseInt(portnumberstr));
		setSphereApp(this);
		setAppName("Leader");
		Event evt = new Event();
		evt.setType(EventType.EVENT);
		evt.setSubType(EventSubType.REGISTER);
		EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());
		evt.attachment = ed;
		sendMyEvent(evt);
		useOldProtocol = SpherePrefs.getBooleanProperty("SPUseOldProtocol", true);	// maintain compatibility with nam's analyzer work with the old protocol.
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
		return new String[] {SmartPartyConstants.voteForNextSong, SmartPartyConstants.mediaVote, SmartPartyConstants.mediaNomination};
	}
	
	public static void main(String args[]) {
		aLeader = new Leader(null);
	}
	
	public void run() {
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"Run method of Leader.");
		while(true) {
			synchronized(eventQueue){
				Event evt = eventQueue.poll();
				
				if (evt == null) {
					// handle anything that needs handling
					
					if (waitingForNominations && nominationsReady){
						handleMediaNominations(null);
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
						else if (evt.getUserType().equals(SmartPartyConstants.mediaNomination)){
							if(Debug.on) Debug.println(moduleName,Debug.INFO,"Handlng MediaNomination event.");
							handleMediaNominations(evt);
							if(Debug.on) Debug.println(moduleName,Debug.INFO,"Handled MediaNomination event.");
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
	// sends out MediaNominationEvent
	// taken from panoply.apps.smartparty.SmartPartyLocationApplication
	protected void handleVoteForNextSongEvent(Event evt) {
		
		// we only handle REQUESTs
		if (evt.getSubTypeVal() != EventSubType.REQUEST)
			return;
		
		// ANALYZER
		if (PanoplyLogger.on){
			// lower level causal
			AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(evt);				
			evt.removeObjectStateLayer();		// going up one layer
			PanoplyLogger.logPanoplyEventProcessing(
					CodeID.SP_VOTE_NXT_SONG_REQ_PROCESS, evt, null, this, precondwrapper, null);
		}
		
		if (voteInProgress) {
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"Recieved another REQUEST,VoteForNextSong: voteInProgress");
			return;
		}

		voteInProgress = true;
		
		evt.resetVisit();
		requestorPath = SphereID.extractPath(evt.getPath());
					
		results = new SortedVector<RatedContent>();
		
		if (useOldProtocol)
			history = new MediaHistory((Hashtable) evt.attachment);
		else
			history = (MediaHistory) evt.attachment;
		
		// request nominations for ballot
		Event mnr = new Event();
		mnr.setType(EventType.APPLICATION);
		mnr.setSubType(EventSubType.REQUEST);
		mnr.setUserType(SmartPartyConstants.mediaNomination);
		if (useOldProtocol)
			mnr.setAttachment(history.getOldHistory());
		else
			mnr.setAttachment(history);
		mnr.setScope(new TtlEventScope(2));
		
		// ANALYZER
		AnalyzerPreConditionWrapperObject precondwrapper = null;
		if (PanoplyLogger.on){
			PanoplyLogger.logPanoplyObjectCreated(
					CodeID.SP_MEDIA_NOMINATION_REQ_CREATE,
					mnr, 		// created obj
					this, 		// creator
					evt,		// condition
					null		// no parameter
					);
			precondwrapper = new AnalyzerPreConditionWrapperObject(mnr);
			mnr.addObjectStateLayer();		// preparing to go down protocol layer
			
			// ANALYZER: reset the analyzerObjectMediaNominationResponseList 
			// for the new nomination request		
			analyzerObjectMediaNominationResponseList = new Vector<AnalyzerObject>();
		}
		
		// sendMyEvent(CodeID.SP_MEDIA_NOMINATION_REQ_SEND, mnr, null, false);
		sendMyEvent(mnr);
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"Sent MediaNomination event!");
		
		//create a wakeup task that sets the suggestions ready flag and pings the queue
		WakeUpTimer wt = new WakeUpTimer(new WakeableTask(){
			public void waken() {				
				// ANALYZER: time out event generated --> log
				if (PanoplyLogger.on){
					analyzerEventMediaNominationTimeout = PanoplyLogger.logPanoplyEventSending(
							CodeID.SP_MEDIA_NOMINATION_RES_TO,			// protocolID
							PanoplyAnalyzerEventTypes.PANOPLY_TIMEOUT,	// analyzerEventInterface
							this, 										// sender
							thisclassinstance,							// receiver
							getCausingEvent(), 							// conditionEvent
							null										// no extraParameter
							);
					
					// .logPanoplyEventSending(	
					//	CodeID.SP_MEDIA_NOMINATION_RES_TO,
					//	PanoplyAnalyzerEventTypes.PANOPLY_TIMEOUT,		// analyzerEventInterface
					//	this, 											// sender/creator
					//	thisclassinstance								// receiver
					//	);
				}
				
				nominationsReady = true;
				synchronized(eventQueue) {
					eventQueue.notifyAll(); //wake the queue
					}
				}
			});
		//Schedule a timer task to ping us when timer has elapsed
		if (PanoplyLogger.on) wt.getWakeableTask().setCausingEvent(precondwrapper);
		timer.schedule(wt,NOMINATIONTIMEOUT);
		waitingForNominations = true;
	}

	protected void handleMediaNominations(Event mediaNominationEvent) {
		
		// we don't care if we're not waiting for nominations.
		if (!waitingForNominations || !voteInProgress)
			return;
		
		// we only handle responses.
		if (mediaNominationEvent != null && mediaNominationEvent.getSubTypeVal() != EventSubType.RESPONSE)
			return;
		
		if (mediaNominationEvent == null) { //timer completed
			
			// ANALYZER: this event is created cuz of time out & all of the 
			// reponse within the timeout period
			if (PanoplyLogger.on){ 
				// ANALYZER: adding the time out cause
				analyzerObjectMediaNominationResponseList.add(analyzerEventMediaNominationTimeout);
			}
			
			if (results.size() == 0) {
				if(Debug.on) Debug.println(moduleName,Debug.INFO,"No nominations on ballot.");
				
				//respond with no nomination
				sendVoteWinner(false, analyzerObjectMediaNominationResponseList);
				
				//reset state
				nominationsReady = false;
				waitingForNominations = false;
				voteInProgress = false;
				return;
			}
			
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"We have " + results.size() + " nominations on ballot.");
			try{
				out.write("We have " + results.size() + " nominations on ballot." );
				out.newLine();
			} catch (IOException e) {}
			
			// done waiting for nominations for ballot.
			nominationsReady = false;
			waitingForNominations = false;
			
			//if there is only one song on the ballot, it's the automatic winner
			//no need to take a vote on that.
			if (results.size() == 1) {				
				sendVoteWinner(true, analyzerObjectMediaNominationResponseList);
				return;
			}
			
			sendVoteRefresh(analyzerObjectMediaNominationResponseList);
			
			sendOutBallot(analyzerObjectMediaNominationResponseList);
			
			// ANALYZER: reset the analyzerObjectMediaVoteResponseList
			// for the new vote request		
			analyzerObjectMediaVoteResponseList = new Vector<AnalyzerObject>();
			
			//create a wakeup task that sets the nominations ready flag and pings the queue
			WakeUpTimer wt = new WakeUpTimer(new WakeableTask() {
				public void waken() {
					
					// ANALYZER: time out event generated --> log
					if (PanoplyLogger.on){
						analyzerEventMediaVoteTimeout = PanoplyLogger.logPanoplyEventSending(						
							PanoplyAnalyzerEventTypes.PANOPLY_TIMEOUT,		// analyzerEventInterface
							this, 											// sender/creator
							thisclassinstance								// receiver
							);
					}
					
					votesReady = true;
					synchronized(eventQueue) {
						eventQueue.notifyAll(); //wake the queue
						}
					}
				});
			//Schedule a timer task to ping us when timer has elapsed
			timer.schedule(wt,NOMINATIONTIMEOUT);
			waitingForVotes = true;
			
		} else {	//add nomination to ballot
			
			if(Debug.on) Debug.println(moduleName,Debug.INFO, "Recieved a nomination response!");
			assert(mediaNominationEvent.attachment!=null);
			MediaNomination mn = (MediaNomination) mediaNominationEvent.attachment;

			// ANALYZER
			if (PanoplyLogger.on){
				// lower level causal
				AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(mediaNominationEvent);				
				mediaNominationEvent.removeObjectStateLayer();		// going up one layer
				PanoplyLogger.logPanoplyEventProcessing(CodeID.SP_MEDIA_NOMINATION_RES_PROCESS, 
						mediaNominationEvent, null, this, precondwrapper,
						mn.getAnalyzerEventParameter()
						);
				
				// received another response, add it in so that later
				// we can construct the causal links for mediaNominationEvent 
				analyzerObjectMediaNominationResponseList.add(mediaNominationEvent);
			}
			
			assert(mn.nomination !=null);
			RatedContent rc = new RatedContent(mn.nomination,0);
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"nomination was " + mn.nomination);
			
			boolean isNew = true;
			//make sure we don't already have this filename in ballot.
			if (results.contains(rc))
				isNew = false;
		
			// need to check if artist and title exist
			// otherwise, two different filenames may have same artist, title
			// votes will be split between the two entries on ballot.
			
			// only attempt match if title and artist fields arent empty
			if (!rc.content.title.equals("") && !rc.content.artist.equals(""))
				for (RatedContent x : results)
					if (x.content.artist.equals(rc.content.artist)
						&& x.content.title.equals(rc.content.title))
						isNew = false;

			if (isNew) results.insert(rc);
			else
				if(Debug.on) Debug.println(moduleName,Debug.INFO,"Nomination rejected, exists already on ballot.");
				
		}
	}
	
	/**
	 * @param precondition:		Which conditions caused this (Nomination or Vote) (for ANALYZER)
	 */
	protected void sendOutBallot(Vector<AnalyzerObject> precondition) {
		waitingForVotes = true;
		
		Vector<MediaMetaData> ballot = new Vector<MediaMetaData>();
		
		for (int i= 0; i < results.size(); i++){
			RatedContent rc = results.elementAt(i);
			ballot.add(rc.content);
		}
		
		Event evt = new Event();
		evt.setType(EventType.APPLICATION);
		evt.setSubType(EventSubType.REQUEST);
		evt.setUserType(SmartPartyConstants.mediaVote);
		evt.setScope(new TtlEventScope(2));
		evt.attachment = ballot;
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"Ballot is: " + ballot);

		if (PanoplyLogger.on){
			PanoplyLogger.logPanoplyObjectCreatedWithMultipleConditions(
					null,			// protocolID
					evt,			// createdObject
					this,			// creatorObject
					precondition,	// conditionEventList
					null			// no param
					);
			evt.addObjectStateLayer();		// preparing to go down protocol layer
		}
		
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
			
			// ANALYZER: this event is created cuz of time out & all of the 
			// reponse within the timeout period
			if (PanoplyLogger.on){ 
				// ANALYZER: adding the time out cause
				analyzerObjectMediaVoteResponseList.add(this.analyzerEventMediaVoteTimeout);
			}

			// done waiting for votes for this round.
			votesReady = false;
			waitingForVotes = false;
			
			results.reSort();
			
			if (results.size() / 2 == 1) {
				//this was the last round of voting
				//next round would wind up being a vote on one song.
				sendVoteWinner(true, analyzerObjectMediaVoteResponseList);
				return;
			}
			
			int newBallotSize = results.size() / 2;
			SortedVector<RatedContent> newBallot = new SortedVector<RatedContent>();
			for (int i = 0; i < newBallotSize; i++)
				newBallot.insert(results.elementAt(i));
			
			results = newBallot;
			
			sendVoteRefresh(analyzerObjectMediaVoteResponseList);
			
			sendOutBallot(analyzerObjectMediaVoteResponseList);
			
			// ANALYZER: reset the analyzerObjectMediaVoteResponseList
			// for the new vote request		
			analyzerObjectMediaVoteResponseList = new Vector<AnalyzerObject>();
			
			//create a wakeup task that sets the nominations ready flag and pings the queue
			WakeUpTimer wt = new WakeUpTimer(new WakeableTask() {
				public void waken() {
					
					// ANALYZER: time out event generated --> log
					if (PanoplyLogger.on){
						analyzerEventMediaVoteTimeout = PanoplyLogger.logPanoplyEventSending(						
							PanoplyAnalyzerEventTypes.PANOPLY_TIMEOUT,		// analyzerEventInterface
							this, 											// sender/creator
							thisclassinstance								// receiver
							);
					}
					
					votesReady = true;
					synchronized(eventQueue) {
						eventQueue.notifyAll(); //wake the queue
						}
					}
				});
			//Schedule a timer task to ping us when timer has elapsed
			timer.schedule(wt,NOMINATIONTIMEOUT);
			waitingForVotes = true;
		} else {

			// ANALYZER
			// should put it here of after the if statement below????
			if (PanoplyLogger.on){
				// lower level causal
				AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(voteResponse);				
				voteResponse.removeObjectStateLayer();		// going up one layer
				PanoplyLogger.logPanoplyEventProcessing(null, 
						voteResponse, 
						null, 					// unknown sender
						this, 					// processor
						precondwrapper, 		// condition
						null					// no param
						);
			}
			
			Vector<Integer> ballot = (Vector<Integer>) voteResponse.attachment;
			
			if (ballot.size() != results.size()){
				// incorrect filled ballot size...
				// maybe this ballot is not for this voting round... probably late response.
				// or there's a problem in mediaPrefs.fillOutBallot
				if(Debug.on) Debug.println(moduleName,Debug.INFO,"Ballot rejected, size incorrect. Size was: " + ballot.size() + ", expected " + results.size());
				return;
			}
			
			if (PanoplyLogger.on){				
				// received another response, add it in so that later
				// we can construct the causal links for mediaNominationEvent 
				analyzerObjectMediaVoteResponseList.add(voteResponse);
			}
			
			for(int i=0; i < ballot.size(); i++) {
				int thesePoints = ballot.elementAt(i);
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
	
	/**
	 * let SPLA know that we're still alive and kickin
	 * Send back event saying we're not dead
	 * @param precondition:		Which conditions caused this (Nomination or Vote) (for ANALYZER)
	 */
	protected void sendVoteRefresh(Vector<AnalyzerObject> precondition) {
		// let SPLA know that we're still alive and kickin
		// Send back event saying we're not dead
		Event evt = new Event();
		evt.setType(EventType.APPLICATION);
		evt.setSubType(EventSubType.REFRESH);	
		evt.setUserType(SmartPartyConstants.voteForNextSong);
		evt.setScope(new TtlEventScope(0));

		if (PanoplyLogger.on){
			PanoplyLogger.logPanoplyObjectCreatedWithMultipleConditions(
					null,			// protocolID
					evt,			// createdObject
					this,			// creatorObject
					precondition,	// conditionEventList
					null			// no param
					);
			evt.addObjectStateLayer();		// preparing to go down protocol layer
		}
		
		DirectedEvent de = new DirectedEvent(evt, requestorPath);
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"Sending VoteForNextSong refresh to show Leader is alive.");
		sendMyEvent(de);
	}

	/**
	 * @param winnerExists
	 * @param precondition:		ANALYZER: what caused this (empty nomination or vote result)
	 */
	protected void sendVoteWinner(boolean winnerExists, Vector<AnalyzerObject> precondition) {
		if (useOldProtocol){
			sendVoteWinner_OldProtocol(winnerExists, precondition);
			return;
		}


		MediaMetaData mmd = null;
		if (winnerExists){

			// send back MediaMetaData of winning song.
			RatedContent rc = results.elementAt(0);
			if (rc.content == null){
				mmd = new MediaMetaData(rc.getName(), false);
			} else {
				mmd = results.elementAt(0).content;
			}

			if(Debug.on) Debug.println(moduleName,Debug.INFO,"Winner in vote is: " + mmd.toString());

			try{
				out.write("Winner is: " + mmd.toString());
				out.newLine();
				out.flush();
				fstream.flush();
			} catch (IOException e) {}
		}else{
			mmd = null;
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"Winner does not exist, ballot was empty.");
		}	
		Event evt = new Event();
		evt.setType(EventType.APPLICATION);
		
		if (winnerExists)
			evt.setSubType(EventSubType.RESPONSE);
		else
			evt.setSubType(EventSubType.FAILURE);	
		
		evt.setUserType(SmartPartyConstants.voteForNextSong);
		evt.setAttachment(mmd);
		evt.setScope(new TtlEventScope(0));

		if (PanoplyLogger.on){
			AnalyzerEventParameter param = null;
			if (winnerExists) param = mmd.getAnalyzerEventParameter();
			PanoplyLogger.logPanoplyObjectCreatedWithMultipleConditions(
					CodeID.SP_VOTE_NXT_SONG_RES_CREATE,			// protocolID
					evt,			// createdObject
					this,			// creatorObject
					precondition,	// conditionEventList
					param			// parameter
					);

			evt.addObjectStateLayer();		// preparing to go down protocol layer
		}
		
		DirectedEvent de = new DirectedEvent(evt, requestorPath);
		sendMyEvent(de);
		
		voteInProgress = false;
		requestorPath = null;
		results = null;
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"State reset, ready for next VoteForNextSong.");
	}
	
	/**
	 * @param winnerExists
	 * @param precondition:		ANALYZER: what caused this (empty nomination or vote result)
	 */
	protected void sendVoteWinner_OldProtocol(boolean winnerExists, Vector<AnalyzerObject> precondition) {
		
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

		if (PanoplyLogger.on){
			AnalyzerEventParameter param = null;
			if (winnerExists) param = ms.getAnalyzerEventParameter();
			PanoplyLogger.logPanoplyObjectCreatedWithMultipleConditions(
					CodeID.SP_VOTE_NXT_SONG_RES_CREATE,			// protocolID
					evt,			// createdObject
					this,			// creatorObject
					precondition,	// conditionEventList
					param			// parameter
					);

			evt.addObjectStateLayer();		// preparing to go down protocol layer
		}
		
		DirectedEvent de = new DirectedEvent(evt, requestorPath);
		sendMyEvent(de);
		
		voteInProgress = false;
		requestorPath = null;
		results = null;
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"State reset, ready for next VoteForNextSong.");
	}
}
