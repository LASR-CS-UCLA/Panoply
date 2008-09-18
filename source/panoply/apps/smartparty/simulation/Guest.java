package panoply.apps.smartparty.simulation;

import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Random;
import java.util.Vector;

import panoply.apps.smartparty.MediaMetaData;
import panoply.apps.smartparty.RatedContent;
import panoply.apps.smartparty.simulation.GuestPool.Vote;
import panoply.utils.SortedVector;
import sun.awt.windows.ThemeReader;

/**
 * Guest at the simulated smart party.<br><br>
 * Not to be confused with a Last.FM user's {@link GuestProfile}
 *
 */
public class Guest  {
	public static double PREFDECAYRATE = 1.0;//0.95; //1.0 means does not decay
	
	/**
	 * Tells us the source of the rating for the last song heard.
	 * @see #MISS
	 * @see #SONG
	 * @see #ARTIST
	 * @see #CFSONG
	 * @see #PARTYCF
	 */
	public int lastHitType = MISS;
	// begin hit type constants
	
	/**
	 * We have no source for a rating for the last song played.
	 * {@link #lastHitType} constant.
	 */
	public static final int MISS = 0;
	
	/**
	 * We have personally rated this song.
	 * {@link #lastHitType} constant.
	 */
	public static final int SONG = 1;
	
	/**
	 * We have ratings for other songs by this artist, and are 
	 * using the average rating of these songs for the last song heard.
	 * {@link #lastHitType} constant. 
	 */
	public static final int ARTIST = 2;
	
	/**
	 * We have a predicted rating for this song precalculated using collaborative filtering against
	 * all our Last.FM data.
	 * {@link #lastHitType} constant.
	 */
	public static final int CFSONG = 3;

	/**
	 * We got the rating for this song from the results of running collaborative filtering against
	 * guests present at the current party.
	 * {@link #lastHitType} constant.
	 * @see UserBasedCollaborativeFilter
	 */
	public static final int PARTYCF = 5;
	// end hit type constants
	
	Vector<MediaMetaData> songs;
	GuestPower power = new GuestPower();
	Random rng = new Random();
	
	int id;
	int numsongs;
	
	/**
	 * Total satisfaction that this guest has gained throughout the party.
	 */
	double totalRating = 0;
	
	/**
	 * The rating that this guest had for the last song played.
	 */
	double lastRating = 0;
	
	/**
	 * True if guest changed rooms last round.
	 */
	boolean changedRoomLastRound = false;
	
	/**
	 * True if guest has a vote coordinator
	 */
	boolean hasVCS = false;
	
	/**
	 * The vote coordinator for the group this guest is in.
	 */
	VoteCoordinator vcs = null;
	
	/**
	 * The attraction that this guest has to the group they are currently in.
	 */
	double vcsAttraction = 0;
	
	/**
	 * The {@link GuestPool} that this guest is a member of.
	 */
	GuestPool pool;

	/**
	 * The satisfaction history for this guest.
	 * @see MediaHistory 
	 */
	MediaHistory history = null;
	
	int currpref = 0;

	/**
	 * This guest's preference vector. Used for song selection and for determining satisfaction gained from songs heard.
	 */
	SortedVector<SimRatedContent> prefVector = new SortedVector<SimRatedContent>();
	
	/**
	 * This guest's artist preference vector. Used for voting, choosing {@linkplain VoteCoordinator vote coordination}
	 * groups, and determining satisfaction for songs which we know the artist, but not the particular song played.
	 */
	SortedVector<RatedContent> prefArtistVector = new SortedVector<RatedContent>();
	
	/**
	 * A hashtable of the same data in the {@linkplain #prefVector preference vector} to quickly lookup songs by name.
	 */
	Hashtable<String,SimRatedContent> prefHash = new Hashtable<String,SimRatedContent>();
	
	SortedVector<SimRatedContent> proxyPrefVector = new SortedVector<SimRatedContent>();
	SortedVector<RatedContent> proxyArtistVector = new SortedVector<RatedContent>();
	
	/**
	 * A hashtable of the same data in the {@linkplain #prefArtistVector artist preference vector} to quickly lookup artists by name.
	 */
	Hashtable<String,RatedContent> prefArtistHash = new Hashtable<String,RatedContent>();
	
	/**
	 * Predicted ratings for songs calculated at the start of this party using collaborative filtering
	 * on the guests present.
	 * @see UserBasedCollaborativeFilter
	 */
	Hashtable<String, Double> partyCFRatings = new Hashtable<String,Double>();
	
	/**
	 * Predicted ratings for songs precalculated using collaborative filtering on all
	 * the Last.FM data we have available. Data is stored in (song, rating) pairs.  
	 */
	Hashtable<String, Double> predictedRatings = new Hashtable<String,Double>();
	
	/**
	 * Number of songs heard that were matched to our media preferences directly.
	 * @see #SONG
	 */
	int songhits = 0;
	
	/**
	 * Number of songs heard that were matched to our media preferences indirectly, using the song's artist.
	 * @see #ARTIST
	 */
	int artisthits = 0;
	
	/**
	 * Number of songs heard that were matched to predictions made by the 
	 * collaborative filtering algorithm when run on the entire Last.FM preference database.
	 */
	int cfsonghits = 0;
	
	/**
	 * Number of songs heard that were matched to predictions made by the collaborative
	 * filtering algorithm when run on the guests present at the current party
	 * @see UserBasedCollaborativeFilter
	 */
	int partycfsonghits = 0;
	
	/**
	 * Number of songs heard for which no satisfaction was gained.
	 */
	int songmisses = 0;
	
	/**
	 * The highest rating this guest had for any song on the last ballot.
	 */
	double maxRatingOnBallot = 0;
	
	/**
	 * The room that the guest is currently in.
	 */
	int currentRoom;
	
	/**
	 * The netflix customer Id associated with this guest. Used to get predictions from collaborative filtering.
	 */
	int netflixCustomerId = -1;
	boolean isActive = true;
	public double sleepRate = 0.0;
	public int sleepRounds = 0;
	public int roundsLeftToSleep = 0;
	public int roundsAwake = 0;
	public int roundsLeftAwake = 0;
	public static double maxmin = 1024;
	Vector<Guest> proxied = new Vector<Guest>();
	public int messageCount = 0;
	
	/**
	 * The number of times that this guest has changed rooms. 
	 */
	public int numRoomChanges = 0;
	Vector<Double> satHistory;
	public Guest(int id, int numSongs, GuestPool p) {
		this.id = id;
		this.numsongs = numSongs;
		//sleepRound = rng.nextInt();
		songs = new Vector<MediaMetaData>();
		totalRating = 0;
		satHistory = new Vector<Double>();
		currentRoom = 0;
		history = new MediaHistory(this); 
		pool = p;
		rng.setSeed(100 + (id * SmartPartySimulation.ITERATIONS) + pool.iter);
	}

