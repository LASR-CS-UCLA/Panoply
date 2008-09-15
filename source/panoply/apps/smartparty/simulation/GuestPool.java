package panoply.apps.smartparty.simulation;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.Random;
import java.util.Vector;

import panoply.apps.smartparty.MediaMetaData;
import panoply.apps.smartparty.RatedContent;
import panoply.utils.GiniCoefficient;
import panoply.utils.SortedVector;
import panoply.utils.Statistics;
import panoply.utils.StatisticsException;

public class GuestPool implements Runnable {
	/**
	 * Number of guests at this party.
	 */
	int numGuests;
	
	/**
	 * An array containing the guests at this party.
	 */
	Guest []guests;
	MediaPool pool;
	
	/**
	 * A vector of {@link SortedVector}s, one for each room.
	 * So, communalPrefs.elementAt(i) is the pref vector for room i.
	 * communalPrefs.elementAt(i).elementAt(0) is the top choice for room i.
	 */
	Vector<SortedVector<SimRatedContent>> communalPrefs;
	
	/**
	 * An array containing the population of each room.
	 */
	int[] roomPopulation = new int[SmartPartySimulation.NUMROOMS];
	
	/**
	 * The random number generator for this party.
	 */
	Random rng = null;
	int currRound = 0;
	int maxRounds = 0;
	//static String userDb = "users-top30p";
	//static String userDb = "allusers";
	/**
	 * The name of the file containing the list of Last.FM users to use.
	 */
	public static String userDb = "users-top100p";
	double songCount = 0;
	double availCount = 0;
	Statistics availStats;
	/**
	 * The {@link VoteCoordinator}s in the party. One vector for each room. 
	 */
	Vector<Vector<VoteCoordinator>> vcs = new Vector<Vector<VoteCoordinator>>();
	
	/**
	 * The list of all {@link GuestProfile}s created from Last.FM data. 
	 */
	ArrayList<GuestProfile> guestList = null;
	int entriesInDb = 0;
	int locMessageCount = 0;
	ArtificialGuestProfiles agp = null;
	Vector<Double> satisfaction = new Vector<Double>();
	int iter = 0;
	
	/**
	 * The index of the next guest to select a song in each room. Indexes point to {@link Guest}s in {@link #guests}.
	 */
	int[] rrNextGuest = new int[SmartPartySimulation.NUMROOMS];
	
	/**
	 * A history of the population of each room for this iteration of the party.
	 */
	Statistics roomPopStats[];
	
	/**
	 * The index of the current DJ in each room. Indexes point to {@link Guest}s in {@link #guests}.
	 * Used if {@link SmartPartySimulation#PARTYMODE} = {@link SmartPartySimulation#RANDOMDJ} or {@link SmartPartySimulation#VOTEDJ}.
	 */
	int[] roomDj = new int[SmartPartySimulation.NUMROOMS];
	
	/**
	 * The mean satisfaction for each room for the last round. Used to see if the DJ should continue selecting songs.
	 * Used if {@link SmartPartySimulation#PARTYMODE} = {@link SmartPartySimulation#RANDOMDJ} or {@link SmartPartySimulation#VOTEDJ}.
	 */
	double[] roomDjRating = new double[SmartPartySimulation.NUMROOMS];
	
	/**
	 * The number of rounds that the current DJ in each room has been selecting songs for.
	 * Used if {@link SmartPartySimulation#PARTYMODE} = {@link SmartPartySimulation#RANDOMDJ} or {@link SmartPartySimulation#VOTEDJ}.
	 */
	int[] roomDjNumRounds = new int[SmartPartySimulation.NUMROOMS];
	
	public GuestPool(int numGuests,MediaPool mpool, int iteration) throws GuestException {
		this.numGuests = numGuests;
		this.pool = mpool;
		this.iter = iteration;
		
		// initialize the VoteCoordinator vectors for each room.
		for (int i = 0; i < SmartPartySimulation.NUMROOMS; i++)
			this.vcs.add(new Vector<VoteCoordinator>());
		
		this.roomPopStats = new Statistics[SmartPartySimulation.NUMROOMS]; 
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++)
			this.roomPopStats[room] = new Statistics();
		
		songCount = 0;
		availCount = 0;
		availStats = new Statistics();
		
		
		rng = new Random();
		rng.setSeed(100+iter);
		
		// initialize array storing guest ids of each room's dj to -1, shows we have no DJ yet.
		for (int i = 0; i < roomDj.length; i++){
			roomDj[i] = -1;
		}

		maxRounds = (int) Math.ceil(1/SmartPartySimulation.DYNAMISM);
		
		// create Guest Profiles (from data, or artifical profiling)
		//loadGuests();
		
		guestList = new ArrayList<GuestProfile>();
		
		if (SmartPartySimulation.useNetflixProfiles){
			guestList = SmartPartySimulation.netflix.getRandomProfiles(numGuests);
		} else {
			
			for (int i = 0; i < SmartPartySimulation.guestList.size(); i++){
				guestList.add(new GuestProfile(SmartPartySimulation.guestList.get(i)));
			}
		}	
		
		/*
		guests = new Guest[numGuests];
		for (int i = 0; i < numGuests; i++)
			guests[i] = new Guest(i, SmartPartySimulation.NUMGUESTSONGS, this);
		*/
		
		guests = new Guest[numGuests];
		roomPopulation = new int[SmartPartySimulation.NUMROOMS];
		
		//we want to distribute guests among available rooms...
		int room = 0;
		for(int i = 0; i<numGuests;i++) {
			guests[i] = new Guest(i,SmartPartySimulation.NUMGUESTSONGS, this);
			roomPopulation[room]++;
			guests[i].currentRoom = room++;
			if (room >= SmartPartySimulation.NUMROOMS) room = 0;
		}
		
		if(SmartPartySimulation.STATICSLEEPRATE)
			createStaticProfile(guests,SmartPartySimulation.DYNAMISM);
		else
			createActiveProfile(guests,SmartPartySimulation.DYNAMISM);
		
		ArrayList<GuestProfile> profilesUsed = new ArrayList<GuestProfile>();
		
		for(int i = 0; i<numGuests;i++) {
			GuestProfile p = null;
			if (SmartPartySimulation.useNetflixProfiles){
				p = guestList.get(i);
			} else {
				int j = rng.nextInt(guestList.size());
				while(guestList.get(j).inuse) {
					j = rng.nextInt(guestList.size());
				}
				p = guestList.get(j);
			}
			p.inuse = true;
			guests[i].assignPrefs(p);
			guests[i].processMedia(pool);
			profilesUsed.add(p);
			
			// guests[i].cleanPrefs(pool);
			
			// guests[i].assignMedia(pool);
			// guests[i].generatePrefs(pool);
			
		}
		
		// int threshold = (int) Math.round(numGuests/4);
		// int threshold = SmartPartySimulation.NUMGUESTS < 4 ? 0 : 1;
		int threshold = 0;
		pool.cleanup(threshold);
		
		for(int i = 0; i<numGuests;i++) {
			guests[i].cleanPrefs(pool);
			/*
			 * if(guests[i].prefVector.size()<SmartPartySimulation.NUMGUESTSONGS) {
			 * System.err.println("Guest " + i +
			 * ","+guests[i].prefVector.size()); throw new GuestException(); }
			 */
			guests[i].assignMedia(pool);
			// System.out.println("done assigning media -- guest has pref vector
			// " + guests[i].prefVector.size());
		}
		// if(Guest.maxmin<1024) throw new GuestException();
		
		// Throw out parties without sufficient unique media to last
		Hashtable<MediaMetaData,Integer> uniqueMedia = new Hashtable<MediaMetaData,Integer>();
		for(int i = 0; i<numGuests;i++) {
			for(MediaMetaData mmd: guests[i].songs) {
				if(uniqueMedia.get(mmd)==null) uniqueMedia.put(mmd,0);
			}
		}
		// System.err.println(uniqueMedia.keySet().size()+","+SmartPartySimulation.PARTYLENGTH);
		if(uniqueMedia.keySet().size()<SmartPartySimulation.PARTYLENGTH) {
			System.err.println("Bad party, not enough media");
			throw new GuestException();
		}
		
		if (SmartPartySimulation.usePartyPredictionsForVoting){
			UserBasedCollaborativeFilter cf = new UserBasedCollaborativeFilter(profilesUsed);
			Hashtable<String, Hashtable<String,Double>> partyCFRatings = cf.getPartyCFRatings();
		
			for (int i = 0; i < profilesUsed.size(); i++){
				GuestProfile gp = profilesUsed.get(i);
				guests[i].usePartyCFRatings(partyCFRatings.get(gp.name));
			}
		}
		
	/*
	 * for(int k = 0;k<guests.length;k++)
	 * if(guests[k].prefArtistVector.contains(new RatedContent("Ambulance
	 * LTD",1))) { RatedContent rc2 =
	 * guests[k].prefArtistVector.get(guests[k].prefArtistVector.indexOf(new
	 * RatedContent("Ambulance LTD",1))); System.out.println(rc2); }
	 */
					
