package panoply.apps.smartparty.simulation;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.Random;
import java.util.Vector;
import panoply.apps.smartparty.MediaMetaData;
import panoply.apps.smartparty.RatedContent;
import panoply.apps.smartparty.UserPair;
import panoply.utils.SortedVector;
import panoply.utils.Statistics;
import panoply.utils.StatisticsException;

public class GuestPool implements Runnable {
	int numGuests;
	Guest []guests;
	MediaPool pool;
	SortedVector<RatedContent> communalPrefs;
	Random rng;
	int currRound = 0;
	int maxRounds = 0;
	static String userDb = "users-top30p";
	double songCount = 0;
	double availCount = 0;
	Statistics availStats;
	
	static ArrayList<GuestProfile> guestList = null;
	static int entriesInDb = 0;	
	public GuestPool(int numGuests,MediaPool mpool) throws GuestException {
		this.numGuests = numGuests;
		this.pool = mpool;
		
		songCount = 0;
		availCount = 0;
		availStats = new Statistics();
		
		rng = new Random();
		maxRounds = (int) Math.ceil(1/SmartPartySimulation.DYNAMISM);
		guests = new Guest[numGuests];
		FileInputStream fis = null;
		if(guestList == null) {
			try {
				fis = new FileInputStream(userDb);
			} catch (FileNotFoundException fnfe) { fnfe.printStackTrace(); }
			BufferedReader br = new BufferedReader(new InputStreamReader(fis));
			guestList = new ArrayList<GuestProfile>();
			
			try {
				while(br.ready()) {
					String user = br.readLine().trim();
					//System.out.print("\nProcessing " + user);
					GuestProfile gn = new GuestProfile(user);
					if(gn.sortedContentVec.size()>0) {
						guestList.add(gn);
						entriesInDb++;
					}
				}
			} catch (IOException ie) { ie.printStackTrace(); }
		} else { 
			//System.err.println("resetting guest list");
			for(int i = 0; i<guestList.size();i++)
				guestList.get(i).inuse = false;
		}
		if(numGuests>entriesInDb) {
			System.err.println("Not enough user profiles to run this party!");
			System.exit(0);
		}

		for(int i = 0; i<numGuests;i++) {
			guests[i] = new Guest(i,SmartPartySimulation.NUMGUESTSONGS);
			
			int j = rng.nextInt(entriesInDb);
			while(guestList.get(j).inuse) {
				j = rng.nextInt(entriesInDb);
			}
			GuestProfile p = guestList.get(j);
			p.inuse = true;
			guests[i].assignPrefs(p);
			guests[i].processMedia(pool);
			
			//guests[i].cleanPrefs(pool);
			
			//guests[i].assignMedia(pool);
			//guests[i].generatePrefs(pool);
			
		}
		//int threshold = (int) Math.round(numGuests/4);
		//int threshold = SmartPartySimulation.NUMGUESTS < 4 ? 0 : 1;
		int threshold = 1;
		pool.cleanup(threshold);
		
		for(int i = 0; i<numGuests;i++) {
			guests[i].cleanPrefs(pool);
			/*
			if(guests[i].prefVector.size()<SmartPartySimulation.NUMGUESTSONGS) {
				System.err.println("Guest " + i + ","+guests[i].prefVector.size());
				throw new GuestException();
			}*/
			guests[i].assignMedia(pool);
			//System.out.println("done assigning media -- guest has pref vector " + guests[i].prefVector.size());
		}
		//if(Guest.maxmin<1024) throw new GuestException();
		
		//Throw out parties without sufficient unique media to last
		Hashtable<MediaMetaData,Integer> uniqueMedia = new Hashtable<MediaMetaData,Integer>();
		for(int i = 0; i<numGuests;i++) {
			for(MediaMetaData mmd: guests[i].songs) {
				if(uniqueMedia.get(mmd)==null) uniqueMedia.put(mmd,0);
			}
		}
		//System.err.println(uniqueMedia.keySet().size()+","+SmartPartySimulation.PARTYLENGTH);
		if(uniqueMedia.keySet().size()<SmartPartySimulation.PARTYLENGTH) {
			System.err.println("Bad party, not enough media");
			throw new GuestException();
		}
		
		
		updateCommunalPrefs();
		
	}
	
	
	void updateCommunalPrefs() {
		boolean guestRated = false;
		communalPrefs = new SortedVector<RatedContent>();
		for(MediaMetaData mmd : pool.mediaMetaData) {
			guestRated = false;
			double rating = 0;
			for( Guest g : guests) {
				if(g.isActive()) {
					RatedContent rc = g.getRatedContent(mmd);
					if(rc!=null){ //if guest has rated this content
						rating += rc.getRating();
						guestRated = true;
						//rating += rc.getRating() > 0 ? 1 : (rc.getRating() == 0 ? 0 : -1);
						//rating += rc.getRating() > 4 ? 2 : rc.getRating() > 3 ? 1 : 0;
						//rating += rc.getRating() <3 ? -1 : 0; 
					}
						
				} else {
					//System.out.println("Discounting inactive guest");
				}
			}
			if(guestRated)
				communalPrefs.add(new RatedContent(mmd.getFilename(),rating));
		}
	}