	public int hashCode() {
		return new Integer(id).hashCode();
	}
	public void processMedia(MediaPool pool) {
		MediaMetaData mmd;
		for(int i = 0; i<prefVector.size(); i++) {
			SimRatedContent song = prefVector.elementAt(i);
			mmd = new MediaMetaData(song.getName(),"","","","","");
			
			if(!pool.mediaMetaData.contains(mmd)) {
				pool.mediaMetaData.add(mmd);
				pool.mediaCount.put(mmd,new Integer(1));
			}  else {
				Integer cnt = pool.mediaCount.get(mmd);
				pool.mediaCount.put(mmd,++cnt);
			}
		}
	}
	
	public void cleanPrefs(MediaPool pool) {
		SortedVector<SimRatedContent> newPrefVector = new SortedVector<SimRatedContent>();
		Enumeration elems = prefVector.elements();
		MediaMetaData mmd;
		for(int i = 0; i<prefVector.size(); i++) {
			SimRatedContent song = prefVector.elementAt(i);
			mmd = new MediaMetaData(song.getName(),"","","","","");
			if(pool.mediaCount.get(mmd)!=null) newPrefVector.add(song);
		}
		prefVector = newPrefVector;
		if(prefVector.elementAt(0).getRating()<maxmin) maxmin = prefVector.elementAt(0).getRating();
		//System.out.println(id +": top song is rated : " + prefVector.elementAt(0).getRating() + " bottom song is : " + prefVector.elementAt(prefVector.size()-1).getRating());
	
		//TODO: clean artist vector as well, removing entries that the user does not have in 
		//their prefVector
	}
	
	public void assignMedia(MediaPool pool) {
		MediaMetaData mmd;
		/*if(numsongs>prefVector.size()) { 
			numsongs = prefVector.size();
		} else*/
			numsongs = prefVector.size()/2;
		
		for(int i = 0; i<numsongs; i++) {
			//SimRatedContent song = prefVector.elementAt(rng.nextInt(prefVector.size()));
			SimRatedContent song = prefVector.elementAt(i);
			//System.err.println(song);
			mmd = new MediaMetaData(song.getName(),"","","","","");
			while(songs.contains(mmd)) {
				song = prefVector.elementAt(rng.nextInt(prefVector.size()));
				mmd = new MediaMetaData(song.getName(),"","","","","");
			}
			songs.add(mmd);
		}
		
	
		
	}
	
	/**
	 * Assigns predicted ratings to this guest. These ratings are calculated by {@link UserBasedCollaborativeFilter}
	 * and are retrieved using {@link UserBasedCollaborativeFilter#getPartyCFRatings()}.
	 * Ratings are merged into {@link #prefVector} and {@link #prefHash} to be used in song selection.
	 * @param cfRatings The table of ratings predicted for this guest.
	 */
	public void usePartyCFRatings(Hashtable<String, Double> cfRatings){
		this.partyCFRatings = cfRatings;
		
		//System.err.println("Guest.usePartyCFRatings: Adding the following ratings to the guests prefVector: " + cfRatings.toString());
		
		for (String song : partyCFRatings.keySet()){
			SimRatedContent addedSong = new SimRatedContent(song, partyCFRatings.get(song));
			addedSong.setSource(SimRatedContent.PARTYCF);
			
			if (prefHash.contains(addedSong)) continue;	// we have a rating for this song from our personal media preferences
			
			prefHash.put(song, addedSong);
			prefVector.add(addedSong);
		}
	}
	
	/**
	 * Do we have at least one unplayed song by the specified artist?
	 * @param artist artist to look up
	 * @return true if there is at least 1 unplayed song by the artist.
	 */
	public boolean hasUnplayedSong(String artist) {
		for(SimRatedContent rc : prefVector) {
			if(rc.getName().startsWith(artist) && !rc.hasBeenHeard()) return true;
		}
		return false;
	}
	
	/**
	 * Get the {@link SimRatedContent} object associated with a song.
	 * @param mmd {@link MediaMetaData} object containing song name and other info.
	 * @return The {@link SimRatedContent} object associated with this users rating for the song.
	 */
	public SimRatedContent getRatedContent(MediaMetaData mmd) {
		if (mmd == null)
			return null;
		SimRatedContent rc = prefHash.get(mmd.getFilename());
		//if(rc!=null) System.out.println("Got exact hit from song hash");
		return rc;
		/*
		for(SimRatedContent rc : prefVector) {
			if(rc.getName().equals(mmd.getFilename()))
				return rc;
		}
		return null;
		*/
	}
	
	/**
	 * Return the rating this guest has for a song.
	 * @param song Song to look up.
	 * @return Rating this guest has for this song.
	 */
	public double getRating(String song) {
		SimRatedContent rc = prefHash.get(song);
		if(rc!=null) {
			//System.out.println("returning exact song rating");
			return rc.getRating();
		}
		else return 0;
/*
		for(SimRatedContent rc : prefVector) {
			if(rc.getName().equals(song))
				return rc.getRating();
		}
		return 0;*/
	}
	
	/**
	 * Get the precalculated predicted rating for this song
	 * @param song Song to lookup
	 * @return The predicted rating, or null if a prediction is not possible.
	 */
	public Double getPrecalculatedPrediction(String song){
		if (SmartPartySimulation.useNetflixProfiles){
			// netflix predictions are not precalculated since there are so many of them.
			// calculate a prediction for this user and song.
			// we CAN calculate a prediction for ANY movie and user, however.
			Double result = new Double(SmartPartySimulation.collaborativeFilter.getPrediction(this.netflixCustomerId, song));
			System.err.println("Guest.getPrecalculatedPrediction: " + result);
			return result;
		} else {
			// lastfm predictions are not complete, and are precalculated
			if (predictedRatings.containsKey(song)){
				return predictedRatings.get(song);
			} else {
				return null;
			}
		}
	}
	
	/**
	 * Checks to see if our collaborative filtering method has a precalculated rating for this song
	 * @param song Song to check for
	 * @return True if a predicted rating for this song can be generated with our precalculated collaborative filtering method.
	 */
	public boolean precalculatedPredictionExists(MediaMetaData song){
		if (song == null)
			return false;
		if (SmartPartySimulation.useNetflixProfiles)
			// we can always generate a prediction for netflix ratings
			return true;
		else {
			// see if a precalculated rating exists in our last.fm rating table
			return predictedRatings.containsKey(song.getFilename());
		}
	}

	public double getProxyRating(String song) {
		
		int maxlim = SmartPartySimulation.PROXYCAP < prefVector.size() ? SmartPartySimulation.PROXYCAP : prefVector.size();
		for(int i = 0;i<maxlim;i++) {
			SimRatedContent rc = prefVector.elementAt(i);
			if(rc.getName().equals(song))
				return rc.getRating();
		}
		return 0;
	}
	