		updateCommunalPrefs();
		
	}
	
	public void regenerate() {
		if(!SmartPartySimulation.USEGUESTDB) {
			agp.regenerate();
		}
	}
	
	void loadGuests() {
		
		if(SmartPartySimulation.USEGUESTDB) {
			if(guestList!=null) {
				for(GuestProfile gp : guestList) {
					gp.inuse = false;
				}
				return;
			}
			FileInputStream fis = null;
		try {
			fis = new FileInputStream(userDb);
		} catch (FileNotFoundException fnfe) { 
			fnfe.printStackTrace();
			System.out.println("Error: could not find the necessary file " + userDb + " in working directory.");
			System.exit(1);
		}
		BufferedReader br = new BufferedReader(new InputStreamReader(fis));
		guestList = new ArrayList<GuestProfile>();
		
		try {
			while(br.ready()) {
				String user = br.readLine().trim();
				// System.out.print("\nProcessing " + user);
				GuestProfile gn = new GuestProfile(user, true);
				if(gn.sortedContentVec.size()>0) {
					guestList.add(gn);
					entriesInDb++;
				}
			}
		} catch (IOException ie) { ie.printStackTrace(); }
		} else {
			agp = new ArtificialGuestProfiles();
			guestList = agp.getGuests();
			entriesInDb=guestList.size();
			agp.printOverlap();
			
		}
		
	}
	double calculateSongOverlap() {
		double songOverlap = 0;
		
		double soverlap = 0;
		
		for(MediaMetaData mmd : pool.mediaCount.keySet()) {
			songOverlap += (double) pool.mediaCount.get(mmd);
		}
		soverlap = songOverlap / pool.mediaCount.keySet().size();
		return soverlap;
	}
	
	double calculateArtistOverlap() {
		double songOverlap = 0;
		
		double soverlap = 0;
		Hashtable<MediaMetaData,Integer> hash = new Hashtable<MediaMetaData,Integer>();
		
		for(MediaMetaData mmd : pool.mediaCount.keySet()) {
			if(hash.containsKey(mmd)) continue;
			for(int i = 0; i<guests.length;i++) {
				if(guests[i].getArtistRating(mmd)!=null) songOverlap++;
			}
			hash.put(mmd,1);
		}
		soverlap = songOverlap / hash.keySet().size();
		return soverlap;
	}
	
	void createStaticProfile(Guest []garray, double dynrate) {
		for(int i = 0;i<garray.length;i++)
			garray[i].sleepRate = dynrate;
	}
	
	void createActiveProfile(Guest []garray, double dynrate) {
		double gc = -1.0;
		// Vector<Double> rates =
		// SmartPartySimulation.gActiveRates.get(dynrate);
		Vector<Double> rates = null;
		if(rates==null) {
			while(Math.round(gc*100) != Math.round(dynrate*100)) {
				SortedVector<Double> vals = new SortedVector<Double>();
				// System.out.println("GC is " + gc + ", looking for " +
				// dynrate);
				GiniCoefficient gcoef = new GiniCoefficient();
				for(int i = 0;i<garray.length;i++) {
					double num = rng.nextDouble();
					gcoef.add(1.0-num);
					garray[i].sleepRate = num;
					// vals.add(num);
					// System.out.println("Value " + num);
				}

				/*
				 * garray[0].sleepRate = (1.0-vals.elementAt(0));
				 * //System.out.println(garray[0].sleepRate);
				 * gcoef.add(garray[0].sleepRate); for(int i = 1;i<garray.length-1;i++) {
				 * garray[i].sleepRate =
				 * (vals.elementAt(i)-vals.elementAt(i+1));
				 * //System.out.println("Sleeprate: " + garray[i].sleepRate);
				 * gcoef.add(garray[i].sleepRate); }
				 * garray[garray.length-1].sleepRate =
				 * (vals.elementAt(garray.length-1));
				 * gcoef.add(garray[garray.length-1].sleepRate);
				 */
				try {
				gc = gcoef.getCoef();
				} catch (StatisticsException se) {se.printStackTrace();}
			}
			
			rates = new Vector<Double>();
			for(int i = 0;i<garray.length;i++) {
				rates.add(garray[i].sleepRate);
			}
			SmartPartySimulation.gActiveRates.put(dynrate,rates);
		} else {
			for(int i = 0;i<garray.length;i++) {
				garray[i].sleepRate = rates.elementAt(i);
			}
			
		}
	}
	/* initializeCommunalPrefs()
	 * 		clears out communalPrefs.
	 * 		called at the beginning of the updateCommunalPrefs* functions 
	 */
	void initializeCommunalPrefs() {
		communalPrefs = new Vector<SortedVector<SimRatedContent>>(SmartPartySimulation.NUMROOMS);
		for(int i=0; i<SmartPartySimulation.NUMROOMS; i++)
			communalPrefs.add(new SortedVector<SimRatedContent>());
	}
	
	void updateCommunalPrefsMaxHybrid() {
		initializeCommunalPrefs();
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			if (roomPopulation[room] == 0) continue; //skip rooms that are empty
		
			boolean guestRated = false;
			SortedVector<SimRatedContent> roomPrefs = new SortedVector<SimRatedContent>();
			
			MediaMetaData winner = null;
			double bestScore = -1;
			for(MediaMetaData mmd : pool.mediaMetaData) {
				guestRated = false;
				double rating = 0;
				double ratingSum = 0;
				boolean skip = true;
				for(Guest g: guests) {
					SimRatedContent test = g.getRatedContent(mmd);
					if(test!=null && test.getRating()>=2) {
						if(winner==null) winner=mmd;
						skip = false;
						break;
					}
				}
				if(skip) continue;
				GiniCoefficient gc = new GiniCoefficient();
				for( Guest g : guests) {
					
					if(g.isActive()) {
						SimRatedContent rc = g.getRatedContent(mmd);
						if(rc!=null){ // if guest has rated this content
							rating = rc.getRating();
							ratingSum+=rating;
							
							gc.add(g.getTotalRating()+rating);
							// rating += rc.getRating() > 0 ? 1 : (rc.getRating() ==
							// 0 ? 0 : -1);
							// rating += rc.getRating() > 4 ? 2 : rc.getRating() > 3
							// ? 1 : 0;
							// rating += rc.getRating() <3 ? -1 : 0;
						} else {
							RatedContent rca = null;
							rca = g.getArtistRating(mmd);
							if(rca!=null) {
								rating = rca.getRating();
								ratingSum += rating;
								gc.add(g.getTotalRating()+rating);
							}
							else
								gc.add(g.getTotalRating());
						}
							
					} else {
						System.out.println("Discounting inactive guest");
					}
				}
					try {
					double tempScore = (1+SmartPartySimulation.HYBRIDWEIGHT*ratingSum)*(1.0-gc.getCoef());
					
					if(tempScore>bestScore) {
						// System.out.println(tempScore + "," + gc.average() + "," +
						// gc.sum() + "," + gc.samples() + "," + gc.getCoef());
						winner = mmd;
						bestScore = tempScore;
					}
					} catch (StatisticsException se) {se.printStackTrace(); }
				
			}
			// System.out.println("Best GC: " + bestScore);
				if(winner!=null)
					roomPrefs.add(new SimRatedContent(winner.getFilename(),bestScore));
				
				communalPrefs.set(room, roomPrefs);
		}
	}

	
	void updateCommunalPrefsMaxFair() {
		initializeCommunalPrefs();
		
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			if (roomPopulation[room] == 0) continue; //skip rooms that are empty
			
			boolean guestRated = false;
			SortedVector<SimRatedContent> roomPrefs = new SortedVector<SimRatedContent>();
			
			MediaMetaData winner = null;
			double bestScore = 1000;
			for(MediaMetaData mmd : pool.mediaMetaData) {
				guestRated = false;
				double rating = 0;
				boolean skip = true;
				for(Guest g: guests) {
					SimRatedContent test = g.getRatedContent(mmd);
					// if(test!=null &&
					// test.getRating()>=g.prefVector.elementAt(0).getRating()) {
					if(test!=null && test.getRating()>=2) {
						if(winner==null) winner=mmd;
						skip = false;
						break;
					}
				}
				if(skip) continue;
				GiniCoefficient gc = new GiniCoefficient();
				for( Guest g : guests) {
					if (g.currentRoom != room) continue; //only guests in this room contribute
					
					if(g.isActive()) {
						SimRatedContent rc = g.getRatedContent(mmd);
						if(rc!=null){ // if guest has rated this content
							rating = rc.getRating();
							
							
							gc.add(g.getTotalRating()+rating);
							// rating += rc.getRating() > 0 ? 1 : (rc.getRating() ==
							// 0 ? 0 : -1);
							// rating += rc.getRating() > 4 ? 2 : rc.getRating() > 3
							// ? 1 : 0;
							// rating += rc.getRating() <3 ? -1 : 0;
						} else {
							RatedContent rca = null;
							rca = g.getArtistRating(mmd);
							if(rca!=null) {
								rating = rca.getRating();
								gc.add(g.getTotalRating()+rating);
							}
							else
								gc.add(g.getTotalRating());
						}
							
					} else {
						System.out.println("Discounting inactive guest");
					}
				}
					try {
					double tempScore = gc.getCoef();
			// System.out.println(tempScore + "," + gc.average() + "," + gc.sum() +
			// "," + gc.samples());
					if(tempScore<bestScore) {
						winner = mmd;
						bestScore = tempScore;
					}
					} catch (StatisticsException se) {se.printStackTrace(); }
				
			}
			// System.out.println("Best GC: " + bestScore);
				if(winner!=null)
					roomPrefs.add(new SimRatedContent(winner.getFilename(),bestScore));
			
			communalPrefs.set(room, roomPrefs);
		}
	}
	
	void updateCommunalPrefs() {
		initializeCommunalPrefs();
		
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			if (roomPopulation[room] == 0) continue; //skip room if room is empty.
			
			boolean guestRated = false;
			SortedVector<SimRatedContent> roomPrefs = new SortedVector<SimRatedContent>();
			for(MediaMetaData mmd : pool.mediaMetaData) {
				guestRated = false;
				double rating = 0;
				for( Guest g : guests) {
					if (g.currentRoom != room) continue; //skip guest if not in current room
					if(g.isActive()) {
						SimRatedContent rc = g.getRatedContent(mmd);
						if(rc!=null){ // if guest has rated this content
							rating += rc.getRating();
							guestRated = true;
							// rating += rc.getRating() > 0 ? 1 : (rc.getRating() ==
							// 0 ? 0 : -1);
							// rating += rc.getRating() > 4 ? 2 : rc.getRating() > 3
							// ? 1 : 0;
							// rating += rc.getRating() <3 ? -1 : 0;
						} else {
							RatedContent rca = null;
							rca = g.getArtistRating(mmd);
							if(rca!=null) {
								rating += rca.getRating();
								guestRated = true;
							}
						}
							
					} else {
						// System.out.println("Discounting inactive guest");
					}
				}
				if(guestRated)
					roomPrefs.add(new SimRatedContent(mmd.getFilename(),rating));
			}
			communalPrefs.set(room, roomPrefs);
		}
	}

	void updateCommunalPrefsRoundRobin() {
		initializeCommunalPrefs();
		
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			if (roomPopulation[room] == 0) continue;	//no one in this room.
			
			// find the next guest to select a song for this room.
			do {
				rrNextGuest[room]++;
				if (rrNextGuest[room] == guests.length) rrNextGuest[room] = 0;
			} while (guests[rrNextGuest[room]].currentRoom != room);
			
			// add the next guest's favorite song to the rooms pref vector.
			communalPrefs.elementAt(room).add(guests[rrNextGuest[room]].prefVector.elementAt(0));
			
			for (Guest g : guests){
				double rating = g.getRating(communalPrefs.elementAt(room).elementAt(0).getName());
				if (rating> 2)
					System.out.println("MAXRATINGONBALLOT: " + "true" + " " + rating);
				else
					System.out.println("MAXRATINGONBALLOT: " + "false" + " " + rating);
			}
		}
	}
	
	void updateCommunalPrefsRandomDJ() {
		
		initializeCommunalPrefs();
		
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			if (roomPopulation[room] == 0) continue; // skip empty rooms.
			
			// if dj isnt doing well, fire him and choose a new one.
			if (roomDjRating[room] < SmartPartySimulation.RDJTHRESHOLD && roomDjNumRounds[room] >= SmartPartySimulation.RDJNUMROUNDS)
				roomDj[room] = -1;
			
			// if we have no DJ or Dj left room, choose a DJ for this room.
			if (roomDj[room] == -1 || guests[roomDj[room]].currentRoom != room){
				
				if (SmartPartySimulation.PARTYMODE == SmartPartySimulation.VOTEDJ){
					// take a vote for dj
					roomDj[room] = voteForBestDJ(room, SmartPartySimulation.VDJPLAYLISTLENGTH);
				} else{
					// pick a dj at random, but dont pick the last dj.
					int oldDj = roomDj[room];
				
					do{
						roomDj[room] = rng.nextInt(SmartPartySimulation.NUMGUESTS);				
					} while (roomDj[room] == oldDj || guests[roomDj[room]].currentRoom != room);
				}
				// reset number of rounds since we have a new dj
				roomDjNumRounds[room] = 0;
			}
			
			communalPrefs.elementAt(room).add(guests[roomDj[room]].prefVector.elementAt(0));
			roomDjNumRounds[room]++;

		}
	}	
	
	void computeDJRatingMean() {
		roomDjRating = new double[SmartPartySimulation.NUMROOMS];
		for (Guest g : guests){
			roomDjRating[g.currentRoom] += g.lastRating;
		}
		
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			if (roomPopulation[room] == 0)
				roomDjRating[room] = 0;
			else
				roomDjRating[room] /= roomPopulation[room];
		}
	}
	
	class Vote implements Comparable<Vote> {
		public Integer gid;
		public Double vote;
		public Vote(Integer g, Double v) {gid = g; vote = v;}
		public int compareTo(Vote o){
			if (o.vote == vote) return 0;
			else if (vote > o.vote ) return 1;
			else return -1; //(vote < o.vote)
		}
	}
	
	/**
	 * chooses the best dj by sending out a ballot of potential playlists.
	 * 
	 * @param room Room to pick a DJ for.
	 * @param playlistLength number of songs each potential dj will propose
	 * @return the id of the dj that won the vote, -1 if room empty.
	 */
	int voteForBestDJ(int room, int playlistLength){

		if (roomPopulation[room] == 0) return -1;
		
		Hashtable<Integer, Vector<SimRatedContent>> playlistBallot = new Hashtable<Integer, Vector<SimRatedContent>>();
	
		// each guest nominates a short playlist.
		for (int id = 0; id < guests.length; id++){
			if(guests[id].currentRoom != room) continue;
			
			Vector<SimRatedContent> guestPlaylist = new Vector<SimRatedContent>();
			
			for (int i = 0; i < playlistLength; i++){
				guestPlaylist.add(guests[id].prefVector.elementAt(i));
			}
			playlistBallot.put(id, guestPlaylist);
		}
		
		while(playlistBallot.size() > 1){
			Hashtable<Integer, Double> voteResults = new Hashtable<Integer, Double>();
			
			for (Guest g : guests){
				Hashtable<Integer, Double> guestResults = g.getPlaylistVotes(playlistBallot);
				
				// add this guests votes to the total vote
				for (Integer gid : guestResults.keySet()){
					Double guestvote = guestResults.get(gid);
					if (guestvote == null)
						continue;
					Double totalvote = voteResults.get(gid);
					if (totalvote == null)
						totalvote = 0.0;
					
					totalvote += guestvote;
					voteResults.put(gid, totalvote);
				}
			}
			
			// we have results of the vote.
			
			// now prune ballot.
			
			// new size is half, rounded up.
			int newBallotSize = (voteResults.size() / 2) + (voteResults.size() % 2);
			
			// add votes to sorted vector to prune fairly.
			SortedVector<Vote> ballot = new SortedVector<Vote>();
			for (Integer gid : voteResults.keySet()){
				Double vote = voteResults.get(gid);
				Vote v = new Vote(gid, vote);
				ballot.add(v);
			}
			
			// "shuffle" ballot
			ballot = refreshSortedVector(ballot);
			
			Hashtable<Integer, Vector<SimRatedContent>> newPlaylistBallot = new Hashtable<Integer, Vector<SimRatedContent>>();
			for (int i = 0; i < newBallotSize; i++){
				Integer gidToKeep = ballot.elementAt(i).gid;
				newPlaylistBallot.put(gidToKeep, playlistBallot.get(gidToKeep));
			}
			playlistBallot = newPlaylistBallot;
		}
		
		int bestDj = -1;
		// this is the only entry in the keyset since we pruned the ballot above until one entry remained.
		for (Integer gid : playlistBallot.keySet())
			// winning dj!
			bestDj = gid;
		
		return bestDj;
	}
	
	void updateCommunalPrefsVote(int numVotes) {
		initializeCommunalPrefs();
		
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			
			if (roomPopulation[room] == 0) continue; // don't take a vote if no one is in the room.
			
			Hashtable<SimRatedContent,Integer> ratings = new Hashtable<SimRatedContent,Integer>(); 	
			for( Guest g : guests) {
				if (g.currentRoom != room) continue; //guests only vote in room they're in.
				
				boolean voted = false;
				if(g.isActive()) {
					// System.out.println("Guest " + g.id + " is active.");
					if(g.hasVCS()) {
						System.out.println("Valid bands for guest " + g.id + " in room " + g.currentRoom);
						for(int l=0;l<g.vcs.goals.size();l++)
							System.out.println("	"+g.vcs.goals.elementAt(l));	
					}
					locMessageCount++;
					for(int i = 0; i<numVotes; i++) {
						SimRatedContent r = null;
						g.prefVector = refreshSortedVector(g.prefVector);
						for(int j = 0; j<g.prefVector.size();j++) {
								r = g.prefVector.elementAt(j);
								System.out.println("Guest " + g.id + " in room " + g.currentRoom + " considering " + r);
								if(!g.hasVCS()) break;
							if(g.hasVCS() && g.vcs.contains(r.getName())) break;
						}
						if(g.hasVCS()) {
							if(!g.vcs.contains(r.getName()) || r.getRating()<=0) {
								// System.err.println("Guest " + g.id + " can't
								// find compatible song to suggest");
								r = null;
							}
						}
						System.out.println("Guest " + g.id + " suggests " + r);
						if(r!=null) {
							g.incrementMessageCount();
							voted = true;
							Integer rating = ratings.get(r);
							
							if(rating!=null) {
								// System.out.println("Entry in common");
								rating+=(int) r.getRating();
							}
							else rating = new Integer((int) r.getRating());
							ratings.put(r,rating);
						}
					}
					if(voted) locMessageCount++;
					voted = false;
					if(SmartPartySimulation.PROXYINGON==1) {
						Vector<Guest> proxied = g.getProxied();
						for(Guest p : proxied) {
							for(int i = 0; i < (SmartPartySimulation.PROXYCAP < numVotes ? SmartPartySimulation.PROXYCAP : numVotes); i++) {
								SimRatedContent r = p.prefVector.elementAt(i);
								Integer rating = ratings.get(r);
								System.out.println("Proxy  suggests " + r);
								if(rating!=null) {
									voted = true;
									g.incrementMessageCount();
									
									// System.out.println("Entry in common");
									rating+=(int) r.getRating();
								}
								else rating = new Integer((int) r.getRating());
								ratings.put(r,rating);
							}
						}
						
					}
				} else {
						// System.out.println("Discounting inactive guest");
				}
			}
			SortedVector<SimRatedContent> roomPrefs = communalPrefs.elementAt(room);	
			for(SimRatedContent rc : ratings.keySet()) {
				MediaMetaData mmd = pool.getContentDescriptor(rc.getName());
				roomPrefs.add(new SimRatedContent(mmd.getFilename(),ratings.get(rc)));
			}
			communalPrefs.set(room, roomPrefs);
		
		// while(communalPrefs.size()>1)
			int lastsize = 0;
			boolean prune = false;
			while(communalPrefs.elementAt(room).size()>1) {
				if(communalPrefs.elementAt(room).size() == lastsize) {
					prune = true;  
				} else {
					lastsize = communalPrefs.elementAt(room).size();
					prune = false;
				}
				// System.out.println(communalPrefs.size() + " ");
				communalPrefs.set(room, refreshSortedVector(communalPrefs.elementAt(room)));
				communalPrefs.set(room, iterateVotes(prune, room));
			}
		}
	}
	
	void updateCommunalPrefsVoteTiered(int numVotes) {
		initializeCommunalPrefs();
		
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			
			if (roomPopulation[room] == 0) continue; // don't take a vote if no one is in the room.
			
			SortedVector<SimRatedContent> roomPrefs = new SortedVector<SimRatedContent>();
			
			SortedVector<SimRatedContent> candidates = new SortedVector<SimRatedContent>();
			Hashtable<SimRatedContent,Integer> ratings = new Hashtable<SimRatedContent,Integer>(); 	
			if(SmartPartySimulation.COORDINATEVOTE!=true) {
				System.err.println("COORDINATEVOTE is not set!");
				System.exit(1);
			}
			//iterate through VCSs
			//get candidates
			System.out.println("lmsgs--" + getLocMessageCount());
			for(VoteCoordinator vc : vcs.elementAt(room)) {
				locMessageCount++;
				SortedVector<SimRatedContent> c = vc.getTierCandidates(numVotes);
				locMessageCount++;
				for(SimRatedContent rc : c)
					candidates.add(rc);
			}
			
			//local elections 
			for(VoteCoordinator vc : vcs.elementAt(room)) {
				locMessageCount++;
				SortedVector<SimRatedContent> r = vc.getTierVotes(candidates,numVotes);
				locMessageCount++;
				for(SimRatedContent rc : r)
					ratings.put(rc,1);
			}
			
			roomPrefs = new SortedVector<SimRatedContent>();
			
			for(SimRatedContent rc : ratings.keySet()) {
				MediaMetaData mmd = pool.getContentDescriptor(rc.getName());
				roomPrefs.add(new SimRatedContent(mmd.getFilename(),ratings.get(rc)));
			}
				
			//Randomly pick a winner
			roomPrefs.elementAt(Math.abs(rng.nextInt() % roomPrefs.size())).setRating(2);
			
			communalPrefs.set(room, roomPrefs);
		}
	}
	
	/**
	 * The algorithm localizes the voting to each group and then picks the song that has
	 * the highest total rating.
	 * Used when {@link SmartPartySimulation#PARTYMODE} = {@link SmartPartySimulation#LOCALVOTE}.
	 * @param numVotes Number of songs each guest suggests and can vote for.
	 */
	public void updateCommunalPrefsVoteLocal(int numVotes) {
		initializeCommunalPrefs();
		
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			
			if (roomPopulation[room] == 0) continue; // don't take a vote if no one is in the room.
			SortedVector<SimRatedContent> candidates = new SortedVector<SimRatedContent>();
			Hashtable<SimRatedContent,Integer> ratings = new Hashtable<SimRatedContent,Integer>(); 	
			if(SmartPartySimulation.COORDINATEVOTE!=true) {
				System.err.println("COORDINATEVOTE is not set!");
				System.exit(1);
			}
			
			for(VoteCoordinator vc : vcs.elementAt(room)) {
				candidates = new SortedVector<SimRatedContent>();
				locMessageCount++;
				SortedVector<SimRatedContent> c = vc.getTierCandidates(numVotes);
				locMessageCount++;
				for(SimRatedContent rc : c)
					candidates.add(rc);
				SortedVector<SimRatedContent> r = vc.getTierVotes(candidates,numVotes);
				for(SimRatedContent rc : r){
					ratings.put(rc,(int)rc.getRating());
				}
			}
			
			for(SimRatedContent rc : ratings.keySet()) {
				MediaMetaData mmd = pool.getContentDescriptor(rc.getName());
				SortedVector<SimRatedContent> roomPrefs = communalPrefs.elementAt(room);
				roomPrefs.add(new SimRatedContent(mmd.getFilename(),ratings.get(rc)));
				communalPrefs.setElementAt(roomPrefs, room);
			}
		}
	}

	/**
	 * Song selection algorithm that lets each group choose a favorite artist. Then it goes through the
	 * preference lists of the guests in each group finding the first song from the group's
	 * favorite artist. The song that gets the most hits is chosen for that group. Ties are
	 * broken by choosing the song that has the highest total rating.
	 * Used when {@link SmartPartySimulation#PARTYMODE} = {@link SmartPartySimulation#GOALBASED}.
	 * 
	 */
	public void updateCommunalPrefsGoalBased() {
		
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			SortedVector<SimRatedContent> roomPrefs = communalPrefs.elementAt(room);
			
			if (roomPopulation[room] == 0) continue; // don't take a vote if no one is in the room.
			
			if (roomPrefs != null && roomPrefs.size() >= 1) {
				roomPrefs.remove(0);
				if (roomPrefs.size() >= 1) {
					continue;
				}
			}
			
			roomPrefs = new SortedVector<SimRatedContent>();
			if(SmartPartySimulation.COORDINATEVOTE!=true) {
				System.err.println("COORDINATEVOTE is not set!");
				System.exit(1);
			}
			boolean[] negativeRatingExists = new boolean[vcs.elementAt(room).size()];
			for (int j = 0; j < negativeRatingExists.length; j++) 
				negativeRatingExists[j] = true;
			int i = 0;
			Hashtable<SimRatedContent,Integer> numOfFavoriteArtistSongRatings = null;
			Hashtable<SimRatedContent,Double> favoriteSongsTotalRatings = null;
			Vector<Double> giniCoefficients = new Vector<Double>();
			GiniCoefficient gc = null;
			for(VoteCoordinator vc : vcs.elementAt(room)) {
				locMessageCount++;
				while (negativeRatingExists[i]) {
					negativeRatingExists[i] = false;
					gc = new GiniCoefficient();
					numOfFavoriteArtistSongRatings = new Hashtable<SimRatedContent,Integer>();
					favoriteSongsTotalRatings = new Hashtable<SimRatedContent,Double>();
					RatedContent favoriteArtist = getFavoriteArtist(vc);
					for (Guest g : vc.guests) {
						if (!negativeRatingExists[i] && g.isActive()) {
							if(g != vc) {
								vc.incrementMessageCount();
								g.incrementMessageCount();
							}
							for (SimRatedContent rc : g.prefVector) {
								if (rc.getName().contains(favoriteArtist.getName())) {
									Integer numOfRating = numOfFavoriteArtistSongRatings.get(rc);
									Double totalRating = favoriteSongsTotalRatings.get(rc);
									double instantRating = rc.getRating();
									if (instantRating < 0.0 && g.getArtistRating(rc.getName()) >= 0.0) {
										negativeRatingExists[i] = true;
										for (Guest guest : guests) {
											if (guest.isActive()) {
												guest.incrementMessageCount();
												String name = rc.getName();
												for (RatedContent artist : guest.prefArtistVector) {
													if (!SmartPartySimulation.USETRACKGOALS && !SmartPartySimulation.useNetflixProfiles){
														if (artist.getName().equalsIgnoreCase(name.substring(0,name.indexOf("^")))) {
															int index = guest.prefArtistVector.indexOf(artist);
															artist.setDecay(Math.pow(GuestProfile.RATINGBASE,4)+1.0);
															break;
														}
													} else {
														if (artist.getName().equalsIgnoreCase(name)) {
															int index = guest.prefArtistVector.indexOf(artist);
															artist.setDecay(Math.pow(GuestProfile.RATINGBASE,4)+1.0);
															break;
														}
													}
												}
											}
										}
										break;
									}
									if (numOfRating == null) {
										numOfFavoriteArtistSongRatings.put(rc,1);
										favoriteSongsTotalRatings.put(rc,instantRating);
									} else {
										numOfFavoriteArtistSongRatings.put(rc,++numOfRating);
										favoriteSongsTotalRatings.put(rc, totalRating + instantRating);
									}
									break;
								}
							}
						}
					}
				}
				i++;
				Vector<SimRatedContent> winnerSongs = new Vector<SimRatedContent>();
				int maxTimesSongRated = 0;
				int numOfTimesSongRated = 0;
				for (SimRatedContent song : numOfFavoriteArtistSongRatings.keySet()) {
					numOfTimesSongRated = numOfFavoriteArtistSongRatings.get(song);
					if (numOfTimesSongRated > maxTimesSongRated) {
						maxTimesSongRated = numOfTimesSongRated;
					}
				}
				for (SimRatedContent rc: numOfFavoriteArtistSongRatings.keySet()) {
					if (numOfFavoriteArtistSongRatings.get(rc) == maxTimesSongRated)
						winnerSongs.add(rc);
				}
				
				if (winnerSongs.size() == 1) {
					roomPrefs.add(winnerSongs.elementAt(0));
				} else {
					SimRatedContent winner = null;
					double maxTotalRating = 0.0;
					double totalRating =  0.0;
					for (SimRatedContent winnerCandidate : winnerSongs) {
						totalRating = favoriteSongsTotalRatings.get(winnerCandidate);
						if (totalRating > maxTotalRating) {
							maxTotalRating = totalRating;
							winner = winnerCandidate;
						}
					}
					roomPrefs.add(winner);
				}
				communalPrefs.setElementAt(roomPrefs, room);
			}
		}
	}
	/**
	 * Helper method to get the favorite artist for each group
	 * @param vc Group to get favorite artist for.
	 * @return {@link RatedContent} object representing the artist.
	 */
	private RatedContent getFavoriteArtist(VoteCoordinator vc) {
		Double maxRating = 0.0;
		Double rating = 0.0;
		String favoriteArtist = "";
		for (String artist : vc.goals) {
			for (Guest g : vc.guests) {
				if (g.isActive()) {
					if(g != vc) {
						vc.incrementMessageCount();
						g.incrementMessageCount();
					}
					rating += g.getArtistRating(artist);
				}
			}
			if (rating > maxRating) {
				maxRating = rating;
				favoriteArtist = artist;
			}
			rating = 0.0;
		}
		return new RatedContent(favoriteArtist, maxRating);
		
	}
	
	/**
	 * Checks for groups in each room that need to be coalesced, and coalesces them.
	 * Helper method for {@link #updateCommunalPrefsCoalesceGroups()}.
	 */
	public void runCoalesce(){
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			
			if (roomPopulation[room] == 0) continue; // don't take a vote if no one is in the room.
		
			Vector<VoteCoordinator> vcToBeCoalesced = new Vector<VoteCoordinator>();
			Vector<SimRatedContent> roomPrefs = communalPrefs.elementAt(room);
			Vector<Statistics> groupSatisfactions =  
				calculateGroupSatisfaction(roomPrefs.elementAt(0), room);
			for (int z = 0; z < groupSatisfactions.size(); z++) {
				try {
					if (groupSatisfactions.elementAt(z).average() <= 2.0) {
						vcToBeCoalesced.add(vcs.elementAt(room).elementAt(z));
						vcs.elementAt(room).elementAt(z).setID(-2); // means this vc should be removed
					}
					
				} catch (StatisticsException se) {
					
				}
			}

			if (vcToBeCoalesced.size() > 1) {
				int k = 0;
				while(k < vcs.elementAt(room).size() ) {
					if (vcs.elementAt(room).elementAt(k).getID() == -2) {
						vcs.elementAt(room).remove(k);			
					} else {
						k++;			
					}
				}
				vcs.elementAt(room).add(this.coalesceGroups(vcToBeCoalesced));
			// the else part indicates that there are not enough groups to be coalesced
			// so we need to revert the mark that we put on the groups that we had
			// considered for coalscing (i.e. change the ID back to -1)
			} else { 
				for (VoteCoordinator vc : vcs.elementAt(room)) {
					if (vc.getID() == -2) {
						vc.setID(-1);
					}
				}
			}
		}
	}
	
	/**
	 * Song selection algortihm that coalesces those groups whose satisfaction is less than a particular threshold. 
	 * Used when {@link SmartPartySimulation#PARTYMODE} = {@link SmartPartySimulation#GROUPCOALESCE}.
	 * 
	 */
	public void updateCommunalPrefsCoalesceGroups() {
		
		this.updateCommunalPrefsVoteLocal(SmartPartySimulation.NUMVOTES);
		
		this.runCoalesce();
	}

	/**
	 * Takes several {@link VoteCoordinator}s and coalesces them into one group, with one coordinator chosen as the new leader.
	 * @param voteCoordinators Vector of {@link VoteCoordinator}s to coalesce.
	 * @return The {@link VoteCoordinator} that is the new leader of the coalesced group.
	 */
	private VoteCoordinator coalesceGroups(Vector<VoteCoordinator> voteCoordinators) {
		// coalesce goals & guests
		VoteCoordinator vc = voteCoordinators.elementAt(0);
		Vector<String> oldGoals = new Vector<String>();
		// temporarily save the goals for the first vote coordinator as we will clear
		// his/her goal set shortly
		for (String goal : vc.goals) {
			oldGoals.add(goal);
		}
		vc.goals.clear();
		HashSet<String> goalHash = new HashSet<String>(oldGoals);
		// add guests from other groups (that are to be coalsced) to the first vote
		// coordinator's guest list
		for (int i = 1; i < voteCoordinators.size(); i++) {
			for (String goal : voteCoordinators.elementAt(i).goals){
				if (!goalHash.contains(goal)){
					goalHash.add(goal);
				}
			}
			for (Guest g : voteCoordinators.elementAt(i).guests) {
					vc.guests.add(g);
					g.setVCS(vc);
			}
		}
		int totalGoalSize = goalHash.size();
		goalHash = null;
		// add goals by choosing one from each vote coordinator's goal list until
		// max goal size is reached or until the goal sets of the groups are exhausted 
		int goalIndex = 0;
		while(vc.goals.size() < 20 && vc.goals.size() < totalGoalSize) { 
			for (int i = 0; i < voteCoordinators.size(); i++) {
				String goal = "";
				if (i == 0 && goalIndex < oldGoals.size()) {
					goal = oldGoals.elementAt(goalIndex);
				} else {
					VoteCoordinator currentVc = voteCoordinators.elementAt(i);
					if (goalIndex < currentVc.goals.size())
						goal= currentVc.goals.elementAt(goalIndex);
				}
				if (!goal.equals("") && !vc.goals.contains(goal)) {
					vc.goals.add(goal);
				}
			}
			goalIndex++;
		}
		// remove all the vote coordinators except the first one
		for (int j = 1; j < voteCoordinators.size(); j++) {
			voteCoordinators.remove(j);
			j--;
		}
		voteCoordinators.elementAt(0).setID(-1);
		return voteCoordinators.elementAt(0);
	}

	/**
	 * Helper method that calculates guest satisfactions for all the groups
	 * if the song specified by the parameter "rc" was to be played in room room.
	 * @param rc Song to potentially hear
	 * @param room Room song would be played in.
	 * @return A vector of {@link Statistics} objects; one for each {@link VoteCoordinator} in the room. 
	 * 		   The statistics store the ratings guests have in their {@link Guest#prefVector}.
	 */
	private Vector<Statistics> calculateGroupSatisfaction(SimRatedContent rc, int room) {
		Vector<Statistics> groupSatisfactions = new Vector<Statistics>();
		for (VoteCoordinator vc : vcs.elementAt(room)) {
			locMessageCount++;
			Statistics guestSatisfactions = new Statistics();
			for (Guest g : vc.guests) {
				if (g.isActive()) {
					if(g != vc) {
						vc.incrementMessageCount();
						g.incrementMessageCount();
					}
					double rating = 0.0;
					for (SimRatedContent song : g.prefVector) {
						if (song.getName().equals(rc.getName())) {
							rating = song.getRating();
						}
					}
					guestSatisfactions.add(rating);
				}
			}
			groupSatisfactions.add(guestSatisfactions);
		}
		return groupSatisfactions;
	}
		
	/**
	 * Take a vote in a room and return the sorted results of the vote.
	 * @param prune Whether or not to prune the vote list after each iteration of voting.
	 * @param room Room to take a vote in.
	 * @return A list of songs with total votes accessible by {@link SimRatedContent#getRating()}.
	 */
	public SortedVector<SimRatedContent> iterateVotes(boolean prune, int room) {
		double maxScore = communalPrefs.elementAt(room).elementAt(0).getRating();
		// System.out.println("Max Score is : " + maxScore);
		
		SortedVector<SimRatedContent> newVotes = new SortedVector<SimRatedContent>();
		SortedVector<SimRatedContent> guestVote;
		SortedVector<SimRatedContent> proxyVote;
		Hashtable<SimRatedContent,Double> ratings = new Hashtable<SimRatedContent,Double>(); 	
		
		for( Guest g : guests) {
			if (g.currentRoom != room) continue;	//only guests in this room contribute.
			boolean voted = false;
			if(g.isActive()) {
				locMessageCount++;
				guestVote = g.getVotes(communalPrefs.elementAt(room));
				if (g.maxRatingOnBallot > 2)
					System.out.println("MAXRATINGONBALLOT: " + "true" + " " + g.maxRatingOnBallot);
				else
					System.out.println("MAXRATINGONBALLOT: " + "false" + " " + g.maxRatingOnBallot);
				for(int i = 0;i<guestVote.size();i++) {
					SimRatedContent r = guestVote.elementAt(i);
					Double rating = ratings.get(r);
					System.out.println("Guest " + g.id + " in room " + g.currentRoom + " vote : " + r.getName() + " is " + i + " (" + r.getRating()+")");
					if(rating!=null) {
						// System.out.println("Entry in common");
						// System.out.println(guestVote.size());
						// rating+=(SmartPartySimulation.NUMGUESTS*10-i);
						rating+=r.getRating();
						voted = true;
					}
					else rating =r.getRating();
					// else rating = new
					// Integer(SmartPartySimulation.NUMGUESTS*10-i);
					ratings.put(r,rating);
				}
				if(SmartPartySimulation.PROXYINGON==1) {
					proxyVote = g.getProxyVotes(communalPrefs.elementAt(room),guestVote);
					for(int i = 0;i<proxyVote.size();i++) {
						SimRatedContent r = proxyVote.elementAt(i);
						Double rating = ratings.get(r);
						System.out.println("Proxy vote : " + r.getName() + " is " + i + " (" + r.getRating()+")");
						if(rating!=null) {
							voted = true;
							rating+=r.getRating();
						}
						else rating = r.getRating();
						ratings.put(r,rating);
						}
				}
				if(voted) locMessageCount++;
					
			} else {
					// System.out.println("Discounting inactive guest");
			}
		}
		
		if (SmartPartySimulation.PARTYMODE == SmartPartySimulation.STRONGPREFVOTE){
			// if we have no votes from anyone due to no one having strong enough preference for items on ballot, pick randomly.
			if (ratings.isEmpty()){
				SimRatedContent src = communalPrefs.elementAt(room).elementAt(rng.nextInt(communalPrefs.elementAt(room).size()));
				ratings.put(src,1.0);
			}
		}
		
		for(SimRatedContent rc : ratings.keySet()) {
			MediaMetaData mmd = pool.getContentDescriptor(rc.getName());
			newVotes.add(new SimRatedContent(mmd.getFilename(),ratings.get(rc)));
		}

		// Analyze votes
		double maxscore = 10000;
		int count = 0;
		for(int i = 0; i<newVotes.size();i++) {
			double rating = newVotes.elementAt(i).getRating();
			// System.out.println(i+","+rating);
			if(rating<maxscore) { 
				if(maxscore!=10000) {
					// System.out.println(count + " entries at " + maxscore);
				}
				// System.out.println("Reseting maxscore to " + rating);
				maxscore = rating; 
				count = 1; 
				}
			else count ++;
		}
		// if(prune) newVotes.remove(communalPrefs.size()-1); //prune last
		// element
		if(prune) {
			
			int halfsize = newVotes.size()/2;
			//int halfsize = newVotes.size()-1;
			// System.out.println("half size is " + halfsize);
			while(newVotes.size() > halfsize) 
				newVotes.remove(halfsize);
			
		}
		
		return newVotes;
	}
	
	/**
	 * Randomly resort vector to avoid favoring certain orderings
	 * @return Re-sorted vector, where equivalent items are shuffled.
	 */
	SortedVector refreshSortedVector(SortedVector src) {
		SortedVector dest = new SortedVector();
		int size = src.size();
		// dest.setSize(size);
		int done = 0;
		boolean completed[] = new boolean[size];
		int i = Math.abs(rng.nextInt() % size);
		while(done!=size) {
			while(completed[i]==true) {
				i = Math.abs(rng.nextInt() % size);
			}
			// System.err.println(done);
			dest.add(src.elementAt(done));
			completed[i] = true;
			done++;
		}
		return dest;
	}
	
	/**
	 * Chooses the songs to be played this round. Selection method is specified in {@link SmartPartySimulation#PARTYMODE}.
	 * @return Vector of songs to be played in each room.
	 */
	public Vector<MediaMetaData> pickSong() {
		/*
		 * Vote if we're in that mode, otherwise just update the preference
		 * vector
		 * 
		 */
		if(SmartPartySimulation.PARTYMODE == SmartPartySimulation.VOTE || SmartPartySimulation.PARTYMODE == SmartPartySimulation.STRONGPREFVOTE) 
			updateCommunalPrefsVote(SmartPartySimulation.NUMVOTES);
		else if(SmartPartySimulation.PARTYMODE == SmartPartySimulation.MAXSAT)
			updateCommunalPrefs();
		else if(SmartPartySimulation.PARTYMODE == SmartPartySimulation.MAXFAIR)
			updateCommunalPrefsMaxFair();
		else if(SmartPartySimulation.PARTYMODE == SmartPartySimulation.MAXHYBRID)
			updateCommunalPrefsMaxHybrid();
		else if(SmartPartySimulation.PARTYMODE == SmartPartySimulation.TIERVOTE) 
			updateCommunalPrefsVoteTiered(SmartPartySimulation.NUMVOTES);
		else if(SmartPartySimulation.PARTYMODE == SmartPartySimulation.ROUNDROBIN) 
			updateCommunalPrefsRoundRobin();
		else if(SmartPartySimulation.PARTYMODE == SmartPartySimulation.LOCALVOTE)
			updateCommunalPrefsVoteLocal(SmartPartySimulation.NUMVOTES);
		else if(SmartPartySimulation.PARTYMODE == SmartPartySimulation.GOALBASED)
			updateCommunalPrefsGoalBased();
		else if(SmartPartySimulation.PARTYMODE == SmartPartySimulation.GROUPCOALESCE)
			updateCommunalPrefsCoalesceGroups();
		else if (SmartPartySimulation.PARTYMODE == SmartPartySimulation.RANDOMDJ || SmartPartySimulation.PARTYMODE == SmartPartySimulation.VOTEDJ){
			updateCommunalPrefsRandomDJ();
		}
		else if (SmartPartySimulation.PARTYMODE == SmartPartySimulation.VOTENEWMUSIC){
			updateCommunalPrefsVote(SmartPartySimulation.NUMVOTES);
		}
		else if (SmartPartySimulation.PARTYMODE == SmartPartySimulation.COORDINATEVOTENEWMUSIC){
			updateCommunalPrefsVote(SmartPartySimulation.NUMVOTES);
		}
		
		
		boolean oneRoomHasPreference = false;	// flag that is set true if one room has preference
		for (Vector<SimRatedContent> roomPrefs : communalPrefs)
			if(roomPrefs.size()!=0) oneRoomHasPreference = true; //found a room with a preference
		if (!oneRoomHasPreference)
				return null; //no room has a preference!
	
		Vector<MediaMetaData> songsPicked = new Vector<MediaMetaData>(SmartPartySimulation.NUMROOMS);
		// in songsPicked, entry i is the song picked for room i
		// songsPicked is returned at end of function
		
		for (int i = 0; i < SmartPartySimulation.NUMROOMS; i++){
			// add the top choice of each room to songsPicked
			if (communalPrefs.elementAt(i).size() != 0)
				songsPicked.add(pool.getContentDescriptor(communalPrefs.elementAt(i).elementAt(0).getName()));
			else
				songsPicked.add(null);
		}
		
		return songsPicked;
	}
	
	public boolean isMediaAvailable(MediaMetaData song) {
		if(song==null ) return true; // null is always available
		int active = 0;
		// System.err.print(",looking for " + song);
		for(int i = 0; i<guests.length;i++) {
			if(guests[i].isActive()) active++;
			// if(guests[i].songs.contains(song)) {
				// System.err.print(",possessed by guest " + i);
			// }
			if(guests[i].isActive() && guests[i].songs.contains(song) && guests[i].getPower()>0) return true;
		}
		// System.err.print(",active: " + active);
		
		// Should we count # of songs tried that were unavailable?
		
		// System.err.println(song + " is unavailable");
		return false;
	}
	
	/**
	 * Play the songs chosen in each room. Notifies each guest of which song was played.
	 * Guests gain satisfaction based on the songs they hear.
	 * @param songs Songs chosen for each room.
	 */
	public void playSong(Vector<MediaMetaData> songs) {
		
		
		double currentMinPow = 1000000;
		
		// iterate through guests and find song
		synchronized(guests) {
			/*
			 * for(int i = 0; i<guests.length;i++) { if(guests[i].isActive() &&
			 * guests[i].songs.contains(song) && guests[i].getPower()>0) {
			 * if(guests[i].getPower()<currentMinPow) { currentMinPow =
			 * guests[i].getPower(); currentGuest = i; } } } if(currentGuest>=0)
			 * guests[currentGuest].stayAwakeForSong();
			 */
		// iterate through guests and update preferences, record happiness along
		// the way
		for(int i = 0; i<guests.length;i++) {
			
			int sat = guests[i].heardSong(songs);
			if(guests[i].hasVCS) guests[i].vcs.reportSatisfaction(sat);
			else reportSatisfaction(sat);
			}
		}
		
		if(SmartPartySimulation.PARTYMODE == SmartPartySimulation.TIERVOTE) {
			for(int room = 0; room < SmartPartySimulation.NUMROOMS; room++)
				for(VoteCoordinator vc : vcs.elementAt(room)) {
					locMessageCount++; //to advertise the song
					locMessageCount+= 18; //heartbeats during the song
				}
			
		} else {
			for(int i = 0; i<guests.length;i++) {
				locMessageCount++; //to advertise the song
				locMessageCount+= 18; //heartbeats during the song
			}
		}
		
		if (SmartPartySimulation.PARTYMODE == SmartPartySimulation.RANDOMDJ){
			// figure out how well each dj did this round
			// determines if they get to continue picking songs.
			computeDJRatingMean();
		}
		// System.err.print(",rating="+ratingSum+",");
		// printPowerInfo();
	}
	
	/**
	 * Print to stdout the population of each room.
	 */
	public void printRoomPopulations() {
		for(int room=0; room < SmartPartySimulation.NUMROOMS; room++) {
			System.out.println("Room " + room + " contains " + roomPopulation[room] + " guests.");
		}
	}
	
	/**
	 * Compute and print to stdout the fairness of the distribution of satisfaction in each room for the last round.
	 */
	public void printInstantRatingGCPerRoom() {
		// for every room in the party, compute instantaneous rating fairness
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			// only look at non empty rooms
			if (roomPopulation[room] == 0) continue;
			
			GiniCoefficient gc = new GiniCoefficient();
			for(int i = 0; i < guests.length; i++){
				// only look at guests in the current room we're calculating.
				if (guests[i].currentRoom != room) continue;
				
				// add satisfaction value to GC object.
				double sat = guests[i].getLastRating();
				gc.add(sat);
			}
			
			double result;
			try{
				result = gc.getCoef();
			} catch(StatisticsException se){
				se.printStackTrace();
				result = 0.0;
			}
			
			System.out.println("GC for room " + room + ": " + result);
		}
	}
	
	/**
	 * Calculate the fairness of the distribution of satisfaction for the last round.
	 * @return Instantaneous fairness (Gini Coefficient).
	 */
	public double getInstantRatingGC() {
		GiniCoefficient gc = new GiniCoefficient();
		synchronized(guests) {
			for(int i = 0; i<guests.length;i++) {
			
				double sat = guests[i].getLastRating();
				//System.out.println("             sat: " + sat);
				gc.add(sat);
				}
		}
		double result;
		try {
			result = gc.getCoef();
		} catch (StatisticsException se) {
			se.printStackTrace();
			result = 0.0;
		}
		return result;
	}

	/*
	 * Song is unavailable for some reason, reduce preference for this song.
	 */
	
	private void reportSatisfaction(int sat) {
		// TODO Auto-generated method stub
		
	}

	public void skipSong(MediaMetaData song) {
		for(int i = 0; i<guests.length;i++) {
			guests[i].skipSong(song);
		}		
	}
	
	public Statistics getPowerInfo() {
		Statistics stats = new Statistics();
		double powerConsumed = 0;
		
		for(int i = 0; i<guests.length;i++) {
			double power = guests[i].getPower();
			powerConsumed += (GuestPower.POWERCAPACITY-power);
			stats.add(power);
		}		
		return stats;
	}
	
	public void printPowerInfo() {
		Statistics stats = getPowerInfo();
		try {
			System.out.println("Average power: " + stats.average() + " stdev: " + stats.stdev());
			System.out.println("Total power consumed: "  + ((SmartPartySimulation.NUMGUESTS*GuestPower.POWERCAPACITY)-(stats.average()*SmartPartySimulation.NUMGUESTS)));
		} catch (StatisticsException se) {}
	}

	public double getMaxMessageCount() {
		double messageCount = 0;
		for(int i = 0; i<guests.length; i++) {
			if(guests[i].messageCount>messageCount) 
				messageCount = guests[i].messageCount;
		}
		return messageCount;
	}
	
	public double getLocMessageCount() {
		return locMessageCount;
	}
	
	/**
	 * Get the total rating for an individual guest
	 * @param guest Guest ID to look up the total rating for. Index in {@link #guests}.
	 * @return {@link Guest#getTotalRating()} for that guest.
	 */
	public double getRatingInfo(int guest) {
		
		return guests[guest].getTotalRating();
		
	}
	
	/**
	 * Gather information on the total ratings guests have for the party.
	 * @return {@link Statistics} object containing {@link Guest#getTotalRating()} for all guests.
	 */
	public Statistics getRatingInfo() {
		Statistics stats = new Statistics();
		double totalRating = 0;
		double currRating = 0;
		for(int i = 0; i<guests.length;i++) {
			currRating = guests[i].getTotalRating();
			// System.out.println("Guest " + i + " rates party " + currRating);
			totalRating+= currRating;
			stats.add(currRating);
		}		
		return stats;
	}
	
	/**
	 * Print rating average and standard deviation for the party to stdout.
	 */
	public void printRatingInfo() {
		Statistics stats = getRatingInfo();
		try {
		System.out.println("Average rating: " + stats.average() + " stdev: " + stats.stdev());// + "
																								// total:
																								// " +
																								// totalRating);
		} catch (StatisticsException se) {}
	}
	
	/**
	 * Calculate the mean satisfaction gained by all guests last round.
	 * Guests only get satisfaction from the song played in the room they are in.
	 * @return Mean satisfaction for the songs played last round. 
	 */
	public double getLastRoundMeanRating(){
		double sum = 0.0;
		for(int i = 0; i<guests.length; i++){
			sum += guests[i].getLastRating();
		}
		return sum / guests.length;
	}
	
	/**
	 * @param hittype Type of hit. See constants in panoply.apps.smartparty.simulation.Guest class
	 * @return mean rating for this round for users who had this type of hit.
	 */
	public Vector<Double> getLastRoundHitTypeRatings(int hittype){
		Vector<Double> ratings = new Vector<Double>(); 
		for (Guest g : guests){
			if (g.lastHitType == hittype){
				ratings.add(g.lastRating);
			}
		}
				
		return ratings;
	}
	
	/**
	 * Find out how many guests changed rooms last round. used to determine if party "stabilizes" over time.
	 * @return (number of guests that changed rooms last round) / (total number of guests)
	 */
	
	public double getLastRoundRoomChangesPerGuest(){
		double sum = 0.0;
		for (int i = 0; i < guests.length; i++)
			if (guests[i].changedRoomLastRound)
				sum += 1;
		return sum / guests.length;
	}
	
	/**
	 * Get the standard deviation of the various room populations. 
	 * Used to determine if room populations are relatively equal, or if there is wide variation between room populations.
	 * @return Standard deviation of room populations.
	 */
	public double getRoomPopulationStDev(){
		double roomPopMean = 0;
		for (int x : roomPopulation)
			roomPopMean += x;
		roomPopMean /= SmartPartySimulation.NUMROOMS;
		
		double devs[] = new double[SmartPartySimulation.NUMROOMS];
		
		for (int i = 0; i < SmartPartySimulation.NUMROOMS; i++){
			devs[i] = roomPopulation[i] - roomPopMean;
			devs[i] *= devs[i];
		}
		
		double devsMean = 0;
		for (double x : devs)
			devsMean += x;
		
		devsMean /= SmartPartySimulation.NUMROOMS;
		
		return Math.sqrt(devsMean); 
	}
		
	public Statistics getAvailabilityInfo() {
		return availStats;
		
	}
	public boolean stillActive() {
		return true;
	}
	
	public void run() {
		
	}
	
	/**
	 * A big method that takes care of movement, vote coordination group alignment, and vote proxying for each round.
	 * @param guestsMove True if guests should move this round. False for the first round.
	 */
	public void runOneIter(boolean guestsMove) {
			
			if(songCount == 0) songCount = pool.mediaCount.keySet().size();
			synchronized(guests) {
				if(++currRound>=maxRounds) currRound=0;
					
					if (guestsMove){
						//process guest movement.
						
						//reset room populations to be built during guest movement processing
						roomPopulation = new int[SmartPartySimulation.NUMROOMS];
						
						for(int i=0; i < guests.length; i++){
							int oldRoom = guests[i].currentRoom; //save the current room
							int newRoom = guests[i].nextRoom(); // calculate and save the next room
								
							//update room population
							roomPopulation[newRoom]++;
							
							if (oldRoom != newRoom){
								// the guest moved to a new room
								System.out.println("Guest " + i + " moves from room " + oldRoom + " to " + newRoom);
								
								
								//we may need to disassociate from coordination group
								if(SmartPartySimulation.COORDINATEVOTE && guests[i].hasVCS()) {
									
									// guest i is part of a vote coordination group
									VoteCoordinator v = guests[i].vcs;
									
									guests[i].clearVCS();
									guests[i].setHasVCS(false);
	
									if (v.guests.size() == 0){
										//no other members
										//we can just destroy this vote coordination group
										Vector<VoteCoordinator> roomVcs = vcs.elementAt(oldRoom);
										roomVcs.remove(v);
										vcs.set(oldRoom, roomVcs);
									}
								}
							}
							
							if (guests[i].vcs != null && guests[i].currentRoom != guests[i].vcs.currentRoom)
								System.err.println("GUEST NOT IN SAME ROOM AS COORDINATOR");
						}
					}
					//write out guest populations
					printRoomPopulations();
					// save stats.
					for(int room=0; room < SmartPartySimulation.NUMROOMS; room++) {
						roomPopStats[room].add(roomPopulation[room]);
					}
									
					// randomly put guests to sleep based on sleepRate.
					for(int i = 0; i<guests.length;i++) {
						guests[i].resetProxy(); // reset proxy status
						// if(rng.nextDouble()<SmartPartySimulation.DYNAMISM) {
						if(rng.nextDouble()<guests[i].sleepRate) {
							guests[i].setActive(false);
						} else guests[i].setActive(true);
					}
					
					//check for rooms that are populated, but have no active guests
					//pick a random guest in such a room 
					//wake them up to be proxy later.
					for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
						if (roomPopulation[room]==0) continue;	//empty rooms aren't a concern.
						
						boolean existsAnActiveGuest = false;
						//look for an active guest in this room.
						for (int g=0; g < guests.length; g++){
							if (guests[g].currentRoom != room) continue;	//only want guests in this room
							
							if (guests[g].isActive){
								existsAnActiveGuest = true;
								break;
							}
						}
						if (!existsAnActiveGuest){
							int chosenGuest = rng.nextInt(roomPopulation[room]);	//number of guest in room
							int chosenGuestIndex = 0; //number of guest in guests array...to be determined below.
							do {
								//	find next guest in this room
								while (guests[chosenGuestIndex].currentRoom != room)
									chosenGuestIndex++;	
								chosenGuest--;
							} while (chosenGuest >= 0);
							// set the chosen guest active.
							guests[chosenGuest].setActive(true);
						}
					}						
					
					/*
					 * Coordination support
					 */
					
					/*
					 * Adjust weights, alert VCS' to adjust weights
					 * 
					 */
						if(SmartPartySimulation.USECLIENTFEEDBACK) {
							improveBasedOnFeedback();
							if(SmartPartySimulation.COORDINATEVOTE) {
								for(int room = 0; room < SmartPartySimulation.NUMROOMS; room++)
								for(VoteCoordinator vc : vcs.elementAt(room)) {
									vc.improveBasedOnFeedback();
								}
							}
							
						}
					
					/*
					 * 
					 */
					
					
					if(SmartPartySimulation.COORDINATEVOTE) {
						for(int room=0; room < SmartPartySimulation.NUMROOMS; room++){
							
							// get rid of empty vote coordination groups.
							if (vcs.elementAt(room).size() > 0)
								for (int vc = 0; vc < vcs.elementAt(room).size(); vc++)
									while(vc < vcs.elementAt(room).size() && vcs.elementAt(room).elementAt(vc).guests.size() == 0)
										vcs.elementAt(room).remove(vc);

							if (roomPopulation[room] == 0) continue; //skip empty rooms, they dont need vote coordination...

							// find and report some errors...
							// none of these should come up
							for (VoteCoordinator v : vcs.elementAt(room)){
								if (v.guests.size() == 0)
									System.err.println("VCS ERROR: EMPTY VCS");
								if (v.currentRoom != room)
									System.err.println("VCS ERROR: VCS IN WRONG ROOM");
								if (v.coordinator == null)
									System.err.println("VCS ERROR: NULL COORDINATOR");
								else if (v.coordinator.currentRoom != room){
									System.err.println("VCS ERROR: COORDINATOR IN WRONG ROOM");
									if (!v.guests.contains(v.coordinator))
										System.err.println("VCS ERROR: COORDINATOR NOT MEMBER OF VCS");
								}
								for (Guest aGuest : v.guests)
									if (aGuest.currentRoom != room)
										System.err.println("VCS ERROR: GUEST IN WRONG ROOM FOR VCS");
							}
							
							if(vcs.elementAt(room).size()==0) {
								//no VCS in this room
								//choose first guest in this room to initiate one.
								//per check above, room is guaranteed not empty.
								int g = 0;
								for (; g < guests.length; g++)
									if (guests[g].currentRoom == room) break;
								VoteCoordinator vc = new VoteCoordinator(guests[g], this);
								vcs.elementAt(room).add(vc);
							}
							
							for(int j=0;j<vcs.elementAt(room).size();j++) {
								vcs.elementAt(room).elementAt(j).coordinator.incrementMessageCount(); //Each VCS sent a beacon
								//SENT BEACON TO WHOM? -- SmartPartyMaster?
							}
							
							for(int i = 0; i<guests.length;i++) {
								if(guests[i].currentRoom != room) continue; //only guests in this room.
								if(!(guests[i] instanceof VoteCoordinator)) {
									double attract = -1000;
									int vcsnum = -1;
									//FIX VCS advertisement count
									//need to record local messages received at S.P.S
									for(int j = 0;j<vcs.elementAt(room).size();j++) {
										guests[i].incrementMessageCount(); //each guest receives a beacon for each VCS
										
										double tempattract = vcs.elementAt(room).elementAt(j).calculateAttraction(guests[i]);
										System.out.println("Guest " + i + " is attracted to VCS " + j + " with a " + tempattract);
										if(tempattract>attract) {
											attract = tempattract;
											vcsnum = j;
										}
										
										
									}
									guests[i].getAttractThreshold();
									double attractThresh = SmartPartySimulation.ATTRACTTHRESHOLD;// guests[i].getAttractThreshold();
									// if attraction greater than some threshold,
									// add to VCS
									System.out.println("Guest " + i + " attract thresh for VCS is: " + attractThresh);
									if(attract>=attractThresh) {
										if(!guests[i].hasVCS()) {
											System.out.println("Guest " + i + " joining VCS " + vcsnum);
											vcs.elementAt(room).elementAt(vcsnum).add(guests[i]);
											vcs.elementAt(room).elementAt(vcsnum).coordinator.incrementMessageCount();
											guests[i].incrementMessageCount();
										} else 
										if(guests[i].hasVCS() && attract>guests[i].getAttract()) {
											System.out.println("Guest " + i + " changing affiliation to VCS" + vcsnum);
											
											vcs.elementAt(room).elementAt(vcsnum).add(guests[i]);
											vcs.elementAt(room).elementAt(vcsnum).coordinator.incrementMessageCount();
											guests[i].incrementMessageCount();
										} 
									} else {
										// otherwise, create own VCS
										System.out.println("Current Attract: " + guests[i].getAttract() + ", attract thresh: " +attractThresh);
										if(guests[i].getAttract() <attractThresh) {
											System.out.println("Guest " + i + " creating new VCS, old attract is " + guests[i].getAttract());
											VoteCoordinator vc = new VoteCoordinator(guests[i], this);
											vcs.elementAt(room).add(vc);
										}
									}
								}					
							}
							
							
							for(int k = 0;k<vcs.elementAt(room).size();k++) {
								if(vcs.elementAt(room).elementAt(k).guests.size()==0) vcs.elementAt(room).remove(k);
								else vcs.elementAt(room).elementAt(k).resetNewGoals();
							}
						
							
							
							for(int l=0;l<guests.length;l++) {
								//if(rng.nextDouble()<0.50) 
								if(guests[l].currentRoom != room) continue; //only guests in this room improve goals. 
								guests[l].improveVCSGoals();
							}
							
							for (int l = 0; l < guests.length; l++){
								if(guests[l].currentRoom != room) continue; //only guests in this room.
								guests[l].vcsAttraction = guests[l].vcs.calculateAttraction(guests[l]);
								//System.out.println("VCSATTRACT: guest " + l + " has vcsAttract of " +  guests[l].vcsAttraction);
							}
							
							
						} 
					} // end of vote coordination block
					/* Iterate through inactive nodes */
					 
					for(int i = 0; i<guests.length;i++) {
						if(!guests[i].isActive()) {
							int bestguest = -1;
							double bestguestscore = -1;
							boolean hasproxy = false;
							Vector<Integer> ignorelist = new Vector<Integer>();
							/*
							 * Each inactive node picks an active node to proxy
							 * for it.
							 * 
							 * proxy should be in same room as inactive node.
							 */
							do {
								for(int j = 0; j<guests.length;j++) {
									if (guests[j].currentRoom != guests[i].currentRoom) continue;	//skip guests not in same room.
									
									double tempscore;
									if(guests[j].isActive()) {
										if(ignorelist.contains(new Integer(j))) continue;
										tempscore = guests[i].evaluateProxy(guests[j]);
										if(tempscore>bestguestscore) {
											bestguest = j;
											bestguestscore = tempscore;
										}
									}
								
								}
									/*
									 * The proxy takes a subset of the inactive
									 * node's prefs and temporarily adds it to
									 * it's own.
									 */
									// System.out.println(guests[i].id + "
									// requesting proxy from " +
									// guests[bestguest].id + " with score " +
									// bestguestscore);
									if(bestguest!=-1) {
										hasproxy = guests[bestguest].requestProxy(guests[i]);
										if(!hasproxy) ignorelist.add(bestguest);
									} else 
										hasproxy = true; // can't find
															// anyone, exit loop
								
							} while(!hasproxy);
							
						}
					}
					 
				

					
				for(MediaMetaData mmd : pool.mediaCount.keySet()) {
					if(isMediaAvailable(mmd))
						availCount++;
				}
				availStats.add(availCount);
				availCount = 0;
			}
			
			// calculate room populations
			roomPopulation = new int[SmartPartySimulation.NUMROOMS];
			for (int i = 0; i < SmartPartySimulation.NUMGUESTS; i++)
				roomPopulation[guests[i].currentRoom]++;
		
	}
	
	private void improveBasedOnFeedback() {
		// TODO Auto-generated method stub
		
	}

	int getVCSScore(String artist) {
		int result = 0;
		for(int room = 0; room < SmartPartySimulation.NUMROOMS; room++) {
			for(int i = 0; i<vcs.size();i++) {
				VoteCoordinator v = vcs.elementAt(room).elementAt(i);
				if(v.goals.contains(artist)) result+=v.guests.size()/2;
				
			}
		}
		
		return result;
	}
	
	static int RUNS = 50;
	public static void main(String args[]) {
		MediaPool pool = new MediaPool();
		Random rng  = new Random();
		rng.setSeed(System.currentTimeMillis());
		GuestPool gp = null;
		for(int i = 0; i<RUNS; i++) {
			gp = null;
			while(gp==null) {
			try {
				gp = new GuestPool(SmartPartySimulation.NUMGUESTS,pool,0);
				// System.out.println("Song Overlap: " +
				// guests.calculateSongOverlap());
				// System.out.println("Artist Overlap: " +
				// guests.calculateArtistOverlap());
				// System.out.println(GuestProfile.fives + " " + GuestProfile.fours
				// + " " + GuestProfile.threes + " " + GuestProfile.twos + " " +
				// GuestProfile.ones);
			} catch(GuestException ge ) {
				
			}}
			gp.calculateOverlap();
			gp.printOverlap();
			gp.mediaFrequency();
			//gp.printMediaFreqs();
			System.out.print(".");
			
		}
		gp.printMediaFreqs();
	}
	
	Hashtable<String,Double> overlapTable = new Hashtable<String,Double>();
	Hashtable<Guest,Integer> guestOverlap = new Hashtable<Guest,Integer>();

	Hashtable<String,Double> contentScores = new Hashtable<String,Double>();
	
	void calculateOverlap() {
		overlapTable = new Hashtable<String,Double>();
		guestOverlap=new Hashtable<Guest,Integer>();
		contentScores = new Hashtable<String,Double>();
		for(int i = 0; i<guests.length;i++) {
				
				Guest g = guests[i];
				for(RatedContent rc: g.prefArtistVector) {
					Double val = overlapTable.get(rc.getName());
					Double score = contentScores.get(rc.getName());
					//System.err.println(rc.getRating());
					if(val==null) {
						overlapTable.put(rc.getName(),1.0);
						contentScores.put(rc.getName(),rc.getRating());
					}
					else {
						overlapTable.put(rc.getName(),++val);
						contentScores.put(rc.getName(),score+rc.getRating());
				}
			}
				//guestOverlap.put(g,go);
		}
		for(int i = 0; i<guests.length;i++) {
			int go = 0;
			Guest g = guests[i];
			for(RatedContent rc: g.prefArtistVector) {
				Double val = overlapTable.get(rc.getName());
				if(val>1) go++;
			}
			guestOverlap.put(g,go);
		}
	}
		
	
	Statistics ol = new Statistics();
	
	void printOverlap() {
		double totol = 0;
		for(int i = 0; i<guests.length;i++) {
				Guest g = guests[i];
				//System.out.println(g.id + " : " + ((double) guestOverlap.get(g))/ ((double) g.prefArtistVector.size()));
				totol += ((double) guestOverlap.get(g))/ ((double) g.prefArtistVector.size());
			
		}
		ol.add(totol/guests.length);
		try {
		System.err.println("Avg: " + ol.average());
		} catch (StatisticsException se ) {se.printStackTrace(); }
		
	}

	Hashtable<Integer,Integer> buckets = new Hashtable<Integer,Integer>();
	Hashtable<Integer,Double> valBuckets = new Hashtable<Integer,Double>();
	
	//first key is overlap value
	//second key is score bucket
	//final value is number of entries in that score bucket
	
	Hashtable<Integer,Hashtable<Integer,Double>> densityBuckets = new Hashtable<Integer,Hashtable<Integer,Double>>();
	
	void mediaFrequency() {
		Hashtable<String,Integer> freqs = new Hashtable<String,Integer>();
		Hashtable<String,Double> freqScore = new Hashtable<String,Double>();
		
		SortedVector<RatedContent> retval = new SortedVector<RatedContent>();

		//count how frequently each song occurs
		for(int i = 0; i<guests.length;i++) {
			Guest g = guests[i];
				for(RatedContent rc : g.prefArtistVector) {
					Integer foo = freqs.get(rc.getName());
					if(foo == null) {
						freqs.put(rc.getName(),1);
					} else {
						freqs.put(rc.getName(),foo+1);
					}
					
				}
			}
		//get aggregate score of each pieces of content
		for(String title : contentScores.keySet()) {
			Double score = contentScores.get(title);
			//reinsert the mean score for this title
			contentScores.put(title,score/freqs.get(title));
			
		}
		
		
		for(String title : freqs.keySet()) {
			Integer val = freqs.get(title);
			Integer count = buckets.get(val);
			Double score = valBuckets.get(val);
			Hashtable<Integer,Double> currDenBucket = densityBuckets.get(val);
			if(currDenBucket==null) { 
				currDenBucket = new Hashtable<Integer,Double>();
				densityBuckets.put(val,currDenBucket);
			}
			Double denVal;
			double tmpscore = 0.0;
			if(count == null) {
				count = 1;
				tmpscore = contentScores.get(title);
				score = tmpscore;
				denVal = currDenBucket.get((int) (Math.round(score)));
				if(denVal == null) denVal = 0.0;
			}
			else {
				count ++;
				tmpscore = contentScores.get(title);
				score += tmpscore;
				denVal = currDenBucket.get((int) Math.round(tmpscore));
				//System.err.println(contentScores.get(title));
			}
			//System.err.println(denVal);
			if(denVal==null) denVal = 0.0;
			currDenBucket.put((int) Math.round(tmpscore),++denVal);
			buckets.put(val,count);
			valBuckets.put(val,score);
			}

		
		
		
		
	}	
	
	public void printMediaFreqs() {
		for(Integer key : buckets.keySet()) {
			
			//System.out.println(key+" " + valBuckets.get(key)/buckets.get(key) + " " + buckets.get(key)/RUNS);
			for(Integer key2 : densityBuckets.get(key).keySet()) {
				System.out.println(key + " " + densityBuckets.get(key).get(key2)/RUNS + " " + key2);
			}
			
			}
	
	}
	
	public int getTotalSongHits(){
		int songhits = 0;
		for (Guest g : guests)
			songhits += g.getSongHits();
		return songhits;
	}
	
	public int getTotalArtistHits(){
		int artisthits = 0;
		for (Guest g : guests)
			artisthits += g.getArtistHits();
		return artisthits;
	}
	
	public int getTotalCFSongHits(){
		int cfsonghits = 0;
		for (Guest g : guests)
			cfsonghits += g.getCFSongHits();
		return cfsonghits;
	}
	
	public int getTotalPartyCFSongHits(){
		int partycfsonghits = 0;
		for (Guest g : guests)
			partycfsonghits += g.getPartyCFSongHits();
		return partycfsonghits;
	}
	
	public int getTotalSongMisses(){
		int songmisses = 0;
		for (Guest g : guests)
			songmisses += g.getSongMisses();
		return songmisses;
	}
	
	public Vector<Double> getSongHits(){
		Vector<Double> songhits = new Vector<Double>();
		for (Guest g : guests)
			songhits.add(Double.valueOf(g.getSongHits()));
		return songhits;
	}
	
	public Vector<Double> getArtistHits(){
		Vector<Double> artisthits = new Vector<Double>();
		for (Guest g : guests)
			artisthits.add(Double.valueOf(g.getArtistHits()));
		return artisthits;
	}
	
	public Vector<Double> getCFSongHits(){
		Vector<Double> cfsonghits = new Vector<Double>();
		for (Guest g : guests)
			cfsonghits.add(Double.valueOf(g.getCFSongHits()));
		return cfsonghits;
	}
	
	public Vector<Double> getPartyCFSongHits(){
		Vector<Double> partycfsonghits = new Vector<Double>();
		for (Guest g : guests)
			partycfsonghits.add(Double.valueOf(g.getPartyCFSongHits()));
		return partycfsonghits;
	}
	
	public Vector<Double> getSongMisses(){
		Vector<Double> songmisses = new Vector<Double>();
		for (Guest g : guests)
			songmisses.add(Double.valueOf(g.getSongMisses()));
		return songmisses;
	}
}
