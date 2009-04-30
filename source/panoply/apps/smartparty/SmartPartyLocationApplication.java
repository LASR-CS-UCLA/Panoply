package panoply.apps.smartparty;


import java.io.DataOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.Timer;
import java.util.Vector;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.Date;

import analyzer.*;
import analyzer.event.AnalyzerEvent;
import analyzer.log.AnalyzerEventParameter;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerPreConditionWrapperObject;
import analyzer.object.DefaultAnalyzerObject;
import analyzer.object.DefaultStatelessAnalyzerObject;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.CodeID;
import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.DirectedEvent;
import panoply.event.DropEvent;
import panoply.event.MembershipQueryEvent;
import panoply.event.RegistryEvent;
import panoply.event.scopes.TtlEventScope;
import panoply.event.scopes.TypeSeeking;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereAppInterface;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;
import panoply.sphere.SpherePrefs;
import panoply.utils.WakeUpTimer;
import panoply.utils.WakeableTask;
import panoply.utils.debug.Debug;




public class SmartPartyLocationApplication extends SphereApp implements Runnable {
	
	LinkedBlockingQueue eventQueue;
	
	public static int QUEUESIZE = 1;//keep two songs in the queue
	public static int SUGGESTIONTIMEOUT = 2500; //time to wait for suggestions
	public static int SEARCHTIMEOUT = 2500;
	public static int DELIVERYTIMEOUT = 5000;
	public static int VOTETIMEOUT = 5000; //Leader's vote phases time out after 2500, so if no response, Leader is likely dead.
	static String moduleName = "SmartPartyLocationApplication";
	
	static int mediaCacheSizeMB;	

	LinkedList songs = new LinkedList();
	Vector suggestions = new Vector();
	Vector searchResults = new Vector();
	MediaHistory history = new MediaHistory();
	
	SphereID[] mediaDeliveryNodes;
	Hashtable<String, String> metadataCacheIndex;
	
	long time = 0;
	boolean waitingForSuggestions = false;
	boolean suggestionsReady = false;
	boolean voteLeaderAlive = false;
	boolean waitingForSearchResults = false;
	boolean searchResultsReady = false;
	boolean waitingForDeliveryResponse = false;
    long mediaDeliveryTimeout = 10;
	boolean deliveryResponseReady = false;
	boolean needsNewSong = false;
	boolean hasPlayedSong = false;
	int ctr = 0;
    String currentlyPlayingSong = "None";
    String previousSong = "None";
	boolean useNFS;
	public static int songSelection = SmartPartyConstants.individualVoting;
	static String currentSearchTitle;
	Hashtable lastPicks = new Hashtable();
	Vector members = new Vector();
	Vector<SphereID> memberIDs = new Vector<SphereID>();
	Timer timer = new Timer("SPLA Timer",true);
	Timer voteTimer = new Timer("SPLA Vote Leader Timer",true);
    static Hashtable mediaContentMap = new Hashtable();		// NAM NGUYEN: why static?????
    static Hashtable<String,TimeoutEvent> mediaTimeoutMap = new Hashtable();
    private SphereID spMasterID = new SphereID("");
    boolean useCachedMedia;	// if false, refetch songs every time they're needed. ignore media in cache.
    boolean useOldProtocol;	// if true, use version of smart party protocol that nam is working with.
	
	
	AudioPlayingThread apt;
	AudioQueueThread aqt;
	
	//*********************************************************
	//************** ANALYZER logging purpose *****************
	//*********************************************************

	Object thisclassinstance = this;
	
	// the last timeout event for media search, before request media delivery
	AnalyzerEvent analyzerEventMediaSearchTimeout = null;
	// all media search response received, before the time out happened 
	Vector<AnalyzerObject> analyzerObjectMediaSearchResponseList = null;	
	
	static Hashtable<String, Vector<AnalyzerObject>> mediaResponseEventsMap = new Hashtable();
	static Hashtable<String, AnalyzerEvent> mediaCachingEventMap = new Hashtable(); 
	static Hashtable<Object, AnalyzerObject> membersEventMap = new Hashtable();
	
	AnalyzerEvent analyzerEventNeedNewSong = null;

	boolean createBugYet = false;
	//*********************************************************
	//************** END OF ANALYZER logging purpose **********
	//*********************************************************
	
    public class TimeoutEvent extends Thread {
        String filename = "";
        boolean status = true;
        long time = 0;
		int ctr = 0;
        public TimeoutEvent(String fname, int ctr)
        {
            filename = fname;
			this.ctr = ctr;
        }
        
        public void run()
        {
            System.out.println("TimeoutEvent: Started a timer thread for: " + filename+","+ctr);
            try{
				time = System.currentTimeMillis();
                sleep(mediaDeliveryTimeout*1000);
            }
            catch(InterruptedException ie)
            {
                synchronized(mediaTimeoutMap)
                {
                    if(status)
                    {
                       System.out.println("TimeOutEvent : Media delivery timing out receipt of " + filename+","+ctr);
                        waitingForDeliveryResponse = false;
                        waitingForSuggestions = false;
                        waitingForSearchResults = false;
                        mediaContentMap.remove(filename);
                    }
                    else {
                     System.out.println("TimeOutEvent: Media delivery timer interrupted for " + filename+","+ctr + " after " + (System.currentTimeMillis()-time));
                   // if(mediaTimeoutMap.remove(filename)==null) System.out.println("TimeOutEvent: cannot remove " + filename+","+ctr);
                    }
                }
            }
        }
    }
    
	public SmartPartyLocationApplication(String portnumberstr) {
		super();

		// NAM NGUYEN: to create bug portnumberstr = null;
		// to remove bug, comment out
		// portnumberstr = null;
		
		if (portnumberstr==null) initialize(this);
		else initialize(this, Integer.parseInt(portnumberstr));
		
		setSphereApp(this);
		setAppName(moduleName);
		System.out.println("******** LOC " + getLocalSphereID());
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
		eventQueue = new LinkedBlockingQueue();
		EventMatcher ed = EventMatcher.createEventMatcher(
				new int[] {EventType.MEMBERSHIP}, 
				new String[] {
						"MediaSuggestion","MediaSearch","MediaDelivery", "MediaControl", 
						SmartPartyConstants.voteForNextSong,
						DropEvent.USER_TYPE_DROP_EVENT});            
        sendMyEvent (new RegistryEvent(ed));
		apt = new AudioPlayingThread(this);
		aqt = new AudioQueueThread(this);
		useNFS = SpherePrefs.getBooleanProperty("SPUseNFS",true);
		mediaCacheSizeMB = SpherePrefs.getIntProperty("SPMediaCacheSize", 100);
		metadataCacheIndex = buildMetadataIndex();
		useCachedMedia = SpherePrefs.getBooleanProperty("SPUseCachedMedia", false);
		useOldProtocol = SpherePrefs.getBooleanProperty("SPUseOldProtocol", true);	// maintain compatibility with nam's analyzer work with the old protocol.
		new Thread(apt,"AudioPlayingThread").start();
		new Thread(aqt,"AudioQueueThread").start();
		new Thread(this,"SmartPartyLocationApplication").start();
	}
	
	
	@Override
	public void queueEvent(Event evt) {
		if (logEventQueued(evt)){
			synchronized(eventQueue) {
				eventQueue.offer(evt);
				eventQueue.notifyAll();
			}
		}
	}
	