	/**
	 * Look up the rating for the artist of this song for this artist.
	 * @param mmd Song to look up the artist rating for.
	 * @return Mean rating of the artist of this song.
	 */
	public RatedContent getArtistRating(MediaMetaData mmd) {
		if (mmd == null)
			return null;
		
		String fname = mmd.getFilename();
		if (!SmartPartySimulation.useNetflixProfiles && !SmartPartySimulation.USETRACKGOALS) {
			if (fname.indexOf('^') == -1)
				return null;
			else
				fname = fname.substring(0,fname.indexOf('^')).trim();
		}
		RatedContent rc = prefArtistHash.get(fname);
		/*if(rc!=null) {
			System.out.println("Returning exact artist rc");
		}*/
		return rc;
		/*
		for(SimRatedContent rc : prefArtistVector) {
			String fname = mmd.getFilename();
			if(rc.getName().equals(fname.substring(0,fname.indexOf('^')).trim()))
				return rc;
		}
		return null;*/
	}
	
	/**
	 * Lookup the rating for the artist of a given song for this user.
	 * @param song Song to look up the artist rating for.
	 * @return Mean rating of the artist of the song.
	 */
	public double getArtistRating(String song) {
		String fname = song;
		if (!SmartPartySimulation.useNetflixProfiles && !SmartPartySimulation.USETRACKGOALS) {
			if (fname.indexOf('^') == -1)
				return 0;
			else
				fname = fname.substring(0,fname.indexOf('^')).trim();
		}
		
		RatedContent rc = prefArtistHash.get(fname);
		if(rc!=null) {
			//System.out.println("Returning exact artist rating");
			return rc.getRating();
		}
		else return 0;
		/*
		for(RatedContent rc : prefArtistVector) {
			if(rc.getName().equals(song.substring(0,song.irng.setSeed(100);ndexOf('^')).trim()))
				return rc.getRating();
		}
		return 0;*/
	}
	
	public double getProxyArtistRating(String song) {
		int maxlim = SmartPartySimulation.PROXYCAP < prefArtistVector.size() ? SmartPartySimulation.PROXYCAP : prefArtistVector.size();
		for(int i = 0;i<maxlim;i++) {
			RatedContent rc = prefArtistVector.elementAt(i);
			if(rc.getName().equals(song.substring(0,song.indexOf('^')).trim()))
				return rc.getRating();rng.setSeed(100);
		}
		return 0;
	}
	
	/**
	 * @return The room that this guest is currently in.
	 */
	public int getCurrentRoom() {
		return currentRoom;
	}
	
	/**
	 * Assigns the preferences loaded into a {@link GuestProfile} to this guest. 
	 * @param profile Profile to get preferences from.
	 */
	public void assignPrefs(GuestProfile profile) {
		prefVector = new SortedVector<SimRatedContent>();
		for(SimRatedContent rc : profile.sortedContentVec) {
			rc.resetHasBeenHeard();
			prefVector.add(rc);
		}
		
		prefArtistVector = new SortedVector<RatedContent>();
		if (SmartPartySimulation.USETRACKGOALS){
			
			// populate the prefArtistVector with tracks so that they're used for group selection.
			for (SimRatedContent src : profile.sortedContentVec){
				RatedContent rc = new RatedContent(src.getName(), src.getPureRating());
				prefArtistVector.add(rc);
			}
			
		} else {
			for(RatedContent rc : profile.sortedArtistVec) {
				rc.resetDecay();
				prefArtistVector.add(rc);
			}
		}
	
		for(int j=0;j<prefVector.size();j++) {
			prefHash.put(prefVector.get(j).getName(),prefVector.get(j));
		}
		
		for(int j=0;j<prefArtistVector.size();j++) {
			prefArtistHash.put(prefArtistVector.get(j).getName(),prefArtistVector.get(j));
		}
		
		if (SmartPartySimulation.usePrecalculatedPredictionsForSatisfaction){
			predictedRatings = profile.precalculatedPredictions;
		}
		
		if (SmartPartySimulation.useNetflixProfiles)
			this.netflixCustomerId = Integer.valueOf(profile.name);
		
		/*
		 * Build average artist prefs
		 */
	}
	
	public void generatePrefs(MediaPool mediaprov) {
		//generate genre prefs
		//generate artist prefs
		Enumeration<MediaMetaData> songs = mediaprov.getSongs();
		while(songs.hasMoreElements()) {
			MediaMetaData item = songs.nextElement();
			SimRatedContent rc = new SimRatedContent(item.getFilename(),rng.nextInt(5)+1);
			//System.out.println("Guest " + id + " rates " + rc);
			prefVector.add(rc);
		}
	}
	
	public void timeStep() {
		
	}

	
	
	public String toString() {
		return new String("Guest ("+id+","+songs.size()+")");
	}
	
	
	public void incrementMessageCount() {
		messageCount++;
	}
	