	void updateCommunalPrefsVote(int numVotes) {
		communalPrefs = new SortedVector<RatedContent>();
		Hashtable<RatedContent,Integer> ratings = new Hashtable<RatedContent,Integer>(); 	
		for( Guest g : guests) {
			if(g.isActive()) {
				//System.out.println("Guest " + g.id + " is active.");
				for(int i = 0; i<numVotes; i++) {
					RatedContent r = g.prefVector.elementAt(i);
					//System.out.println("Guest " + g.id + " suggests " + r);
					Integer rating = ratings.get(r);
					if(rating!=null) {
						//System.out.println("Entry in common");
						rating+=r.getRating();
					}
					else rating = new Integer((int) r.getRating());
					ratings.put(r,rating);
				}
				if(SmartPartySimulation.PROXYINGON==1) {
					Vector<Guest> proxied = g.getProxied();
					for(Guest p : proxied) {
						for(int i = 0; i < (SmartPartySimulation.PROXYCAP < numVotes ? SmartPartySimulation.PROXYCAP : numVotes); i++) {
							RatedContent r = p.prefVector.elementAt(i);
							Integer rating = ratings.get(r);
							//System.out.println("Proxy  suggests " + r);
							if(rating!=null) {
								//System.out.println("Entry in common");
								rating+=r.getRating();
							}
							else rating = new Integer((int) r.getRating());
							ratings.put(r,rating);
						}
					}
				}
			} else {
					//System.out.println("Discounting inactive guest");
			}
		}
			
		for(RatedContent rc : ratings.keySet()) {
			MediaMetaData mmd = pool.getContentDescriptor(rc.getName());
			communalPrefs.add(new RatedContent(mmd.getFilename(),ratings.get(rc)));
		}
	
	//	while(communalPrefs.size()>1)
		int lastsize = 0;
		boolean prune = false;
		while(communalPrefs.size()>2) {
			if(communalPrefs.size() == lastsize) {
				prune = true;  
			} else {
				lastsize = communalPrefs.size();
				prune = false;
			}
			//System.out.println(communalPrefs.size() + " ");
			communalPrefs = iterateVotes(prune);
		}
	}
		