	 /* Wait for Users 
	 * If # of users > 0:
	 * 		1: ask users for song suggestions
	 * 		"MediaGenreSuggestion"
	 * 			-REQUEST
	 * 			-RESPONSE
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
		//determine if we have any users

		MembershipQueryEvent mqe = new MembershipQueryEvent();
        sendMyEvent(CodeID.SP_ROOM_QUERY_MEMBERSHIP_REQUEST_SEND, mqe, this, null);

		while(true) {
			synchronized(eventQueue) {
				Event evt = (Event) eventQueue.poll();
				if(evt == null) {
					//See what needs handling
					
					if(needsNewSong && !waitingForSuggestions && !waitingForSearchResults && !waitingForDeliveryResponse) {
					    // System.out.println(moduleName + ": " + "needsNewSong:"+needsNewSong+" waitingForSuggestions:"+waitingForSuggestions+
					    // 		" waitingForSearchResults:"+waitingForSearchResults+ " waitingForDeliveryResponse:" + waitingForDeliveryResponse);
						if(songs.size()>=QUEUESIZE) { needsNewSong = false; continue; }
					    // System.out.println(getLocalSphereID() + " NeedsNewSong is " +needsNewSong + ", queue size is " + songs.size());
						if (songSelection == SmartPartyConstants.roundRobin){
							if (PanoplyLogger.on) aqt.logNeedNewSongEvent();
							requestMediaSuggestions();
						} else if (songSelection == SmartPartyConstants.individualVoting){
							if (PanoplyLogger.on) aqt.logNeedNewSongEvent();
							sendVoteForNextSongEvent();
						}
						continue;
					}
					if(waitingForSuggestions && suggestionsReady) {
						if (songSelection == SmartPartyConstants.roundRobin)
							handleMediaSuggestions(null);
						else if (songSelection == SmartPartyConstants.individualVoting)
							handleVoteForNextSongEvent(null);
						continue;
					}
					
					if(waitingForSearchResults && searchResultsReady) {
						requestMediaDelivery();
						continue;
					}
					
					if(waitingForDeliveryResponse && deliveryResponseReady) {
						handleMediaDeliveryResponse(null);
						continue;
					}
					
					
					try {
						eventQueue.wait(500);
					} catch(InterruptedException ie) {
						//if(Debug.on) Debug.println(moduleName,Debug.INFO,"Woken from wait");
					}
				} else {
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventPolled(
							CodeID.SP_ROOM_MEMBER_REG_POLL, evt, this);
					
					if(evt.getTypeVal() == EventType.MEMBERSHIP) {
						handleMembershipEvent(evt);
					} else if(evt.getTypeVal() == EventType.APPLICATION) {
						//System.out.println("Received APP event " + evt);
						//evt.dumpPath();
						String userType = evt.getUserType();
						assert(userType!=null);
						if(userType.equals(SmartPartyConstants.mediaSuggestion)) handleMediaSuggestions(evt);
						else if (userType.equals(SmartPartyConstants.voteForNextSong)) handleVoteForNextSongEvent(evt);
						else if(userType.equals(SmartPartyConstants.mediaSearch)) handleMediaSearchResponse(evt);
					    else if(userType.equals(SmartPartyConstants.mediaDelivery)) handleMediaDeliveryResponse(evt);
                        else if(userType.equals(SmartPartyConstants.mediaView) && evt.getSubTypeVal() == EventSubType.REQUEST) { 
                        		handleMediaView(evt);
                        }else if(userType.equals(SmartPartyConstants.mediaControl)) handleMediaControlEvent(evt);
					    else if (Debug.on)
							Debug.println(moduleName,Debug.WARNING,"Received unhandled event " + evt);
					}
				}
			}
		}
	}
	
	/**
	 * Builds a hashtable that allows us to lookup filenames given an artist and song title;
	 * @return	Hashtable of (String artistAndTitle , String localFilename) pairs.
	 */
	public Hashtable<String, String> buildMetadataIndex(){
		Hashtable<String, String> mi = new Hashtable<String, String>();
		
		File[] files = (new File("media/")).listFiles();
		
		for (File f : files){
			String fname = f.getName();
			MediaMetaData mmd = new MediaMetaData(f.getAbsolutePath(), true);
			
			// skip useless metadata results.
			if (mmd == null) continue;
			if (mmd.artist.equals("") && mmd.title.equals("")) continue;
			
			String key = MediaMetaData.generalizeArtistTitle(mmd.artist, mmd.title);
			mi.put(key, fname);
		}
		
		return mi;
	}
	
	/**
	 * Add a new song to the metadata index.
	 * This allows us to lookup a song in the cache by artist/title.
	 * @param filename filename of new song in cache
	 */
	public void addSongToMetadataIndex(String filename){
		// read metadata
		MediaMetaData mmd = new MediaMetaData("media/" + filename, true);
		
		// skip useless metadata results.
		if (mmd == null) return;
		if (mmd.artist.equals("") && mmd.title.equals("")) return;
		
		String key = MediaMetaData.generalizeArtistTitle(mmd.artist, mmd.title);
		metadataCacheIndex.put(key, filename);
	}
	