	/**
	 * This function tells the guest which songs wound up being played at the party.
	 * The guest searches for ratings and records satisfactions for these songs. 
	 * @param songs A vector of songs played. Each item in the vector corresponds to a song played in a different room.
	 * @return 1 if our satisfaction is greater than 0, otherwise 0.
	 */
	public int heardSong(Vector<MediaMetaData> songs) {
		
		incrementMessageCount();
		
		if(songs == null || songs.size() == 0) {
			lastRating = 0;
			/*
			//update prefs for all other songs
			for(SimRatedContent rc : prefVector) {
				rc.updateDecay(PREFDECAYRATE);
			}
			*/
			prefVector.reSort();
			if(isActive) stayAwakeForSong(); //if we're active, discharge power
			return 0;
		}
		
		//song isn't null, so record rating
		
		//update prefs for this song
		SimRatedContent rce = getRatedContent(songs.elementAt(currentRoom));
		double rating;
		if(rce==null) {  
			if (SmartPartySimulation.USEARTISTINFO && getArtistRating(songs.elementAt(currentRoom)) != null){
			RatedContent rca = getArtistRating(songs.elementAt(currentRoom));
				rating = rca.getPureRating();
				System.out.println("Guest " + id + " in room " + currentRoom + " received sat of " + rating);
				lastHitType = ARTIST;
				totalRating += rating;// > 0 ? 1 : (rating == 0 ? 0 : -1);*/
				lastRating = rating;
				artisthits++;	// matched a song by knowing of the artist.
				//totalRating += rating > 0 ? 1 : 0;
				//create entry for this song so we can decay it properly
					SimRatedContent rc = new SimRatedContent(songs.elementAt(currentRoom).getFilename(),rating);
					rc.heardSong();
					prefVector.add(rc);
			} else if (precalculatedPredictionExists(songs.elementAt(currentRoom))){
				cfsonghits++; // matched a song by having a prediction for it.
				rating = getPrecalculatedPrediction((songs.elementAt(currentRoom).getFilename()));
				lastHitType = CFSONG;
				totalRating += rating;
				lastRating = rating;
				System.out.println("Guest " + id + " in room " + currentRoom + " received sat of " + rating + ", CF prediction hit");
				SimRatedContent rc = new SimRatedContent(songs.elementAt(currentRoom).getFilename(),rating);
				rc.heardSong();
				prefVector.add(rc);
			} else {
				songmisses++; // couldnt find a rating for this song.
				lastHitType = MISS;
				rating = 0;
				lastRating = 0;
				System.out.println("Guest " + id + " in room " + currentRoom + " received sat of " + 0 + ", CF prediction miss");
				if (songs.elementAt(currentRoom) != null){
					SimRatedContent rc = new SimRatedContent(songs.elementAt(currentRoom).getFilename(),0);
					rc.heardSong();
					prefVector.add(rc);
				}
			}
			//System.err.println("Guest has artist rating " + rce);
			
		}
		else {
			if (rce.getSource() == SimRatedContent.MYPREFS){
				songhits++;	// we have a hit in our preferences, we've heard of this song.
				lastHitType = SONG;
			}
			else if (rce.getSource() == SimRatedContent.PARTYCF){

				// the rating computed based on the guests at the party is a feasible guess to vote based on.
				// however, now that we've heard the song, we can have a more accurate guess at satisfaction
				// so, we change the rating to the rating computed by running the collaborative filtering
				// algorithm on all ~1150 profiles.
				
				// this is the rating calculated from the pool of all lastfm users we have data for. 
				Double precalculatedCFRating = getPrecalculatedPrediction(songs.elementAt(currentRoom).getFilename());
				
				if (precalculatedCFRating != null){
					rce.setRating(precalculatedCFRating);
					cfsonghits++;	// this rating came from doing collaborative filtering on all Last.FM profiles
					lastHitType = CFSONG;
				
					if (prefHash.get(rce.getName()).rating != precalculatedCFRating)
						System.out.println("PREFHASH AND PREFVECTOR NOT SAME RATINGS: " + precalculatedCFRating + " and " + prefHash.get(rce.getName()).rating);
				} else{
					//System.out.println("Song was PARTYCF source but doesnt exist in predictedRatings");
					partycfsonghits++;	// this rating came from runnung collaborative filtering on the guests present at the party.
					lastHitType = PARTYCF;
					// there was no entry in predictedratings. the cause is that neighborhoods and rating constraints are different.
					// we use the rating computed from party members then
				}
			}
			rating = rce.getRating();
			System.out.print("Guest " + id + " in room " + currentRoom + " received sat of " + rating);
			if (rce.getSource() == SimRatedContent.PARTYCF){
				System.out.print(", party CF prediction hit\n");
			} else
				System.out.print("\n");
			if (rce.hasBeenHeard()) {
				System.out.println("Guest " + id + " in room " + currentRoom + " has heard this song " + (rce.getNumTimesHeard() + 1) + " times.");
			}
			totalRating += rating;// > 0 ? 1 : (rating == 0 ? 0 : -1);
			lastRating = rating;
			//totalRating += rating > 0 ? 1 : 0;
			rce.heardSong();
			//rce.setDecay(Math.pow(GuestProfile.RATINGBASE,5)+Math.abs(rce.getRating()));
		}
		
		if(SmartPartySimulation.USEARTISTINFO == true) {
			RatedContent rca = getArtistRating(songs.elementAt(currentRoom));
			if(rca!=null)
				rca.setDecay(0.1);
		}
		
		/*
		//update prefs for all other songs
		for(SimRatedContent rc : prefVector) {
			rc.updateDecay(PREFDECAYRATE);
		}
		*/
		prefVector.reSort();
		
		// begin history recording
		// calculate and record satisfaction for all rooms
		Vector<Double> roomSats = new Vector<Double>();
		// record satisfaction for songs in all rooms in history for movement decisions.
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			MediaMetaData song = songs.elementAt(room);
			if (song == null){
				// no song played in this room
				// -1 indicates no song played in MediaHistory
				roomSats.add(-1.0);
				continue;
			}
			
			// try and pull satisfaction rating for this song
			SimRatedContent rc = getRatedContent(song);
			double satisfaction;	//value to be stored in MediaHistory for the song last played in this room.
			
			if (rc == null){
				// song not found
				RatedContent rca = null;
				if(SmartPartySimulation.USEARTISTINFO == true)
					// attempt to pull satisfaction rating based on artist.
					rca = getArtistRating(song);
				if (rca != null)
					satisfaction = rca.getPureRating();

				// we want to match against predicted ratings only if we were in the room where the unknown song played
				// if we just saw the song title, we wouldnt know we liked it
				// but if we were there to hear it, we can use the predicted rating.
				else if (room == currentRoom && precalculatedPredictionExists(song)){
					satisfaction = getPrecalculatedPrediction(song.getFilename());
				}
				else satisfaction = 0;
			}
			else satisfaction = rc.getRating();	// we have a rating for this song.
			
			roomSats.add(satisfaction);
		}
		history.recordSatisfaction(roomSats, currentRoom);
		// end history recording
		