	public SortedVector<RatedContent> iterateVotes(boolean prune) {
		double maxScore = communalPrefs.elementAt(0).getRating();
		//System.out.println("Max Score is : " + maxScore);
		
		SortedVector<RatedContent> newVotes = new SortedVector<RatedContent>();
		SortedVector<RatedContent> guestVote;
		SortedVector<RatedContent> proxyVote;
		Hashtable<RatedContent,Integer> ratings = new Hashtable<RatedContent,Integer>(); 	
		
		for( Guest g : guests) {
			if(g.isActive()) {
				guestVote = g.getVotes(communalPrefs);
				for(int i = 0;i<guestVote.size();i++) {
					RatedContent r = guestVote.elementAt(i);
					Integer rating = ratings.get(r);
					//System.out.println("Guest " + g.id + " vote : " + r.getName() + " is " + i + " (" + r.getRating()+")");
					if(rating!=null) {
						//System.out.println("Entry in common");
						//System.out.println(guestVote.size());
						//rating+=(SmartPartySimulation.NUMGUESTS*10-i);
						rating+=r.getRating();
					}
					else rating = new Integer((int) r.getRating());
					//else rating = new Integer(SmartPartySimulation.NUMGUESTS*10-i);
					ratings.put(r,rating);
				}
				if(SmartPartySimulation.PROXYINGON==1) {
					proxyVote = g.getProxyVotes(communalPrefs);
					for(int i = 0;i<proxyVote.size();i++) {
						RatedContent r = proxyVote.elementAt(i);
						Integer rating = ratings.get(r);
						//System.out.println("Proxy vote : " + r.getName() + " is " + i + " (" + r.getRating()+")");
						if(rating!=null) {
							rating+=r.getRating();
						}
						else rating = new Integer((int) r.getRating());
						ratings.put(r,rating);
						}

					}
			} else {
					//System.out.println("Discounting inactive guest");
			}
		}
		
		for(RatedContent rc : ratings.keySet()) {
			MediaMetaData mmd = pool.getContentDescriptor(rc.getName());
			newVotes.add(new RatedContent(mmd.getFilename(),ratings.get(rc)));
		}

		//Analyze votes
		double maxscore = 10000;
		int count = 0;
		for(int i = 0; i<newVotes.size();i++) {
			double rating = newVotes.elementAt(i).getRating();
			//System.out.println(i+","+rating);
			if(rating<maxscore) { 
				if(maxscore!=10000) {
					//System.out.println(count + " entries at " + maxscore);
				}
				//System.out.println("Reseting maxscore to " + rating);
				maxscore = rating; 
				count = 1; 
				}
			else count ++;
		}
		//if(prune) newVotes.remove(communalPrefs.size()-1); //prune last element
		if(prune) {
			
			int halfsize = newVotes.size()/2;
			//System.out.println("half size is " + halfsize);
			while(newVotes.size() > halfsize) 
				newVotes.remove(halfsize);
			
		}
		
		return newVotes;
	}
	
	
	public MediaMetaData pickSong() {
		/*
		 * Vote if we're in that mode, otherwise just update the preference vector
		 * 
		 */
		if(SmartPartySimulation.PARTYMODE == SmartPartySimulation.VOTEMODE) 
			updateCommunalPrefsVote(SmartPartySimulation.NUMVOTES);
		else updateCommunalPrefs();
		
		if(communalPrefs.size()==0) {
			//System.out.println("No prefs here, can't pick a song");
			return null;
		}
	
		
			RatedContent rc = communalPrefs.elementAt(0);
			//System.out.println("Picked song  " + rc);
			return pool.getContentDescriptor(rc.getName()); 
	}
	
	public boolean isMediaAvailable(MediaMetaData song) {
		if(song==null ) return true; //null is always available
		int active = 0;
		//System.err.print(",looking for " + song);
		for(int i = 0; i<guests.length;i++) {
			if(guests[i].isActive()) active++;
			//if(guests[i].songs.contains(song)) {
				//System.err.print(",possessed by guest " + i);
			//}
			if(guests[i].isActive() && guests[i].songs.contains(song) && guests[i].getPower()>0) return true;
		}
		//System.err.print(",active: " + active);
		
		//Should we count # of songs tried that were unavailable?
		
		//System.err.println(song + " is unavailable");
		return false;
	}
	