	public void handleMediaView(Event evt){
        Event mevt = new Event(new EventType(EventType.APPLICATION), new EventSubType(EventSubType.UPDATE));
        mevt.setUserType("MediaView");
        Vector atch = new Vector(2,0);
        atch.addElement(this.getLocalSphereID().getReadablename());
        atch.addElement(new MediaMetaData("media/" + currentlyPlayingSong, true));
        mevt.setAttachment(atch);
        sendMyEvent(mevt, evt);		
	}

						
		public void handleMediaControlEvent(Event evt) {
			//TODO: make sure event comes from appropriate scope
			
			if(evt.getSubTypeVal() ==EventSubType.START) {}
			else if(evt.getSubTypeVal() ==EventSubType.STOP) {}
			else if(evt.getSubTypeVal() ==EventSubType.FORWARD) {
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
						PanoplyAnalyzerEventTypes.SMART_PARTY_FADE_OUT_AUDIO,	// eventtype
						this,			// sender/creator
						new DefaultStatelessAnalyzerObject(SpherePrefs.getProperty("AudioOutputDevice")),
						evt				// conditional causer
						);	
				SmartPartyUtils.fadeOutAudio(SpherePrefs.getProperty("AudioOutputDevice"));			
			} else if(evt.getSubTypeVal() ==EventSubType.BACK) {
                if(!previousSong.equals("None")) {
                    songs.addFirst(previousSong);
    				if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
    						PanoplyAnalyzerEventTypes.SMART_PARTY_FADE_OUT_AUDIO,	// eventtype
    						this,			// sender/creator
    						new DefaultStatelessAnalyzerObject(SpherePrefs.getProperty("AudioOutputDevice")),
    						evt				// conditional causer
    						);	
                    SmartPartyUtils.fadeOutAudio(SpherePrefs.getProperty("AudioOutputDevice"));
                }
            }
		}


		public void handleMembershipEvent(Event evt) {
			if(evt.getSubTypeVal() == EventSubType.RESPONSE) {
				if (PanoplyLogger.on){
					PanoplyLogger.logPanoplyEventProcessing(
							CodeID.SP_ROOM_QUERY_MEMBERSHIP_RESPONSE_PROCESSING, 
							evt, 
							this);
				}
				SphereHandle [][]relations = (SphereHandle[][]) evt.attachment;
                spMasterID = relations[0][0].getSphereid();
				for(int j = 0; j<relations[1].length; j++) { 
					if(!members.contains(relations[1][j])) {
						synchronized (membersEventMap){
							membersEventMap.put(relations[1][j], evt);	// Analyzer for logging purpose
						}
						members.add(relations[1][j]);
						memberIDs.add(relations[1][j].getSphereid());
						System.out.println("Relation ("+j+"): "+relations[1][j]);
					}
					System.out.println("Members : " + members.size());
					
				}
			} else if(evt.getSubTypeVal() == EventSubType.REGISTER) {
				if (PanoplyLogger.on){
					PanoplyLogger.logPanoplyEventProcessing(CodeID.SP_MEMBER_REG_PROCESS,
							evt,
							null,	// sender
							this, 	// processor
							null,	// conditionEvent
							null
							);
				}
				System.out.println(getLocalSphereID()+ " found a member " + evt.getAttachment());
                if(((SphereHandle) evt.getAttachment()).getSphereid().equals(spMasterID)) return;
                //if(((SphereHandle) evt.getAttachment()).getSphereid().getReadablename().equals("UCLA_LASR")) return;
				synchronized (membersEventMap){
					membersEventMap.put(evt.getAttachment(), evt);	// Analyzer for logging purpose
				}
				members.add(evt.getAttachment());
				memberIDs.add( ((SphereHandle) evt.getAttachment()).getSphereid());
				synchronized (membersEventMap){
					membersEventMap.put(evt.getAttachment(), evt);	// Analyzer for logging purpose
				}
				System.out.println(getLocalSphereID()+ " Members : " + members.size());
				System.out.println(getLocalSphereID() + ": waitingForSuggestions: " + waitingForSuggestions + ": waitingForSearchResults: " + waitingForSearchResults + ": waitingForDeliveryResponses: " +waitingForDeliveryResponse);
			}
			else if (evt.getSubTypeVal() == EventSubType.UNREGISTER) {
				if (PanoplyLogger.on){
					PanoplyLogger.logPanoplyEventProcessing(evt, this);
				}
				boolean membersWasEmpty = members.size() == 0 ? true : false;
				//System.out.println(getLocalSphereID() + " unregistering " + evt.getAttachment());
				members.remove(evt.getAttachment());
				memberIDs.remove (((SphereHandle) evt.getAttachment()).getSphereid());
				synchronized (membersEventMap){
					membersEventMap.remove(evt.getAttachment());	// Analyzer for logging purpose
				}
				System.out.println(getLocalSphereID() + " Members : " + members.size());
				System.out.println(getLocalSphereID() + ": waitingForSuggestions: " + waitingForSuggestions + ": waitingForSearchResults: " + waitingForSearchResults + ": waitingForDeliveryResponses: " +waitingForDeliveryResponse);
				if(members.size() == 0 && !membersWasEmpty) { //last member left
					System.out.println(getLocalSphereID()+ ": Fading out");				
					apt.fadeOut();
					//System.out.println("Faded out");
					hasPlayedSong = false;
                    Event mevt = new Event(new EventType(EventType.APPLICATION), new EventSubType(EventSubType.UPDATE));
                    mevt.setUserType("MediaView");
                    Vector atch = new Vector(2,0);
                    atch.addElement(this.getLocalSphereID().getReadablename());
                    atch.addElement(null);
                    mevt.setAttachment(atch);
                    sendMyEvent(mevt, evt);
                    
                    String memtype = "";
                    memtype = "AudioStop";
                    long time = System.currentTimeMillis();
                    /*try{
                        FileWriter fw = new FileWriter("/home/panoply/transitionMeasurements",true);
                        fw.append(getLocalSphereID().getReadablename() + ":" + memtype + ":" + time + "\n");
                        fw.close();
                    } catch(IOException ioe) {ioe.printStackTrace();}*/
                    if(Debug.on) Debug.println(moduleName,Debug.INFO,
                            getLocalSphereID().getReadablename() + ":" + memtype + ":" + time);
                    
				}
				if(mediaDeliveryNodes==null) {System.out.println("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!Media Delivery Nodes are null, can't properly expire member, proactively resetting Delivery Response flag");
				waitingForDeliveryResponse = false;
				}
				if(mediaDeliveryNodes!=null) {
					List al = Arrays.asList(mediaDeliveryNodes);
					
					if(mediaDeliveryNodes!=null && al.contains(((SphereHandle) evt.getAttachment()).getSphereid()) && waitingForDeliveryResponse) {
						System.out.println(getLocalSphereID() + ": media provider left, restting delivery flag");
						//our media provider left, reset delivery response flag
						waitingForDeliveryResponse = false;
						
					}
				}
			}
		}

		//Generate MediaSuggestion request
		//set a flag indicating we're collecting suggestions
		//set a timer recording beginning of suggestion gathering
	
		public void requestMediaSuggestions() {
			if(needsNewSong && !waitingForSuggestions) {
				suggestions = new Vector();
				searchResults = new Vector();
                String propHist = SpherePrefs.getProperty("SmartPartyHistory");
                if(propHist != null && propHist.equals("off"))
                    history.clear();
				MediaSuggestionEvent msr = new MediaSuggestionEvent(history,SmartPartyConstants.GENRE);
				
				msr.setScope(new TtlEventScope(2));
				//msr.setScope(new TypeSeeking(EventReceiver.DEVICE_SPHERE,new int[]{EventReceiver.LOCATION_SPHERE}));
		        sendMyEvent (msr);
				if(Debug.on) Debug.println(moduleName,Debug.INFO,"Requesting suggestions for playlist");
				System.out.println(getLocalSphereID() +": Requesting suggestions for playlist");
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
		
		/**
		 * Search for next song using Roud Robin mode (comment added by Nam Nguyen)
		 * @param mediaSuggestionEvent
		 */
		public synchronized void handleMediaSuggestions(Event mediaSuggestionEvent) {
			
			// we only handle suggestions in roundRobin mode.
			// otherwise, they're handled by Leader app.
			if (songSelection != SmartPartyConstants.roundRobin)
				return;
			
			MediaSuggestion mediaTitle;
			
			
			if(mediaSuggestionEvent == null) { //we've been pinged, timer has completed				

				if(suggestions.size()==0) {
					if(Debug.on)Debug.println(moduleName,Debug.INFO, getLocalSphereID() + ": can't pick any media");
					System.out.println(getLocalSphereID() + ": can't pick any media");
					suggestionsReady = false;
					waitingForSuggestions = false;
					return;
				}
				
				//pick a suggestion
				mediaTitle = pickFairly(suggestions);
				if(Debug.on)Debug.println(moduleName,Debug.INFO, getLocalSphereID() + ": Picked " + mediaTitle);
				System.out.println(getLocalSphereID() + ": Picked " + mediaTitle);
				
				//reset state vars
				suggestionsReady = false;
				waitingForSuggestions = false;
				//request media
				requestMediaSearch(mediaTitle, null);
				
			} else { //add the suggestions
				if(!memberIDs.contains(mediaSuggestionEvent.eventproducer) && !memberIDs.contains(mediaSuggestionEvent.sourcesphere)) {
					if(Debug.on) Debug.println(moduleName,Debug.INFO,"Dropping suggestion from  " + mediaSuggestionEvent.eventproducer + ", not in locale members");
					return;
				}
				
				//we don't handle REQUESTs
				if(mediaSuggestionEvent.getSubTypeVal() !=EventSubType.RESPONSE) return;
		
				//Must be a response
				
				System.out.println(this.getLocalSphereID() + " got a suggestion response!");
				assert(mediaSuggestionEvent.attachment!=null);
				MediaSuggestion ms = (MediaSuggestion) mediaSuggestionEvent.attachment;
				if(Debug.on) Debug.println(moduleName,Debug.INFO,"Got suggestion " + ms);
				System.out.println(getLocalSphereID() + ": Got suggestion " + ms);
				suggestions.add(ms);
			}
			
		}
		
		protected void sendVoteForNextSongEvent(){
			if(needsNewSong && !waitingForSuggestions) {
				searchResults = new Vector();
				Event ve = new Event();
				ve.setType(EventType.APPLICATION);
				ve.setSubType(EventSubType.REQUEST);
				ve.setUserType(SmartPartyConstants.voteForNextSong);
				ve.setScope(new TtlEventScope(0));
				
				// attach history
                String propHist = SpherePrefs.getProperty("SmartPartyHistory");
                if(propHist != null && propHist.equals("off"))
                    history.clear();
                if (useOldProtocol)
                	ve.attachment = history.getOldHistory();
                else
                	ve.attachment = history;
				
				if (PanoplyLogger.on){
					PanoplyLogger.logPanoplyObjectCreated(CodeID.SP_VOTE_NXT_SONG_REQ_CREATE,
							ve, this, analyzerEventNeedNewSong,
							null		// no param
							);
					ve.addObjectStateLayer();		// preparing to go down protocol layer
				}
				
				sendMyEvent(
						CodeID.SP_VOTE_NXT_SONG_REQ_SEND,		// protocolID
						ve, 		// event
						null, 		// conditionEvent
						null		// extraParams
						);
				
				if(Debug.on) Debug.println(moduleName,Debug.INFO,getLocalSphereID() + "Requesting a VoteForNextSong");
				System.out.println(getLocalSphereID() +": Requesting a VoteForNextSong");
				
				//create a task that makes sure Leader doesn't die.
				voteTimer = new Timer("SPLA Vote Leader Timer",true);
				WakeUpTimer wt = new WakeUpTimer(new WakeableTask() {
					public void waken() {
						if (voteLeaderAlive){
							voteLeaderAlive = false;
							return;
						}
						suggestionsReady = true;
						synchronized(eventQueue) {
							eventQueue.notifyAll(); //wake the queue
							}	
					}
					});
				//Schedule a timer task to ping us when timer has elapsed
				voteTimer.schedule(wt,VOTETIMEOUT,VOTETIMEOUT);
				waitingForSuggestions = true;
			}
		}
		
		/** 
		 * Search for next song using individual voting mode(comment added by Nam Nguyen)
		 * @param evt
		 */
		protected void handleVoteForNextSongEvent(Event evt) {
			
			// we only want these events if we're in individual voting mode.
			if (songSelection != SmartPartyConstants.individualVoting)
				return;
			
			if (evt == null){
				// Leader has timed out, assume leader is dead
				// switch to Round Robin voting.
				Debug.println(moduleName,Debug.WARNING,"Leader has not responded in a timely manner!");
				Debug.println(moduleName,Debug.WARNING,"Switching to Round Robin song selection!");
				
				songSelection = SmartPartyConstants.roundRobin;
				waitingForSuggestions = false;
				suggestionsReady = false;
				return;
			}
			
			//we only handle eventsubtypes RESPONSE and FAILURE and REFRESH
			
			
			if (evt.getSubTypeVal() != EventSubType.RESPONSE && 
				evt.getSubTypeVal() != EventSubType.FAILURE &&
				evt.getSubTypeVal() != EventSubType.REFRESH)
				return;

			if (PanoplyLogger.on){
				// lower level causal
				AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(evt);				
				evt.removeObjectStateLayer();		// going up one layer
				PanoplyLogger.logPanoplyEventProcessing(CodeID.SP_VOTE_NXT_SONG_RES_PROCESS, 
						evt, null, this, precondwrapper, 
						null			// no param
						);
			}
			
			if (evt.getSubTypeVal() == EventSubType.REFRESH){
				voteLeaderAlive = true;
				return;
			}
			
			if (waitingForSuggestions) {
				waitingForSuggestions = false;
				
				// No longer waiting on leader to continue, cancel timer.
				voteTimer.cancel();

				if (evt.getSubTypeVal() == EventSubType.RESPONSE){
					// now we have a song to go search for.
					
					if(Debug.on) Debug.println(moduleName,Debug.INFO,"Recieved result of VoteForNextSong");
					
					if (useOldProtocol){
						MediaSuggestion ms = (MediaSuggestion) evt.attachment;
						
						if(Debug.on)Debug.println(moduleName,Debug.INFO, getLocalSphereID() + ": Picked " + ms);
						System.out.println(getLocalSphereID() + ": Picked " + ms);
						
						requestMediaSearch(ms, evt);
						return;
					}
					
					MediaMetaData mmd = (MediaMetaData) evt.attachment;
					
					if(Debug.on)Debug.println(moduleName,Debug.INFO, getLocalSphereID() + ": Picked " + mmd);
					System.out.println(getLocalSphereID() + ": Picked " + mmd);
					
					requestMediaSearch(mmd, evt);				
				}
				// other possibility is evt.getSubTypeVal() == EventSubType.FAILURE
				// means ballot was empty, no suggestion to give back.
				// just return
			}
		}

		
		public void requestMediaSearch(MediaMetaData mmd, Event causedevt){
			String fname = cacheContainsMedia(mmd);
			Vector<String> suggestion = new Vector<String>();
			
			if (!useCachedMedia)
				fname = null;
						
			if (fname != null){
				// use our cached filename to suggestion vector to pass to requestMediaSearch
				suggestion.add(fname);
			} else {
				// use filename provided by event sender
				suggestion.add(mmd.getFilename());
			}
			
			requestMediaSearch(suggestion, causedevt);
		}
		
		public void requestMediaSearch(MediaSuggestion mediaTitle, Event causedevt){
			requestMediaSearch(mediaTitle.suggestion, causedevt);
		}
		
		public void requestMediaSearch(Vector<String> suggestion, Event causedevt) {
			if(needsNewSong && !waitingForSearchResults) {
				waitingForSearchResults = true;
				Event msr = new Event();
				msr.setType(EventType.APPLICATION);
				msr.setSubType(EventSubType.REQUEST);
				msr.setUserType(SmartPartyConstants.mediaSearch);
				
				//Suggestions are empty (presumably, due to history conflict?)
				if(suggestion.size()==0) { 
					waitingForSearchResults = false; 
					return; 
				}
				
				//TODO: we're picking the first song right now out of the suggestions
				currentSearchTitle = suggestion.elementAt(0);
				msr.setAttachment(currentSearchTitle);
				
				// look for file in cache, don't request a search/delivery if found.
				if (useCachedMedia && !useOldProtocol && cacheContainsMedia(currentSearchTitle) && useNFS){
					waitingForSearchResults = false;
					songs.add(currentSearchTitle);
					history.put("media/" + currentSearchTitle);
					hasPlayedSong = true;
					needsNewSong=false;
					
					// update last-modified time so that this song doesn't get cleared as quickly.
					(new File("media/" + currentSearchTitle)).setLastModified((new Date()).getTime());
					
					return;
				}

				// ANALYZER
				AnalyzerPreConditionWrapperObject precondwrapper = null;
				if (PanoplyLogger.on){
					AnalyzerEventParameter param = null;
					param = new AnalyzerEventParameter(ParameterName.SongName, currentSearchTitle);
					/*
					if (suggestion!=null){
						param = new AnalyzerEventParameter();
						for (int i=0; i<suggestion.size(); i++){
							param.addSubParameter(new AnalyzerEventParameter(ParameterName.SongName, suggestion.get(i)));
						}
					}
					*/
					PanoplyLogger.logPanoplyObjectCreated(
							CodeID.SP_MEDIA_SEARCH_REQ_CREATE,
							msr, this, causedevt,
							param
							);
					precondwrapper = new AnalyzerPreConditionWrapperObject(msr);
					msr.addObjectStateLayer();		// preparing to go down protocol layer
				}
				
		        // sendMyEvent (CodeID.SP_MEDIA_SEARCH_REQ_SEND, msr, null, false);
				sendMyEvent (msr);
				if(Debug.on) Debug.println(moduleName,Debug.INFO,"Searching for " + currentSearchTitle);
				
				// ANALYZER: reset the MediaSearchResponseList for the new search request		
				analyzerObjectMediaSearchResponseList = new Vector<AnalyzerObject>();
				
				
				//create a wakeup task that sets the suggestions ready flag and pings the queue
				WakeUpTimer wt = new WakeUpTimer(new WakeableTask() {
					public void waken() {
						
						// ANALYZER: time out event generated --> log
						if (PanoplyLogger.on){
							analyzerEventMediaSearchTimeout = PanoplyLogger.logPanoplyEventSending(
									CodeID.SP_MEDIA_SEARCH_RES_TO,				// protocolID
									PanoplyAnalyzerEventTypes.PANOPLY_TIMEOUT,	// analyzerEventInterface
									this, 										// sender
									thisclassinstance,	 						// receiver
									getCausingEvent(),							// conditionEvent
									null										// no extraParameter
									);
							
							//logPanoplyEventSending(	
							//	CodeID.SP_MEDIA_SEARCH_RES_TO,
							//	PanoplyAnalyzerEventTypes.PANOPLY_TIMEOUT,		// analyzerEventInterface
							//	this, 											// sender/creator
							//	thisclassinstance								// receiver
							//	);
						}
						
						searchResultsReady = true;
						synchronized(eventQueue) {
							eventQueue.notifyAll(); //wake the queue
							}
						}
					}){
					
				};
				//Schedule a timer task to ping us when timer has elapsed
				if (PanoplyLogger.on) wt.getWakeableTask().setCausingEvent(precondwrapper);
				timer.schedule(wt,SEARCHTIMEOUT);
			}
		}
		
		public synchronized void handleMediaSearchResponse(Event mediaSearchResponse) {
			
			//add the suggestions
			//we don't handle REQUESTs
			if(mediaSearchResponse.getSubTypeVal() !=EventSubType.RESPONSE) return;

            Object atch = mediaSearchResponse.getAttachment();
            
			if (PanoplyLogger.on){
				// lower level causal
				AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(mediaSearchResponse);				
				mediaSearchResponse.removeObjectStateLayer();		// going up one layer
				// precondwrapper = new AnalyzerPreConditionObject(mediaSearchResponse, precondwrapper);
    			AnalyzerEventParameter param = null;
    			if (atch instanceof String) param = new AnalyzerEventParameter(ParameterName.SongName, atch);
    			else if (atch instanceof Vector) param = new AnalyzerEventParameter(ParameterName.SongName, ((Vector) atch).get(0));
				PanoplyLogger.logPanoplyEventProcessing(
						CodeID.SP_MEDIA_SEARCH_RES_PROCESS, 
						mediaSearchResponse, null, this, precondwrapper,
						param			// no param
						);
			}
				
            if(atch instanceof String){
    			if(mediaSearchResponse.attachment.equals(currentSearchTitle)) {
    					
    				mediaSearchResponse.resetVisit();
    					
    				searchResults.add(SphereID.extractPath(mediaSearchResponse.getPath()));	
    				
    				// ANALYZER: received another response, add it in so that later
    				// we can construct the causal links for media delivery
    				if (PanoplyLogger.on)
    					analyzerObjectMediaSearchResponseList.add(mediaSearchResponse);
    			}
            } else if(atch instanceof Vector){
            	String title = ((Vector) atch).elementAt(0).toString();
                if(title.equals(currentSearchTitle)) {
                	mediaSearchResponse.resetVisit();
                    searchResults.add(SphereID.extractPath(mediaSearchResponse.getPath()));
                    
    				// ANALYZER: received another response, add it in so that later
    				// we can construct the causal links for media delivery
                    // this for PEER_TO_PEER???????????????
    				if (PanoplyLogger.on)
    					analyzerObjectMediaSearchResponseList.add(mediaSearchResponse); 
                }
            }			
		}
		
		/**
		 * Search result ready (we've been pinged, timer has completed) 
		 * so request Media Delivery
		 */
		public void requestMediaDelivery(){
			if(searchResults.size()>0) {
				SphereID[] path = (SphereID[]) searchResults.get(0);
				mediaDeliveryNodes = path;
				waitingForSearchResults = false;
				searchResultsReady = false;
				//request media
				requestMediaDelivery(currentSearchTitle, path);
			} else {
				searchResultsReady = false;
				waitingForSearchResults = false;
			} 
		}
		
		public void requestMediaDelivery(String mediaTitle, SphereID[] mediaSource) {
			if(needsNewSong && !waitingForDeliveryResponse) {
				waitingForDeliveryResponse = true;
				
				// NAM NGUYEN: to create bug, add the line
				// to remove bug, comment it out
				if (!createBugYet){
					createBugYet = true;
					// mediaTitle = "HealTheWorld.mp3";
				}
				
				Event msr = new Event();
				msr.setType(EventType.APPLICATION);
				msr.setSubType(EventSubType.REQUEST);
				msr.setUserType(SmartPartyConstants.mediaDelivery);
				msr.setAttachment(mediaTitle);
				msr.setScope(new TtlEventScope(1));

				// ANALYZER: this event is created cuz of time out & all of the 
				// reponse within the timeout period
				if (PanoplyLogger.on){ 
    				// ANALYZER: adding the time out cause
					analyzerObjectMediaSearchResponseList.add(analyzerEventMediaSearchTimeout);
					PanoplyLogger.logPanoplyObjectCreatedWithMultipleConditions(
							CodeID.SP_MEDIA_DELIVERY_REQ_CREATE,		// protocolID
							msr, 
							this, analyzerObjectMediaSearchResponseList,
							new AnalyzerEventParameter(ParameterName.SongName, mediaTitle)
							);
					msr.addObjectStateLayer();		// going down the protocol hierachy
				}
				
				DirectedEvent de = new DirectedEvent(msr,mediaSource);
		        sendMyEvent (de);	
				if(Debug.on) Debug.println(moduleName,Debug.INFO,getLocalSphereID() + " requesting" + mediaTitle);				
			}			
		}
		
		public synchronized void handleMediaDeliveryResponse(Event mediaDeliveryResponse) {
							
            try {
            if(mediaDeliveryResponse.getSubTypeVal() == EventSubType.START) {
				Object atch = mediaDeliveryResponse.getAttachment();
				
            	if (PanoplyLogger.on){
    				// lower level causal
    				AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(mediaDeliveryResponse);
    				
    				mediaDeliveryResponse.removeObjectStateLayer();		// going up one layer
    				// precondwrapper = new AnalyzerPreConditionObject(mediaDeliveryResponse, precondwrapper);
        			AnalyzerEventParameter param = null;
        			if (atch instanceof Vector) param = new AnalyzerEventParameter(ParameterName.SongName, ((Vector) atch).get(0));
    				PanoplyLogger.logPanoplyEventProcessing(
    						CodeID.SP_MEDIA_DELIVERY_START_PROCESS,
    						mediaDeliveryResponse, null, this, precondwrapper, param);
    			}
				//ctr = 0;
                
                if(atch instanceof Vector)
                {
                    Vector v = (Vector) atch;
                    String filename = v.elementAt(0).toString();
                    Object oldinfo = mediaContentMap.get(filename);
                    if(oldinfo != null)
                    {
                        Vector oldv = (Vector) oldinfo;
                        ((DataOutputStream) oldv.elementAt(2)).close();
                        ((FileOutputStream) oldv.elementAt(1)).close();
                        (new File("media/" + filename)).delete();
                        mediaContentMap.remove(filename);
                    }
					System.out.println(getLocalSphereID() + ": starting media receipt of " + filename);
					int numEvents = Integer.parseInt(v.elementAt(1).toString());
                    Vector vv = new Vector(5,0);
                    vv.addElement(numEvents);
                    File f= new File("media/");
                    if(!(f.exists()))
                        f.mkdir();
                    FileOutputStream fos = new FileOutputStream("media/" + filename);
                    DataOutputStream oos = new DataOutputStream(fos);
                    vv.addElement(fos);
                    vv.addElement(oos);
                    vv.addElement(-1);  // Sequence number of last chunk received (initialization)
                    vv.addElement(null);
                    mediaContentMap.put(filename,vv);
                    TimeoutEvent te = new TimeoutEvent(filename,numEvents);
                    mediaTimeoutMap.put(filename, te);
                    te.start();
                    
                    if (PanoplyLogger.on){
                    	// recording the causal links a media
                    	Vector<AnalyzerObject> responseeventslst = new Vector();
                    	responseeventslst.add(mediaDeliveryResponse);
                    	mediaResponseEventsMap.put(filename, responseeventslst);
                    }
                }
            }
            else if(mediaDeliveryResponse.getSubTypeVal() == EventSubType.RESPONSE)
            {
				Object atch = mediaDeliveryResponse.getAttachment();
            	if (PanoplyLogger.on){
    				// lower level causal
    				AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(mediaDeliveryResponse);
    				
    				mediaDeliveryResponse.removeObjectStateLayer();		// going up one layer
    				// precondwrapper = new AnalyzerPreConditionObject(mediaDeliveryResponse, precondwrapper);
    				AnalyzerEventParameter param = null;
    				if ((atch!=null) && (atch instanceof Vector)){
    					param = new AnalyzerEventParameter(ParameterName.SongName, ((Vector) atch).get(0)); 
    				}
    				PanoplyLogger.logPanoplyEventProcessing(
    						CodeID.SP_MEDIA_DELIVERY_RES_PROCESS,
    						mediaDeliveryResponse, null, this, precondwrapper, param);
    			}
                if(atch == null)
                {
                    // Change state back to 'search'
                    // The sphere that sent this response was not able to send any media content
                }
                else
                {
					//System.out.println("Delivery attachment is not null");
                    if(atch instanceof Vector)
                    {
    						//System.out.println("Extracting file from vector");
                            Vector v = (Vector) atch;
                            String filename = v.elementAt(0).toString();
                            synchronized(mediaTimeoutMap)
                            {
                                if(mediaTimeoutMap.containsKey(filename))
                                {
    								System.out.println(getLocalSphereID() + ": Found timer event for " + filename);
                                    TimeoutEvent te = (TimeoutEvent) mediaTimeoutMap.get(filename);
									System.out.println("TimerEvent: count is " + te.ctr);
                                    te.status = false;
                                    if(!te.interrupted())
                                        te.interrupt();
                                    
                                    if (PanoplyLogger.on){
                                    	// recording the causal links a media
                                    	Vector<AnalyzerObject> responseeventslst = mediaResponseEventsMap.get(filename);
                                     	responseeventslst.add(mediaDeliveryResponse);
                                    }
                                }
                                else {
    								System.out.println(getLocalSphereID() + ": Returning, no TimeoutEvent in map for" + filename + ", count is at " + ctr);
    								for(String foo : mediaTimeoutMap.keySet())
    									System.out.println("mediaTimoutMap contains " + foo);
    								return;
                                }
                            }
                            int seqnum = Integer.parseInt(v.elementAt(1).toString());
                            //System.out.println("Received " + seqnum);
							byte[] media = (byte[]) v.elementAt(2);
                            Vector info = (Vector) mediaContentMap.get(filename);
                            int numEventsLeft = Integer.parseInt(info.elementAt(0).toString());
                            //System.out.println("Got event piece " + numEventsLeft);
    						numEventsLeft--;
                            //System.out.println("Trying to write file of length " + newData.length);
                            DataOutputStream oos = (DataOutputStream) info.elementAt(2);
                            int lastseqnumreceived = Integer.parseInt(info.elementAt(3).toString());
                            if(lastseqnumreceived == seqnum - 1)
                            {
                                oos.write(media);
								
                                Object queue = info.elementAt(4);
                                if(queue != null)
                                {
                                    Vector chunks = new Vector(0,1);
                                    chunks = (Vector) queue;
                                    int nextexpected = seqnum + 1;
                                    while(true)
                                    {
                                        if(chunks.isEmpty())
                                            break;
                                        Vector currchunk = (Vector) chunks.elementAt(0);
                                        int currseq = Integer.parseInt(currchunk.elementAt(0).toString());
                                        if(currseq == nextexpected)
                                        {
                                            oos.write((byte[])currchunk.elementAt(1));
                                            chunks.removeElementAt(0);
                                            nextexpected++;
                                        }
                                        else
                                            break;
                                    }
                                    info.setElementAt(nextexpected-1,3);
                                    if(chunks.isEmpty())
                                        info.setElementAt(null,4);
                                    else
                                        info.setElementAt(chunks,4);
                                }
                                else
                                    info.setElementAt(seqnum,3);
                            }
                            else
                            {
                                Object queue = info.elementAt(4);
                                Vector chunks = new Vector(0,1);
                                if(queue != null)
                                    chunks = (Vector) queue;
                                int targetindex = 0;
                                int i=0;
                                while(true)
                                {
                                    if(i==chunks.size()) break;
									Vector curr = (Vector) chunks.elementAt(i);
                                    int currseq = Integer.parseInt(curr.elementAt(0).toString());
                                    if(seqnum < currseq)
                                    {
                                        targetindex = i;
                                        break;
                                    }
                                    if(i == chunks.size() -1)
                                    {
                                        targetindex = chunks.size();
                                        break;
                                    }
                                    i++;
                                }
                                Vector ins = new Vector(2,0);
                                ins.addElement(seqnum);
                                ins.addElement(media);
                                chunks.insertElementAt(ins,targetindex);
                                info.setElementAt(chunks,4);
                            }
                            if(numEventsLeft == 0)
                            {
								if(Debug.on) Debug.println(moduleName,Debug.INFO,"Seqnum: " + seqnum);
								if(Debug.on) Debug.println(moduleName,Debug.INFO,""+"Vector: "+((Vector) info.elementAt(4)));
                                assert(info.elementAt(4) == null || ((Vector)info.elementAt(4)).isEmpty());
								System.out.println(getLocalSphereID() + ": finished receiving " + filename);
								
                                oos.close();
                                FileOutputStream fos = (FileOutputStream) info.elementAt(1);
                                fos.close();
                                
                                AnalyzerEvent anaevent = null;
                                if (PanoplyLogger.on){
                                	Vector<AnalyzerObject>  responseeventslst = mediaResponseEventsMap.get(filename);
                                	anaevent = PanoplyLogger.logPanoplyEventRecvedMultipleConditions(
                                			CodeID.SP_MEDIA_FILE_RCV,	// protocolID
                                			PanoplyAnalyzerEventTypes.SMART_PARTY_MEDIA_FILE_RECV, 
                                			null,				// unknown sender 
                                			this,				// receiver 
                                			responseeventslst,	// condition
                        					new AnalyzerEventParameter(ParameterName.SongName, filename)                                			
                                			);
                                	mediaResponseEventsMap.remove(filename);
                                }
                                
                                String hostIP = getLocation(mediaDeliveryResponse.eventproducer);
    							
                                AudioCachingThread audiocachingthread = new AudioCachingThread(this,"media/", filename,!hasPlayedSong); 
								new Thread(audiocachingthread,"AudioCachingThread").start();
                                
                                if (PanoplyLogger.on){
                                	mediaCachingEventMap.put(filename, 
                                			PanoplyLogger.logPanoplyObjectCreated(
                                					CodeID.SP_AUDIO_CACHING_THREAD_CREATED,
                                					audiocachingthread, 
                                					this, 
                                					anaevent,
                                					new AnalyzerEventParameter(ParameterName.SongName, filename)
                                					));
                                }
								
								history.put("media/" + filename);
								hasPlayedSong = true;
								needsNewSong=false;

                                mediaContentMap.remove(filename);
                                
                                // add file metadata to index
                                addSongToMetadataIndex(filename);
                                
                                // check and see if cache is over cache size
                                long bytesNeeded = bytesOverCacheSize();
            					
                                if (bytesNeeded > 0)
                                	cleanCacheFIFO(bytesNeeded);
                            }
                            else
                            {
                                info.setElementAt(numEventsLeft,0);
                                mediaContentMap.put(filename,info);
                                TimeoutEvent tee = new TimeoutEvent(filename,numEventsLeft);
                                mediaTimeoutMap.put(filename, tee);
                                tee.start();
                            }
                    }
                    else if(atch instanceof String)
                    {
                        System.out.println("Delivery attachment is string " + atch);
						// Probably rtsp
                    }
                }
            }
            } catch(FileNotFoundException fnfe) {
                fnfe.printStackTrace();
            } catch(IOException ioe) {
                ioe.printStackTrace();
            }
		}
		
        //TODO: Add code here to return the location of the user device sphere
        private String getLocation(SphereID sid)
        {
            return "";
        }
        
		public MediaSuggestion pickFairly(Vector<MediaSuggestion> suggestions)  {
			MediaSuggestion res = null;
			MediaSuggestion candidate = null;
			Integer candidatePicks = 0;
			MediaSuggestion currentWinner;
			Integer currentScore = 9999999;

			if(suggestions==null || suggestions.size()==0) {
				System.out.println("No suggestions!");
				return null;
			}

			//res = getClearWinner(suggestions);
			
			if(res!=null)
				return res;
			
			currentWinner = suggestions.elementAt(0);
			
			
			
			//No clear winner, pick the top suggestion, taking turns
			for(int i = 0;i<suggestions.size();i++) {
				//removeDuplicates(suggestions.elementAt(i));
				if(suggestions.size()==0) continue;
				candidate = suggestions.elementAt(i);
				candidatePicks = (Integer) lastPicks.get(candidate.producerid);
				if(candidatePicks == null) {
					lastPicks.put(candidate.producerid,new Integer(1));
					currentWinner = candidate;
					break;
				}
				//Find the candidate with the lowest score
				if(candidatePicks<currentScore)
					currentWinner = candidate;
			}
			res = currentWinner;
			return res;
		}

		public void removeDuplicates(MediaSuggestion medsugg) {
			for(int i = 0; i<medsugg.suggestion.size();i++) {
				if(history.contains(medsugg.suggestion.elementAt(i))) {
					medsugg.suggestion.remove(i);
					i--;
				}
			}
		}


		public Vector getMembers() {
			assert(members!=null);
			return members;
		}


		public LinkedList getSongs() {
			assert(songs!=null);
			return songs;
		}
		
		/**
		 * Returns true if media exists in cache.
		 * @param filename File to look for in cache
		 * @return true if media exists in cache, otherwise false.
		 */
		public boolean cacheContainsMedia(String filename){
			File[] files = (new File("media/")).listFiles();
			
			for (File f : files){
				if (f.getName().equals(filename))
					return true;
			}
			
			return false;
		}
		
		/**
		 * Checks for the existence of a song in the cache
		 * Uses metadata to try and find a match
		 * @param mmd MediaMetaData containing file information
		 * @return Filename if found, null if not found in cache.
		 */
		public String cacheContainsMedia(MediaMetaData mmd){
			
			// generate the key from artist and title
			String key = MediaMetaData.generalizeArtistTitle(mmd.artist, mmd.title);
			
			// lookup the key, see if we know a filename for this artist/title pair.
			String fname = metadataCacheIndex.get(key);
			if (fname == null)
				return null;
			
			// check and make sure that file exists
			if (cacheContainsMedia(fname))
				return fname;
			else {
				// this entry is stale, we've since removed it from the cache.
				metadataCacheIndex.remove(key);
				return null;
			}
				
		}
		
		/**
		 * Gets the size of a file or directory recursively.
		 * @param file File object to get size of.
		 * @return Size of file or directory.
		 */
		public long filesize(File file) {
			if (file.isFile())
				return file.length();
			File[] files = file.listFiles();
			long size = 0;
			if (files != null) {
				for (int i = 0; i < files.length; i++)
					size += filesize(files[i]);
			}
			return size;
		}
		
		/**
		 * Gets the size of a file or directory recursively.
		 * @param path File to get size of.
		 * @return Size of file or directory.
		 */
		public long filesize(String path) {
			return filesize(new File(path));
		}
		/**
		 * Determines if we need to delete songs from the media cache
		 * @return how many bytes we need to free
		 */
		public long bytesOverCacheSize(){
			long cacheSize = filesize("media/");
			
			long bytesNeeded = cacheSize - (mediaCacheSizeMB * 1024 * 1024);
			
			if (bytesNeeded > 0)
				return bytesNeeded;
			else
				return 0;

		}
		
		/**
		 * Free up an amount of space in the media cache.
		 * Removes oldest songs (by last modified date)
		 * @param bytesNeeded How many bytes to free in the media cache
		 */
		public void cleanCacheFIFO(long bytesNeeded) {
			long bytesFreed = 0;
			
			// get the list of files in the cache directory
			File[] files = (new File("media/")).listFiles();
			
			// if no files cached, we're done
			if (files.length == 0)
				return;
			
			// files that are playing or queued immediately should not be deleted
			int filesToSpare = 0;
			for (File f : files){
				String fname = f.getName();
				if (fname.equals(currentlyPlayingSong) || songs.contains(fname))
					filesToSpare++;
			}
			
			// find oldest file not playing or queued and delete
			// keep doing this until we have freed enough space.
			while (bytesNeeded > bytesFreed && files.length > filesToSpare){
				System.out.println("bytesNeeded - bytesFreed = " + (bytesNeeded - bytesFreed));
				File oldestFile = files[0];
				long oldestDate = oldestFile.lastModified();
				
				for (int i = 0 ; i < files.length; i++){
					long filedate = files[i].lastModified();
					if (filedate < oldestDate){
						oldestFile = files[i];
						oldestDate = filedate;
					}
				}
				
				bytesFreed += oldestFile.length();
				oldestFile.delete();
				
				files = (new File("media/")).listFiles();
			}
		}
}

class AudioCachingThread extends DefaultAnalyzerObject implements Runnable {
	SmartPartyLocationApplication spla;
	String filename;
	boolean first;
	String path;
    public static Object cachingLock = new Object();
	public AudioCachingThread(SmartPartyLocationApplication spla, String path, String filename, boolean first) {
		this.spla = spla;
		this.filename = filename;
		this.first = first;
		this.path = path;
		setAnalyzerObjectAttribute(filename);
	}
	
	public void run() {
	    synchronized(cachingLock) {
		System.out.println("Caching " + filename + " at " + SpherePrefs.getProperty("AudioOutputDevice"));
		if(!spla.useNFS) SmartPartyUtils.cacheAudioFile(SpherePrefs.getProperty("AudioOutputDevice"),path+filename,first);
		spla.songs.add(filename);
		spla.waitingForDeliveryResponse = false;
	    }
	}
	
}
class AudioQueueThread implements Runnable {
	SmartPartyLocationApplication spla;
	boolean running = true;
	//Queue 
	public AudioQueueThread(SmartPartyLocationApplication spla) {
		this.spla = spla;	
	}
	public void run() {
		while(running) {
			try {
				Thread.sleep(5000);
			} catch (InterruptedException ie) { }
			if(spla.members.size()>0 && spla.songs.size()<SmartPartyLocationApplication.QUEUESIZE) {
				
			    //System.out.println("Queue size: " + spla.songs.size());
				spla.needsNewSong = true;
				synchronized(spla.eventQueue) {
					spla.eventQueue.notifyAll();
				}
			} else {
				spla.needsNewSong = false;
				
			}
		}
	}
	
	// ANALYZER
	public void logNeedNewSongEvent(){
		if (PanoplyLogger.on){
			Vector<AnalyzerObject> precondlst = new Vector<AnalyzerObject>();					
			synchronized (spla.membersEventMap){
				// analyzer logging purpose
				Enumeration e = spla.membersEventMap.elements();						
				while (e.hasMoreElements()){
					precondlst.add((AnalyzerObject)e.nextElement());
				}
			}					
			AnalyzerEvent anaevt = PanoplyLogger.logPanoplyObjectCreated(
					CodeID.SP_SONG_QUEUE_NOT_FULL_CREATE,
					PanoplyAnalyzerEventTypes.SMART_PARTY_SPLA_SONG_QUEUE_NOT_FULL, // createdObject
					this,			// creatorObject
					null,			// conditionEvent
					null			// no param
					);
			precondlst.add(anaevt);					
			spla.analyzerEventNeedNewSong = PanoplyLogger.logPanoplyObjectCreatedWithMultipleConditions(
					CodeID.SP_ROOM_NEED_NEW_SONG_CREATE,			// protocolID
					PanoplyAnalyzerEventTypes.SMART_PARTY_SPLA_NEED_NEW_SONG, // createdObject
					this, 			// creatorObject
					precondlst,		// conditionEventList
					null
					);
		}		
	}
	
	public void kill() {
		running = false;
	}
	
	
}


class AudioPlayingThread extends DefaultStatelessAnalyzerObject implements Runnable {
	SmartPartyLocationApplication spla;
	boolean running = true;
	boolean isPlaying = false;
	static String moduleName = "AudioPlayingThread";
	//Queue 
	public AudioPlayingThread(SmartPartyLocationApplication spla) {
		this.spla = spla;	
	}
	
	public void run() {
		while(running) {
			try {
				if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"Sleeping");
				Thread.sleep(1000);
			} catch (InterruptedException ie) { }
			if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"Checking for members and available songs");
			
			if(spla.getMembers().size()>0 && !spla.getSongs().isEmpty()) {
				if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"Polling for new song");
				String nextSong = (String) spla.songs.poll();
				if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"Setting isPlaying to true");
				synchronized(this) {
					isPlaying = true;
				}
				
				AnalyzerEvent anaevt = null;
				if (PanoplyLogger.on){
					anaevt = PanoplyLogger.logPanoplyEventProcessing(
							CodeID.SP_MEDIA_FILE_PLAY_PROCESSING,
							PanoplyAnalyzerEventTypes.SMART_PARTY_MEDIA_FILE_PLAY, 
							null, 			// unknown sender
							this, 
							spla.mediaCachingEventMap.get(nextSong),
							new AnalyzerEventParameter(
									new AnalyzerEventParameter(ParameterName.SongName, nextSong),
									new AnalyzerEventParameter(ParameterName.SPULAID, spla)
									)
							);
				}
				
                spla.previousSong = spla.currentlyPlayingSong;
                spla.currentlyPlayingSong = nextSong;
				if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"Generating media view event");
                Event mevt = new Event(new EventType(EventType.APPLICATION), new EventSubType(EventSubType.UPDATE));
                mevt.setUserType("MediaView");
                Vector atch = new Vector(2,0);
                atch.addElement(spla.getLocalSphereID().getReadablename());
                atch.addElement(new MediaMetaData("media/" + nextSong, true));
                mevt.setAttachment(atch);
				if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"Sending media view event");
				spla.sendMyEvent(mevt);
				
                String memtype = "";
                memtype = "AudioStart";
                long time = System.currentTimeMillis();
                /*try{
                    FileWriter fw = new FileWriter("/home/panoply/transitionMeasurements",true);
                    fw.append(spla.getLocalSphereID().getReadablename() + ":" + memtype + ":" + time + "\n");
                    fw.close();
                } catch(IOException ioe) {ioe.printStackTrace();}*/
                if(Debug.on) Debug.println(moduleName,Debug.INFO,
                        spla.getLocalSphereID().getReadablename() + ":" + memtype + ":" + time);
                
				if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"Playing " + nextSong);
				if(!spla.useNFS) SmartPartyUtils.playRemoteAudio(nextSong,SpherePrefs.getProperty("AudioOutputDevice"));
				else SmartPartyUtils.playAudioOverNFS(nextSong,SpherePrefs.getProperty("AudioOutputDevice"));

				if (PanoplyLogger.on){
					PanoplyLogger.logPanoplyEventProcessed(
							CodeID.SP_MEDIA_FILE_PLAY_PROCESSED,
							PanoplyAnalyzerEventTypes.SMART_PARTY_MEDIA_FILE_PLAY, 
							null, 			// unknown sender
							this, 
							anaevt,
							new AnalyzerEventParameter(
									new AnalyzerEventParameter(ParameterName.SongName, nextSong),
									new AnalyzerEventParameter(ParameterName.SPULAID, spla)
									)
							);
				}
				
				if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"Finished playing " + nextSong);
				isPlaying = false;
			}
		}
	}
	
	public void fadeOut() {
		
		synchronized(this) {
			if(isPlaying) {
				if(Debug.on) Debug.println("AudioPlayingThread", Debug.INFO,"Fading out audio");
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
						PanoplyAnalyzerEventTypes.SMART_PARTY_FADE_OUT_AUDIO,	// analyzerEventInterface
						this, 													// sender/creator
						SpherePrefs.getProperty("AudioOutputDevice") 			// receiver
						);
				if(!spla.useNFS)  SmartPartyUtils.fadeOutAudio(SpherePrefs.getProperty("AudioOutputDevice"));
				else SmartPartyUtils.fadeOutAudioNFS(SpherePrefs.getProperty("AudioOutputDevice"));
			}
		}
	}
}