		if(isActive) stayAwakeForSong(); //if we're active, discharge power
		if(rating>0) 
			return 1;
		else
			return 0;
	}

	public void skipSong(MediaMetaData song) {
		incrementMessageCount();
		//update prefs for this song
		SimRatedContent rce = getRatedContent(song);
		if(rce==null) {
			//System.err.println("Guest " + id + " doesn't have entry for song " + song);
		}
		else rce.heardSong();
		
		prefVector.reSort();		
	}
	
	public double getPower() {
		return power.remainingPower();
	}
	
	/**
	 * @return Total or cumulative satisfaction for this guest across the entire party.
	 */
	public double getTotalRating() {
		return totalRating;
	}
	
	/**
	 * @return The rating this guest had for the last song they heard in whichever room they were in.
	 */
	public double getLastRating() {
		return lastRating;
	}
	
	public void stayAwakeForSong() {
		power.dischargeMinutes(SmartPartySimulation.SONGLENGTH);
	}

	public void resetProxy() {
		proxied = new Vector<Guest>();
	}
	
	public boolean isActive() {
		return isActive;
	}

	public void setActive(boolean isActive) {
		this.isActive = isActive;
	}
	

	public double evaluateProxy(Guest compare) {
		incrementMessageCount();
		double proxyScore = 0;
		double tempScore = 0;
		for(int i = 0;i<10; i++) {
			tempScore = compare.getRating(prefVector.elementAt(0).getName());
			if(tempScore == 0)
				tempScore = compare.getRating(prefVector.elementAt(0).getName());
			proxyScore+= tempScore;
		}
		return proxyScore;
	}
	
	public boolean requestProxy(Guest proxiedFor) {
		incrementMessageCount();
		proxied.add(proxiedFor);
		return true;
	}
	
	public Vector<Guest> getProxied() {
		return proxied;
	}
	
	/**
	 * Have this guest vote on a list of playlists.<br>
	 * Guests add up their ratings for all the songs on a list, and then normalize 
	 * these scores to some number of votes. 
	 * @param ballot Table of playlists, stored in (Guest ID, Playlist) pairs.
	 * @return Table of votes, stored in (Guest ID, Number of Votes) pairs.
	 */
	public Hashtable<Integer, Double> getPlaylistVotes(Hashtable<Integer, Vector<SimRatedContent>> ballot){
		
		Hashtable <Integer, Double> myVotes = new Hashtable<Integer,Double>();
		
		for (Integer gid : ballot.keySet()){
			
			Vector<SimRatedContent> thisPlaylist = ballot.get(gid);
			Double thisListRating = 0.0;
			
			for (SimRatedContent rc : thisPlaylist){
				Double thisSongRating = 0.0;
				thisSongRating = getRating(rc.getName());
				if (thisSongRating == 0)
					thisSongRating = getArtistRating(rc.getName());
				thisListRating += thisSongRating;
			}
			
			if (thisListRating > 0)
				myVotes.put(gid, thisListRating);
		}
		
		Double totalVote = 0.0;
		
		for (Integer gid : myVotes.keySet()){
			Double vote = myVotes.get(gid);
			totalVote += vote;
		}
		
		for (Integer gid : myVotes.keySet()){
			Double normalizedVote = myVotes.get(gid) * (10 / totalVote);
			myVotes.put(gid, normalizedVote);
		}
		
		return myVotes;
	}
	
	/**
	 * Get this guest's votes for a list of candidates.<br>
	 * Find this guest's rating for each song on the ballot, then normalize these ratings to some constant number of votes.
	 * If one song dominates the votes, assign all our votes to it.
	 * @param candidates List of songs to vote on.
	 * @return List of songs in which {@link SimRatedContent#getRating()} returns our votes for the song. 
	 */
	public SortedVector<SimRatedContent> getVotes(SortedVector<SimRatedContent> candidates) {
		SortedVector<SimRatedContent> voteVector = new SortedVector<SimRatedContent>();
		double totalVote = 0;
		incrementMessageCount();
		for(SimRatedContent rc : candidates) {
			
			double myVote = getRating(rc.getName());
			if (myVote == 0){
				if (SmartPartySimulation.PARTYMODE == SmartPartySimulation.VOTENEWMUSIC){
					// in this mode we favor songs we havent heard before.
					myVote = SmartPartySimulation.NEWMUSICRATING;
				} 
				else if (SmartPartySimulation.PARTYMODE == SmartPartySimulation.COORDINATEVOTENEWMUSIC){
					if (SmartPartySimulation.USEATTRACTFORNEWMUSICRATING)
						myVote = vcsAttraction;
					else
						myVote = SmartPartySimulation.NEWMUSICRATING;
				}
				else if(SmartPartySimulation.USEARTISTINFO)
					myVote = getArtistRating(rc.getName());
			}
			
			if (SmartPartySimulation.PARTYMODE == SmartPartySimulation.STRONGPREFVOTE)
				if (myVote < SmartPartySimulation.STRONGPREFVOTETHRESHOLD)
					myVote = 0;
			
			if(myVote>0) {//Math.pow(GuestProfile.RATINGBASE,3)) {
					voteVector.add(new SimRatedContent(rc.getName(),myVote));
			} 
			
		}
		if(voteVector.size()>1) {
			if(oneSongDominates(voteVector)) {
				SimRatedContent topPick = voteVector.elementAt(0);
				voteVector = new SortedVector<SimRatedContent>();
				voteVector.add(topPick);
			}
		}
		
		this.maxRatingOnBallot = 0;
		
		for(SimRatedContent rc : voteVector){
			double rating = rc.getRating();
			totalVote += rating;
			
			if (rating > this.maxRatingOnBallot)
				this.maxRatingOnBallot = rating;
		}
		
		for(SimRatedContent rc : voteVector) 
			rc.setRating(rc.getRating()*(10/totalVote));

		
		//what happens if we haven't voted for anything?
		//no positive rankings possible, thus we need to vote for whatever
		//maximizes our happiness -- zeros are better than negatives
		
		
		
		/*
		int halfsize = voteVector.size()/2;
		//System.out.println("half size is " + halfsize);
		while(voteVector.size() > halfsize) 
			voteVector.remove(halfsize);
		*/
		return voteVector;
	}
	
	public SortedVector<SimRatedContent> getProxyVotes(SortedVector<SimRatedContent> candidates, 
													SortedVector<SimRatedContent> guestVote) {
		SortedVector<SimRatedContent> voteVector = new SortedVector<SimRatedContent>();
		incrementMessageCount();
		for(Guest g : proxied) {
			SortedVector<SimRatedContent> proxyVote = new SortedVector<SimRatedContent>();
			double totalVote = 0;
			for(SimRatedContent rc : candidates) {
				double myVote = g.getProxyRating(rc.getName());
				if(SmartPartySimulation.USEARTISTINFO)
					if(myVote==0) myVote = g.getProxyArtistRating(rc.getName());
				if(myVote>0) {//Math.pow(GuestProfile.RATINGBASE,3)) { 
						System.out.println("Proxy "+ SmartPartySimulation.DYNAMISM +" for " + g.id + " vote: " + rc);
						proxyVote.add(new SimRatedContent(rc.getName(),myVote));
				} 
				
			}
			
			/*
			if(proxyVote.size() == 0) { //no votes, so vote for anything that is >=0
				for(SimRatedContent rc : candidates) {
					double myVote = g.getProxyRating(rc.getName());
					if(SmartPartySimulation.USEARTISTINFO)
						if(myVote>=0)
							proxyVote.add(new SimRatedContent(rc.getName(),1));
					} 
					
				}
			*/
			
			for(SimRatedContent rc : proxyVote) 
				totalVote +=rc.getRating();
			for(SimRatedContent rc : proxyVote) { 
				rc.setRating(rc.getRating()*(10/totalVote));
				voteVector.add(rc);
			}
			
		}
		return voteVector;
	}

	/**
	 * Determines if one song dominates our vote vector.
	 * @param votes A vector of songs that we have assigned votes to.
	 * @return True if one song dominates this vote vector.
	 */
	public boolean oneSongDominates(SortedVector<SimRatedContent> votes) {
		if(votes.size()<2) return true;
		SimRatedContent rc = votes.elementAt(0);
		double restOfRatings=0;
		for(int i=1;i<votes.size();i++) {
			restOfRatings+=votes.elementAt(i).getRating();
		}
		if(rc.getRating()>restOfRatings) return true;
		return false;
		
	}
	
	/**
	 * @return True if this guest has a {@link VoteCoordinator}
	 */
	public boolean hasVCS() {
		if(vcs!=null) return true;
		else return false;
	}

	/**
	 * Sets {@link #hasVCS}, which is true if the guest has a {@link VoteCoordinator}.
	 * @param hasVCS
	 */
	public void setHasVCS(boolean hasVCS) {
		this.hasVCS = hasVCS;
	}
	
	/**
	 * Removes this guest from their {@linkplain VoteCoordinator vote coordination group}.
	 */
	public void clearVCS() {
		if(vcs!=null) {
			vcs.remove(this);
		}
		vcs = null;
	}
	
	/**
	 * Sets the {@link VoteCoordinator} for this guest.
	 * @param vc New {@link VoteCoordinator} for this guest.
	 */
	public void setVCS(VoteCoordinator vc) {
		incrementMessageCount();
		vcs = vc;
	}
	
	/**
	 * Calculate this guest's attraction to their current {@linkplain VoteCoordinator vote coordination group}.
	 * @return Attraction to the current vote coordination group.
	 */
	public double getAttract() {
		
		if(vcs!=null) return vcs.calculateAttraction(this);
		else return 0.0;
	}

	
	public double getAttractThreshold() {
		double result = 0;
		Vector<Double> satDensity = new Vector<Double>();
		satDensity.setSize(5);
		Vector<Double> thresholds = new Vector<Double>();
		thresholds.setSize(5);
		double currthreshold = 1000000;
		int currSatElem = -1;
		for(int i = 0;i<prefArtistVector.size();i++) {
			RatedContent rc = prefArtistVector.elementAt(i);
			if(rc.getRating()<currthreshold) {
				currSatElem++;
				if(thresholds.size()<=currSatElem) thresholds.setSize(currSatElem+10);
				thresholds.set(currSatElem,rc.getRating());
				currthreshold = rc.getRating();
				
			}
			if(satDensity.size()<=currSatElem) satDensity.setSize(currSatElem+10);
			if(satDensity.elementAt(currSatElem)==null) satDensity.set(currSatElem,rc.getRating());
			else {
				Double d = satDensity.elementAt(currSatElem);
				d += rc.getRating();
				satDensity.set(currSatElem,d);
			}
			
			
		}
		
		System.out.println("Guest Sat " + id);
		for(int i = 0; i<satDensity.size();i++) {
			
			System.out.println("Sat Density " + thresholds.elementAt(i) + ": " +  satDensity.elementAt(i));
		}
		
/*		if(thresholds.elementAt(2)==null) {
			if(thresholds.elementAt(1)==null) {
				return 0;
			} else return (thresholds.elementAt(1));
		}
		else*/
		return thresholds.elementAt(0);
	}
	
	/**
	 * @return The number of times that this guest has changed rooms in this party.
	 */
	public int getNumRoomChanges(){
		return numRoomChanges;
	}
	
	/**
	 * The guest attempts to improve the artist goals of their current {@link VoteCoordinator}
	 * by recommending artists to replace other artists on the group's list of artist goals.
	 * These recommendations may or may not be accepted by the {@link VoteCoordinator}.
	 */
	public void improveVCSGoals() {
		boolean loopedonce = false;
		if(hasVCS()) {
			System.out.println("Guest " + id + " trying to improve VCS");
			boolean improved = false;
			int goalsize = vcs.goals.size();
			boolean checkedGoal[] = new boolean[goalsize];
			int currgoal = 0;
			int goals = goalsize;
			int prefsize = prefArtistVector.size();
			
			int rounds = 0;
			int attempts = 0;
			//System.out.println("Currgoal: " + currgoal);
			while(!improved && attempts < 10) {// && currpref<7) {
			//while(!improved && currpref<prefArtistVector.size()) {// && currpref<7) {
				goals = goalsize;
				
				for(int i = 0;i<goalsize;i++) 
					checkedGoal[i] = false;
				while(!improved && goals>=0 && attempts<10) {
					if(currpref == prefsize) { 
						currpref = 0;
						if(loopedonce) attempts = 10;
						loopedonce = true;
					}
					//System.out.println(goalsize==0);
					currgoal = Math.abs(rng.nextInt() % goalsize);
					
					while(checkedGoal[currgoal]==true ) {
						currgoal = Math.abs(rng.nextInt() % goalsize);
						//if(!vcs.canRemove(vcs.goals.elementAt(currgoal))) checkedGoal[currgoal] = true;
					}
					goals--;
					System.out.println("Trying to improve goals...");
					
					System.out.println("VCS Currgoal: " + currgoal + ", currpref: " + currpref);

					if(!vcs.goals.contains(prefArtistVector.elementAt(currpref).getName())) {
						//System.err.println(vcs.goals.size() + " currgoal " + currgoal);
						
						//if( (hasUnplayedSong(prefArtistVector.elementAt(currpref).getName()) && ( (getArtistRating(vcs.goals.elementAt(currgoal)) <
						 //    getArtistRating(prefArtistVector.elementAt(currpref).getName() )) ||  !hasUnplayedSong(vcs.goals.elementAt(currgoal))) )) {
						if( getArtistRating(vcs.goals.elementAt(currgoal)) < getArtistRating(prefArtistVector.elementAt(currpref).getName() )) {
							
							System.out.println("VCS: Guest " + id + " proposing" + prefArtistVector.elementAt(currpref).getName() + " to replace " + vcs.goals.elementAt(currgoal));
							incrementMessageCount();
							rounds++;
							attempts++;
							improved = vcs.proposeAlternateArtist(prefArtistVector.elementAt(currpref).getName(),vcs.goals.elementAt(currgoal), this);
							if(improved) 
								System.out.println("Guest " + id + " improved goals for VCS");
						}
					} else {
						//System.out.println("VCS goals already contains " +prefArtistVector.elementAt(currpref).getName()+","+vcs.goals.contains(prefArtistVector.elementAt(currpref).getName()));
						//break;
					}
					
				}
				currpref++;
			}
			//System.out.println("GC - took " + rounds + " with " + vcs.guests.size() + " guests to improve");
		}
	}
	
	/*
	 * this function chooses the room for the guest to be in next round
	 * 
	 * it delegates its function to a mobility model specific function
	 * based on the value of SmartPartySimulation.MOBILITYMODEL
	 * 
	 * it takes no argument (since guest has all the data to decide its next move)
	 * and returns the room the guest will be in for the next round.
	 */
	/**
	 * Chooses the room for the guest to be in next round. Room changing is based on {@link SmartPartySimulation#MOBILITYMODEL}.
	 * @return The room that the guest will be in for the next round.
	 */
	public int nextRoom(){
		int nextRoom;
		
		switch(SmartPartySimulation.MOBILITYMODEL){
			case SmartPartySimulation.RANDOM: nextRoom = nextRoomRandom(); break;
			case SmartPartySimulation.NOMOVE: nextRoom = currentRoom; break;
			case SmartPartySimulation.THRESHOLDRANDOM: nextRoom = nextRoomThresholdRandom(); break;
			case SmartPartySimulation.THRESHOLDLEASTCROWDED: nextRoom = nextRoomThresholdLeastCrowded(); break;
			case SmartPartySimulation.THRESHOLDHIGHESTSAT: nextRoom = nextRoomThresholdHighestSat(false); break;
			case SmartPartySimulation.THRESHOLDHIGHESTSATCOMMIT: nextRoom = nextRoomThresholdHighestSat(true); break;
			case SmartPartySimulation.THRESHOLDRANDOMPOPWEIGHTED: nextRoom = nextRoomRandomPopWeighted(); break;
			case SmartPartySimulation.VCBASED: nextRoom = nextRoomVCAttraction(); break;
			default: nextRoom = currentRoom; break;
		}
		
		if (currentRoom != nextRoom){
			// clear history of heard songs
			history.guestChangedRooms();
			
			// update number of room changes for this guest.
			numRoomChanges++;
			
			// set flag that guest changed rooms.
			changedRoomLastRound = true;
		}
		else {
			changedRoomLastRound = false;
		}
	
		//move to next room;
		currentRoom = nextRoom;		
		
		//report the movement, in case caller is interested.
		return nextRoom;
	}
	
	/**
	 * Pick the next room randomly.
	 * @return The room that the guest will be in for the next round.
	 * @see SmartPartySimulation#RANDOM 
	 */
	int nextRoomRandom(){
		// pick a room randomly...
		return rng.nextInt(SmartPartySimulation.NUMROOMS);
	}
	
	/**
	 * Decide to move based on if our average satisfaction with this room for the 
	 * {@linkplain SmartPartySimulation#MEDIAHISTORYLENGTH last few songs} has dropped 
	 * below a certain {@linkplain SmartPartySimulation#SATTHRESHOLD threshold}.
	 * If so, choose the next room at random.
	 * @return The room that the guest will be in for the next round.
	 * @see SmartPartySimulation#THRESHOLDRANDOM
	 */
	int nextRoomThresholdRandom() {
		// decide movement based on if our average satisfaction with
		// this room has dropped below a certain threshold
		// threshold used is SmartPartySimulation.SATTHRESHOLD
		// number of songs to average is SmartPartySimulation.MEDIAHISTORYLENGTH
		
		// if below threshold, pick new room from all rooms at random (including current room).
		
		if (SmartPartySimulation.GIVEROOMACHANCE && history.numSongsHeardHere() < SmartPartySimulation.MEDIAHISTORYLENGTH[SmartPartySimulation.MOBILITYMODEL])
			// we havent been in this room long enough to pass judgement
			return currentRoom;
		
		if (history.averageSatisfactionInRoom(currentRoom) <= SmartPartySimulation.SATTHRESHOLD[SmartPartySimulation.MOBILITYMODEL]){
			// average satisfaction is below SATTHRESHOLD, seek better room

			// return random room
			return rng.nextInt(SmartPartySimulation.NUMROOMS);
		} else {
			// we stay in current room. average satisfaction is above SATTHRESHOLD
			return currentRoom;
		}
			
		
	}
	
	/**
	 * Decide to move based on if our average satisfaction with this room for the 
	 * {@linkplain SmartPartySimulation#MEDIAHISTORYLENGTH last few songs} has dropped 
	 * below a certain {@linkplain SmartPartySimulation#SATTHRESHOLD threshold}.
	 * If so, choose the least crowded room to be our next room 
	 * @return The room that the guest will be in for the next round.
	 * @see SmartPartySimulation#THRESHOLDLEASTCROWDED
	 */
	int nextRoomThresholdLeastCrowded() {
		// decide movement based on if our average satisfaction with
		// this room has dropped below a certain threshold
		// threshold used is SmartPartySimulation.SATTHRESHOLD
		// number of songs to average is SmartPartySimulation.MEDIAHISTORYLENGTH
		
		if (SmartPartySimulation.GIVEROOMACHANCE && history.numSongsHeardHere() < SmartPartySimulation.MEDIAHISTORYLENGTH[SmartPartySimulation.MOBILITYMODEL])
			// we havent been in this room long enough to pass judgement
			return currentRoom;
		
		if (history.averageSatisfactionInRoom(currentRoom) < SmartPartySimulation.SATTHRESHOLD[SmartPartySimulation.MOBILITYMODEL]){
			// average satisfaction is below SATTHRESHOLD, seek better room
			
			// find lowest population
			int minPopulation = pool.roomPopulation[0];
			for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++)
				if (pool.roomPopulation[room] < minPopulation)
					minPopulation = pool.roomPopulation[room];
			
			// pick at random if rooms have equivalent lowest populations
			Vector<Integer> rooms = new Vector<Integer>();
			for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++)
				if (pool.roomPopulation[room] == minPopulation)
					rooms.add(room);
			
			// return a random room amongst the rooms with minPopulation guests.
			return rooms.elementAt(rng.nextInt(rooms.size()));
			
		} else {
			// we stay in current room. average satisfaction is above SATTHRESHOLD
			return currentRoom;
		}
	}
	
	/**
	 * Decide to move based on if our average satisfaction with this room for the 
	 * {@linkplain SmartPartySimulation#MEDIAHISTORYLENGTH last few songs} has dropped 
	 * below a certain {@linkplain SmartPartySimulation#SATTHRESHOLD threshold}.
	 * If so, choose the room that has played songs we have the highest ratings for as
	 * our next room.
	 * @return The room that the guest will be in for the next round.
	 * @see SmartPartySimulation#THRESHOLDHIGHESTSAT
	 */
	int nextRoomThresholdHighestSat(boolean commit) {
		// decide movement based on if our average satisfaction with
		// this room has dropped below a certain threshold
		// threshold used is SmartPartySimulation.SATTHRESHOLD
		// number of songs to average is SmartPartySimulation.MEDIAHISTORYLENGTH
		
		if (SmartPartySimulation.GIVEROOMACHANCE && history.numSongsHeardHere() < SmartPartySimulation.MEDIAHISTORYLENGTH[SmartPartySimulation.MOBILITYMODEL])
			// we havent been in this room long enough to pass judgement
			return currentRoom;
		
		if (history.averageSatisfactionInRoom(currentRoom) < SmartPartySimulation.SATTHRESHOLD[SmartPartySimulation.MOBILITYMODEL])
			// average satisfaction is below SATTHRESHOLD, seek better room
			
			// find highest satisfaction
			if (commit) // we are committed to moving to a new room, even if current room is highest satisfaction
				// passing current room tells the selection function to exclude the current room.
				return history.highestAvgSatRoom(currentRoom);
		
			else return history.highestAvgSatRoom();	// "nextRoom" may be same as current room.
		else
			// we stay in current room. average satisfaction is above SATTHRESHOLD
			return currentRoom;
		
	}
	
	/**
	 * Calculate the population of a room not counting this guest. 
	 * Useful to know how many people this guest would be "voting against".
	 * @param room Room to calculate population for.
	 * @return Room population. Possibly room population -1, if this guest is included in the room population.
	 */
	int roomPopMinusMe(int room){
		
		if (room == currentRoom)
			return pool.roomPopulation[room] - 1;
		else
			return pool.roomPopulation[room];
	}
	
	/**
	 * Decide to move based on if our average satisfaction with this room for the 
	 * {@linkplain SmartPartySimulation#MEDIAHISTORYLENGTH last few songs} has dropped 
	 * below a certain {@linkplain SmartPartySimulation#SATTHRESHOLD threshold}.
	 * If so, choose the next room at random, but give more weight to rooms with less guests in them.
	 * @return The room that the guest will be in for the next round.
	 * @see SmartPartySimulation#THRESHOLDRANDOMPOPWEIGHTED
	 */
	int nextRoomRandomPopWeighted(){

		// room populations do not include this guest
		// we want to know how many people we're voting against
		// a room where we are alone means lots of our favorite songs are playing
		//
		// next room chosen at random
		// however, more weight is given to rooms wtih lower population
		// weight for room is (NUMGUESTS/roomPopulation[room])^1.7
		// normalized to 1000
		// add such that if roomScore[room-1] < x < roomScore[room], we choose room
		// in other words, roomScore[room] holds the max number for choosing room
		// then rng.nextInt(1000) chooses next room.
		
		if (SmartPartySimulation.GIVEROOMACHANCE && history.numSongsHeardHere() < SmartPartySimulation.MEDIAHISTORYLENGTH[SmartPartySimulation.MOBILITYMODEL])
			// we havent been in this room long enough to pass judgement
			return currentRoom;
		
		if (history.averageSatisfactionInRoom(currentRoom) < SmartPartySimulation.SATTHRESHOLD[SmartPartySimulation.MOBILITYMODEL]){
			// average satisfaction is below SATTHRESHOLD, seek better room
			
			//check for empty rooms, if any exist, choose randomly between them
			//if we are alone in a room, it is considered empty 
			Vector<Integer> emptyRooms = new Vector<Integer>();
			for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++)
				if (roomPopMinusMe(room) == 0)
					emptyRooms.add(room);
			
			if (emptyRooms.size() != 0)
				return (emptyRooms.elementAt(rng.nextInt(emptyRooms.size())));
			
			// this stores the weights for each room
			double roomScore[] = new double[SmartPartySimulation.NUMROOMS];
			
			// calculate raw room scores
			for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++)
				// roomScore[room] = (NUMGUESTS - 1 / roomPopMinusMe)^2
				roomScore[room] = Math.pow((SmartPartySimulation.NUMGUESTS - 1) / roomPopMinusMe(room), 1.7);
			
			// normalize scores to 1000
			double sum = 0;
			for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++)
				sum += roomScore[room];
			
			for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++)
				roomScore[room] = (roomScore[room] * 1000 / sum);
			
			// now,  add such that if roomScore[room-1] < x < roomScore[room], we choose room
			for (int room = 1; room < SmartPartySimulation.NUMROOMS; room++)
				roomScore[room] += roomScore[room-1];
				
			// pick a number
			int x = rng.nextInt(1000);
			
			int nextRoom = 0;
			// see where this number fell, choose a room based on weights
			while (x > roomScore[nextRoom] && nextRoom + 1 < SmartPartySimulation.NUMROOMS) nextRoom++;
			
			return nextRoom;
						
		} else {
			// we stay in current room. average satisfaction is above SATTHRESHOLD
			return currentRoom;
		}
	}
	
	/**
	 * Decide to move based on if our average satisfaction with this room for the 
	 * {@linkplain SmartPartySimulation#MEDIAHISTORYLENGTH last few songs} has dropped 
	 * below a certain {@linkplain SmartPartySimulation#SATTHRESHOLD threshold}.
	 * If so, evaluate all {@link VoteCoordinator}s and choose the room that contains
	 * the group we are most attracted to.
	 * @return The room that the guest will be in for the next round.
	 */
	int nextRoomVCAttraction(){
		// move to the room that contains the VC we are most attracted to.
		// calculate attraction in the same way as we do in finding a new group in one room.
		
		// find the maximum attraction out of the vcs in each room.
		int candidateRoom = 0;
		double candidateAttraction = Double.NEGATIVE_INFINITY;
		
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			
			for (VoteCoordinator v : pool.vcs.elementAt(room)){
				double thisAttraction = v.calculateAttraction(this);
				if (thisAttraction > candidateAttraction){
					candidateAttraction = thisAttraction;
					candidateRoom = room;
				}
			}
		}
		
		// move to that room if the attraction is greater than the threshold we use for switching VCs
		if (candidateAttraction > SmartPartySimulation.ATTRACTTHRESHOLD)
			return candidateRoom;
			
		return currentRoom;
	}
	
	public int getID() {
		return id;
	}

	public void setID(int id) {
		this.id = id;
	}
	
	/**
	 * 
	 * @return number of songs we heard that we have a rating for.
	 */
	public int getSongHits() { return songhits; }
	
	/**
	 * 
	 * @return number of songs we heard that we had an artist rating for.
	 */
	public int getArtistHits() { return artisthits; }
	
	/**
	 * 
	 * @return number of songs we heard that whose rating came from
	 *			running {@link UserBasedCollaborativeFilter}ing on all Last.FM profiles..
	 */
	public int getCFSongHits() { return cfsonghits; }
	
	/**
	 * 
	 * @return number of songs that we had no rating for.
	 */
	public int getSongMisses() { return songmisses; }
	
	/**
	 * 
	 * @return number of songs we heard that the rating came from running 
	 * 			{@link UserBasedCollaborativeFilter}ing on the party guests.
	 */
	public int getPartyCFSongHits() { return partycfsonghits; }
}





