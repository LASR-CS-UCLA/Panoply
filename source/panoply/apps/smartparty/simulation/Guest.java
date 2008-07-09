package panoply.apps.smartparty.simulation;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.Random;
import java.util.Vector;
import panoply.apps.smartparty.MediaMetaData;
import panoply.apps.smartparty.RatedContent;
import panoply.utils.SortedVector;

public class Guest  {
	public static double PREFDECAYRATE = 1.0;//0.95; //1.0 means does not decay
	
	Vector<MediaMetaData> songs;
	GuestPower power = new GuestPower();
	static Random rng = new Random();
	static {
		rng.setSeed(100);
	}
	int id;
	int numsongs;
	double totalRating = 0;
	double lastRating = 0;
	boolean changedRoomLastRound = false;
	boolean hasVCS = false;
	VoteCoordinator vcs = null;
	GuestPool pool;
	
	MediaHistory history = null;
	
	int currpref = 0;
	SortedVector<SimRatedContent> prefVector = new SortedVector<SimRatedContent>();
	SortedVector<RatedContent> prefArtistVector = new SortedVector<RatedContent>();
	Hashtable<String,SimRatedContent> prefHash = new Hashtable<String,SimRatedContent>();
	
	SortedVector<SimRatedContent> proxyPrefVector = new SortedVector<SimRatedContent>();
	SortedVector<RatedContent> proxyArtistVector = new SortedVector<RatedContent>();
	Hashtable<String,RatedContent> prefArtistHash = new Hashtable<String,RatedContent>();
	
	int currentRoom;
	boolean isActive = true;
	public double sleepRate = 0.0;
	public int sleepRounds = 0;
	public int roundsLeftToSleep = 0;
	public int roundsAwake = 0;
	public int roundsLeftAwake = 0;
	public static double maxmin = 1024;
	Vector<Guest> proxied = new Vector<Guest>();
	public int messageCount = 0;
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
	
	//do we have at least one unplayed song by the specified artist?
	public boolean hasUnplayedSong(String artist) {
		for(SimRatedContent rc : prefVector) {
			if(rc.getName().startsWith(artist) && !rc.hasBeenHeard()) return true;
		}
		return false;
	}
	
	public SimRatedContent getRatedContent(MediaMetaData mmd) {
		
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

	public double getProxyRating(String song) {
		
		int maxlim = SmartPartySimulation.PROXYCAP < prefVector.size() ? SmartPartySimulation.PROXYCAP : prefVector.size();
		for(int i = 0;i<maxlim;i++) {
			SimRatedContent rc = prefVector.elementAt(i);
			if(rc.getName().equals(song))
				return rc.getRating();
		}
		return 0;
	}
	
	public RatedContent getArtistRating(MediaMetaData mmd) {
		String fname = mmd.getFilename();
		fname = fname.substring(0,fname.indexOf('^')).trim();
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
	
	public double getArtistRating(String song) {
		String fname = song;
		if(fname.indexOf('^')!=-1)
			fname = fname.substring(0,fname.indexOf('^')).trim();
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
	
	public int getCurrentRoom() {
		return currentRoom;
	}
	
	public void assignPrefs(GuestProfile profile) {
		prefVector = new SortedVector<SimRatedContent>();
		for(SimRatedContent rc : profile.sortedContentVec) {
			rc.resetHasBeenHeard();
			prefVector.add(rc);
		}
	
		prefArtistVector = new SortedVector<RatedContent>();
		for(RatedContent rc : profile.sortedArtistVec) {
			rc.resetDecay();
			prefArtistVector.add(rc);
		}
	
		for(int j=0;j<prefVector.size();j++) {
			prefHash.put(prefVector.get(j).getName(),prefVector.get(j));
		}
		
		for(int j=0;j<prefArtistVector.size();j++) {
			prefArtistHash.put(prefArtistVector.get(j).getName(),prefArtistVector.get(j));
		}
		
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
			RatedContent rca = null;
			if(SmartPartySimulation.USEARTISTINFO == true)
				rca = getArtistRating(songs.elementAt(currentRoom));
			if(rca!=null) { //we rated this artist, record the rating
				 rating = rca.getPureRating();
				System.out.println("Guest " + id + " in room " + currentRoom + " received sat of " + rating);
				totalRating += rating;// > 0 ? 1 : (rating == 0 ? 0 : -1);*/
				lastRating = rating;
				//totalRating += rating > 0 ? 1 : 0;
				//create entry for this song so we can decay it properly
					SimRatedContent rc = new SimRatedContent(songs.elementAt(currentRoom).getFilename(),rating);
					rc.heardSong();
					prefVector.add(rc);
			} else {
				rating = 0;
				lastRating = 0;
				System.out.println("Guest " + id + " in room " + currentRoom + " received sat of " + 0);
				SimRatedContent rc = new SimRatedContent(songs.elementAt(currentRoom).getFilename(),0);
				rc.heardSong();
				prefVector.add(rc);
			}
			//System.err.println("Guest has artist rating " + rce);
			
		}
		else {
			rating = rce.getRating();
			System.out.println("Guest " + id + " in room " + currentRoom + " received sat of " + rating);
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
	
	public double getTotalRating() {
		return totalRating;
	}
	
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
	
	public SortedVector<SimRatedContent> getVotes(SortedVector<SimRatedContent> candidates) {
		SortedVector<SimRatedContent> voteVector = new SortedVector<SimRatedContent>();
		double totalVote = 0;
		incrementMessageCount();
		for(SimRatedContent rc : candidates) {
			
			double myVote = getRating(rc.getName());
			if(SmartPartySimulation.USEARTISTINFO)
				if(myVote==0) myVote = getArtistRating(rc.getName());
			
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
		for(SimRatedContent rc : voteVector) 
			totalVote +=rc.getRating();
		
		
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
	
	public boolean hasVCS() {
		if(vcs!=null) return true;
		else return false;
	}

	public void setHasVCS(boolean hasVCS) {
		this.hasVCS = hasVCS;
	}
	
	public void clearVCS() {
		if(vcs!=null) {
			vcs.remove(this);
		}
		vcs = null;
	}
	
	public void setVCS(VoteCoordinator vc) {
		incrementMessageCount();
		vcs = vc;
	}
	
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
	
	public int getNumRoomChanges(){
		return numRoomChanges;
	}
	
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
	
	int nextRoomRandom(){
		// pick a room randomly...
		return rng.nextInt(SmartPartySimulation.NUMROOMS);
	}
	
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
	
	int roomPopMinusMe(int room){
		// returns population of a room minus the guest asking
		// useful to know how many people you're voting "against"
		// used for room populations in THRESHOLDRANDOMPOPWEIGHTED model
		
		if (room == currentRoom)
			return pool.roomPopulation[room] - 1;
		else
			return pool.roomPopulation[room];
	}
	
	int nextRoomRandomPopWeighted(){
		// decide movement based on if our average satisfaction with
		// this room has dropped below a certain threshold
		// threshold used is SmartPartySimulation.SATTHRESHOLD
		// number of songs to average is SmartPartySimulation.MEDIAHISTORYLENGTH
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