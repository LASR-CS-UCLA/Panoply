package panoply.apps.smartparty.simulation;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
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
	int numGuests;
	Guest []guests;
	MediaPool pool;
	Vector<SortedVector<SimRatedContent>> communalPrefs;
		//communalPrefs is a vector of sorted vectors, one for each room.
		//so, communalPrefs.elementAt(i) is the pref vector for room i.
		//and, communalPrefs.elementAt(i).elementAt(0) is the top choice for room i.
	static int[] roomPopulation = new int[SmartPartySimulation.NUMROOMS];
		//roomPopulation[i] contains the number of guests who are in room i
	static Random rng = null;
	int currRound = 0;
	int maxRounds = 0;
	//static String userDb = "users-top30p";
	//static String userDb = "allusers";
	public static String userDb = "users-top100p";
	double songCount = 0;
	double availCount = 0;
	Statistics availStats;
	Vector<Vector<VoteCoordinator>> vcs = new Vector<Vector<VoteCoordinator>>();
	static ArrayList<GuestProfile> guestList = null;
	static int entriesInDb = 0;
	int locMessageCount = 0;
	ArtificialGuestProfiles agp = null;
	Vector<Double> satisfaction = new Vector<Double>();
	static int iter = 0;
	static int[] rrNextGuest = new int[SmartPartySimulation.NUMROOMS];
		//array of indices showing who was the last person to select a song in each room (in round robin selection)
	Statistics roomPopStats[];	// keep history of room populations for getting stats for this iteration of the party
	public GuestPool(int numGuests,MediaPool mpool) throws GuestException {
		this.numGuests = numGuests;
		this.pool = mpool;
		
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
		rng.setSeed(100+iter++);
		

		maxRounds = (int) Math.ceil(1/SmartPartySimulation.DYNAMISM);
		
		
		// create Guest Profiles (from data, or artifical profiling)
		loadGuests();
		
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
		
		for(int i = 0; i<numGuests;i++) {
			
			int j = rng.nextInt(entriesInDb);
			while(guestList.get(j).inuse) {
				j = rng.nextInt(entriesInDb);
			}
			GuestProfile p = guestList.get(j);
			p.inuse = true;
			guests[i].assignPrefs(p);
			guests[i].processMedia(pool);
			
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
				GuestProfile gn = new GuestProfile(user);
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
		}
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
	
	// This algorithm is run when PARTYMODE static variable in SmartPartySimulation is
	// equal to LOCALVOTE
	// The algorithm localizes the voting to each group and then picks the song that has
	// the highest total rating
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
				for(SimRatedContent rc : r)
					ratings.put(rc,(int)rc.getRating());
			}
			
			for(SimRatedContent rc : ratings.keySet()) {
				MediaMetaData mmd = pool.getContentDescriptor(rc.getName());
				SortedVector<SimRatedContent> roomPrefs = communalPrefs.elementAt(room);
				roomPrefs.add(new SimRatedContent(mmd.getFilename(),ratings.get(rc)));
				communalPrefs.setElementAt(roomPrefs, room);
			}
		}
	}
	// This algorithm is run when PARTYMODE static variable in SmartPartySimulation is
	// equal to GOALBASED
	// the algorithm lets each group choose a favorite artist. Then it goes through the
	// preference lists of the guests in each group finding the first song from the group's
	// favorite artist. The song that gets the most hits is chosen for that group. Ties are
	// broken by choosing the song that has the highest total rating. 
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
													if (artist.getName().equalsIgnoreCase(name.substring(0,name.indexOf("^")))) {
														int index = guest.prefArtistVector.indexOf(artist);
														artist.setDecay(Math.pow(GuestProfile.RATINGBASE,4)+1.0);
														break;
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
	// Helper method to get the favorite artist for each group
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
	
	// This algorithm is run when PARTYMODE static variable in SmartPartySimulation is
	// equal to GROUPCOALESCE
	// The algorithm coalesces those groups whose satisfaction is less than a particular
	// threshold. 
	public void updateCommunalPrefsCoalesceGroups() {
		
		this.updateCommunalPrefsVoteLocal(SmartPartySimulation.NUMVOTES);
		
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++){
			
			if (roomPopulation[room] == 0) continue; // don't take a vote if no one is in the room.
		
			Vector<VoteCoordinator> vcToBeCoalesced = new Vector<VoteCoordinator>();
			Vector<Statistics> groupSatisfactions =  
				calculateGroupSatisfaction(communalPrefs.elementAt(room).elementAt(0), room);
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
		int totalGoalSize = 0;
		totalGoalSize += oldGoals.size();
		// add guests from other groups (that are to be coalsced) to the first vote
		// coordinator's guest list
		for (int i = 1; i < voteCoordinators.size(); i++) {
			totalGoalSize += voteCoordinators.elementAt(i).goals.size();
			for (Guest g : voteCoordinators.elementAt(i).guests) {
					vc.guests.add(g);
			}
		}
		// add goals by choosing one from each vote coordinator's goal list until
		// max goal size is reached or until the goal sets of the groups are exhausted 
		int goalIndex = 0;
		while(vc.goals.size() < 20 && vc.goals.size() < totalGoalSize) { 
			for (int i = 0; i < voteCoordinators.size(); i++) {
				String goal = "";
				if (i == 0) {
					goal = oldGoals.elementAt(goalIndex);
				} else {
					goal= voteCoordinators.elementAt(i).goals.elementAt(goalIndex);
				}
				if (!vc.goals.contains(goal)) {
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
	
	// helper method that calculates guest satisfactions for all the groups
	// if the song specified by the parameter "rc" was to be played in room room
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
	
	/*
	 * randomly resort vector to avoid favoring certain orderings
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
	
	public Vector<MediaMetaData> pickSong() {
		/*
		 * Vote if we're in that mode, otherwise just update the preference
		 * vector
		 * 
		 */
		if(SmartPartySimulation.PARTYMODE == SmartPartySimulation.VOTE) 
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
		// System.err.print(",rating="+ratingSum+",");
		// printPowerInfo();
	}
	
	public void printRoomPopulations() {
		for(int room=0; room < SmartPartySimulation.NUMROOMS; room++) {
			System.out.println("Room " + room + " contains " + roomPopulation[room] + " guests.");
		}
	}
	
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
	
	
	public double getRatingInfo(int guest) {
		
		return guests[guest].getTotalRating();
		
	}
	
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
	
	public void printRatingInfo() {
		Statistics stats = getRatingInfo();
		try {
		System.out.println("Average rating: " + stats.average() + " stdev: " + stats.stdev());// + "
																								// total:
																								// " +
																								// totalRating);
		} catch (StatisticsException se) {}
	}
	
	/*
	 * double getLastRoundMeanRating()
	 * 
	 * returns the mean satisfaction for the songs played in the last round of the party
	 * guests get satisfaction from the song played in the room they are in. 
	 */
	public double getLastRoundMeanRating(){
		double sum = 0.0;
		for(int i = 0; i<guests.length; i++){
			sum += guests[i].getLastRating();
		}
		return sum / guests.length;
	}
	
	/*
	 * double getLastRoundRoomChangesPerGuest()
	 * 
	 * returns (number of guests that changed rooms last round) / (total number of guests)
	 * 
	 * used to determine if party "stabilizes" over time.
	 */
	
	public double getLastRoundRoomChangesPerGuest(){
		double sum = 0.0;
		for (int i = 0; i < guests.length; i++)
			if (guests[i].changedRoomLastRound)
				sum += 1;
		return sum / guests.length;
	}
	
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
	
	public void runOneIter(boolean guestsMove) {
			
			if(songCount == 0) songCount = pool.mediaCount.keySet().size();
			synchronized(guests) {
				if(++currRound>=maxRounds) currRound=0;
					//reset room populations to be built during guest movement processing
					roomPopulation = new int[SmartPartySimulation.NUMROOMS];
					
					if (guestsMove){
						//process guest movement.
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
							if (roomPopulation[room] == 0) continue; //skip empty rooms, they dont need vote coordination...
							
							
							
							// get rid of empty vote coordination groups.
							if (vcs.elementAt(room).size() > 0)
								for (int vc = 0; vc < vcs.elementAt(room).size(); vc++)
									while(vc < vcs.elementAt(room).size() && vcs.elementAt(room).elementAt(vc).guests.size() == 0)
										vcs.elementAt(room).remove(vc);
							
							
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
											
											vcs.elementAt(room).elementAt(vcsnum).coordinator.incrementMessageCount();
											guests[i].incrementMessageCount();
											vcs.elementAt(room).elementAt(vcsnum).add(guests[i]);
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
				gp = new GuestPool(SmartPartySimulation.NUMGUESTS,pool);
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
		
	
	static Statistics ol = new Statistics();
	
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

	static Hashtable<Integer,Integer> buckets = new Hashtable<Integer,Integer>();
	static Hashtable<Integer,Double> valBuckets = new Hashtable<Integer,Double>();
	
	//first key is overlap value
	//second key is score bucket
	//final value is number of entries in that score bucket
	
	static Hashtable<Integer,Hashtable<Integer,Double>> densityBuckets = new Hashtable<Integer,Hashtable<Integer,Double>>();
	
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
	
}