/*
public void updateOverlap(Guest[] guests) {
	overlap = new Hashtable();
	for(int i = 0;i< songs.size();i++)
		overlap.put(songs.elementAt(i),new Integer(1));
	
	if(peers.size()>0)
		for(int i = 0;i<peers.size();i++) {
			Vector peerSongs = peers.elementAt(i).songs;
			for(int j = 0;j< peerSongs.size();j++) {
				Integer songVal = (Integer) overlap.get(peerSongs.elementAt(j));
				if(songVal==null)
					overlap.put(peerSongs.elementAt(j),new Integer(1));
				else
					overlap.put(peerSongs.elementAt(j),++songVal);
			}
		}
	
	for(int i = 0;i<guests.length;i++) {
		Guest tGuest = guests[i];
		Vector guestSongs = tGuest.songs;
		for(int j = 0;j<guestSongs.size();j++) {
			Integer songVal = (Integer) overlap.get(guestSongs.elementAt(j));
			if(songVal == null) {
				overlap.put(guestSongs.elementAt(j),new Integer(1));
			}
			else {
				//
				overlap.put(guestSongs.elementAt(j),++songVal);
			}
		}
		if(tGuest.peers.size()>0) {
			for(int k=0;k<tGuest.peers.size();k++) {
				Vector peerSongs = tGuest.peers.elementAt(k).songs;
			for(int j = 0;j< peerSongs.size();j++) {
					Integer songVal = (Integer) overlap.get(peerSongs.elementAt(j));
					if(songVal==null)
						overlap.put(peerSongs.elementAt(j),new Integer(1));
					else
						overlap.put(peerSongs.elementAt(j),++songVal);
				}
			}
				 
		}
		
	}
		
}

public float calculateOverlap() {
	Integer runningTotal = 0;
	for(int i = 0;i<songs.size();i++)
		runningTotal += (Integer) overlap.get(songs.elementAt(i));
	
	//System.out.println("RunningTotal: " + runningTotal);
	//System.out.println("Num of Songs: " + songs.size());
	float overlapVal = runningTotal/(float)songs.size();
	return overlapVal;
}

public float songFraction() {
	return ((float) overlap.size()) / ((float) songs.size());
}
*/