	public void playSong(MediaMetaData song) {
		double ratingSum = 0;
		int currentGuest = -1;
		double currentMinPow = 1000000;
		if(song == null) return;
		//iterate through guests and find song
		synchronized(guests) {
			/*
		for(int i = 0; i<guests.length;i++) {
			if(guests[i].isActive() && guests[i].songs.contains(song) && guests[i].getPower()>0) {
				if(guests[i].getPower()<currentMinPow) {
					currentMinPow = guests[i].getPower();
					currentGuest = i;
				}
			}
		}
		if(currentGuest>=0) guests[currentGuest].stayAwakeForSong();
		*/
		//iterate through guests and update preferences, record happiness along the way
		for(int i = 0; i<guests.length;i++) {
			RatedContent rc = guests[i].getRatedContent(song);
			
			if(rc!=null) {
				//System.out.println("Guest " + i + " receives sat of : " + rc.getRating());
				ratingSum += rc.getRating();// > 0 ? 1 : (rc.getRating() == 0 ? 0 : -1);
				
			}
			guests[i].heardSong(song);
			}
		}
		//System.err.print(",rating="+ratingSum+",");
		//printPowerInfo();
	}

	/*
	 * Song is unavailable for some reason, reduce preference for this song.
	 */
	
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


	public Statistics getRatingInfo(int guest) {
		Statistics stats = new Statistics();
		double totalRating = 0;
		double currRating = 0;
			currRating = guests[guest].getTotalRating();
			totalRating+= currRating;
			stats.add(currRating);
		
		return stats;
	}
	
	public Statistics getRatingInfo() {
		Statistics stats = new Statistics();
		double totalRating = 0;
		double currRating = 0;
		for(int i = 0; i<guests.length;i++) {
			currRating = guests[i].getTotalRating();
			//System.out.println("Guest " + i + " rates party " + currRating);
			totalRating+= currRating;
			stats.add(currRating);
		}		
		return stats;
	}
	
	public void printRatingInfo() {
		Statistics stats = getRatingInfo();
		try {
		System.out.println("Average rating: " + stats.average() + " stdev: " + stats.stdev());// + " total: " + totalRating);
		} catch (StatisticsException se) {}
	}
	
	
	public Statistics getAvailabilityInfo() {
		return availStats;
		
	}
	public boolean stillActive() {
		return true;
	}
	
	public void run() {
		
	}
	
	public void runOneIter() {
			
			if(songCount == 0) songCount = pool.mediaCount.keySet().size();
			synchronized(guests) {
				if(++currRound>=maxRounds) currRound=0;
					for(int i = 0; i<guests.length;i++) {
						if(rng.nextDouble()<SmartPartySimulation.DYNAMISM) { 
							guests[i].setActive(false);
						} else guests[i].setActive(true);
					}
					
					/*
					 * Coordination support
					 * 
					 * Iterate through inactive nodes*/
					for(int i = 0; i<guests.length;i++) {
						if(!guests[i].isActive) {
							int bestguest = 0;
							double bestguestscore = 0;
							boolean hasproxy = false;
							Vector<Integer> ignorelist = new Vector<Integer>();
							/* Each inactive node picks an active node to proxy for it. */
							do {
								for(int j = 0; j<guests.length;j++) {
									double tempscore;
									if(guests[j].isActive) {
										if(ignorelist.contains(new Integer(j))) continue;
										tempscore = guests[i].evaluateProxy(guests[j]);
										if(tempscore>bestguestscore) {
											bestguest = j;
											bestguestscore = tempscore;
										}
									}
									if(!hasproxy) ignorelist.add(bestguest);
								}
									/* The proxy takes a subset of the inactive node's prefs and 
									 * temporarily adds it to it's own.*/
									//System.out.println(guests[i].id + " requesting proxy from " + guests[bestguest].id + " with score " + bestguestscore);
									hasproxy = guests[bestguest].requestProxy(guests[i]);
								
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
		
		
	}
}
