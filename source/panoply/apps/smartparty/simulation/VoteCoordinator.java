package panoply.apps.smartparty.simulation;

import java.util.Hashtable;
import java.util.Vector;
import panoply.utils.SortedVector;

public class VoteCoordinator extends Guest {
	Vector<Guest> guests = new Vector<Guest>();
	Vector<String> goals = new Vector<String>();
	Vector<String> newGoals = new Vector<String>();
	
	Guest coordinator = null;
	GuestPool pool = null;
	
	public VoteCoordinator(Guest g, GuestPool p) {
		super(-1,0,p);
		g.clearVCS();
		g.setVCS(this);
		g.setHasVCS(true);
		coordinator = g;
		currentRoom = g.currentRoom;
		pool = p;
		guests.add(g);
		double maxScore = g.prefArtistVector.elementAt(0).getRating();
		System.out.println("VCS - max score is " + maxScore);
		goals.add(g.prefArtistVector.elementAt(0).getName());
		System.out.println("VCS: Goal set for VCS is of size: " + goals.size());
		double threshold = g.getAttractThreshold();
/*		for( int i = 1; i< g.prefArtistVector.size(); i++) {
			if(g.prefArtistVector.elementAt(i).getRating()>=maxScore)
				goals.add(g.prefArtistVector.elementAt(i).getName());
		}*/
		
		System.out.println("VCS: Goal set for VCS is of size: " + goals.size());
		while(goals.size() < 20 && goals.size() != g.prefArtistVector.size()) { 
			for( int i = 1; i< g.prefArtistVector.size(); i++) {
				//if(g.prefArtistVector.elementAt(i).getRating()<maxScore && !goals.contains(g.prefArtistVector.elementAt(i).getName())) {
				//System.out.println("VCS: Goal set for VCS is of size: " + goals.size());
				if(!goals.contains(g.prefArtistVector.elementAt(i).getName())) {
					goals.add(g.prefArtistVector.elementAt(i).getName());
					break;
				}
			}	
		}
		System.out.println("VCS: Goal set for VCS is of size: " + goals.size());
		
		for(int j=0;j<goals.size();j++)
			System.out.println("Goals for VC : " + goals.elementAt(j));
	}
	
	public void add(Guest g) {
		if (coordinator == null)
			coordinator = g;
		if(g.hasVCS()) {
			g.clearVCS();
			g.setVCS(this);
			guests.add(g);
			g.setHasVCS(true);
		} else {
			g.clearVCS();
			g.setVCS(this);
			guests.add(g);
			g.setHasVCS(true);
		}
	}
	
	public void remove(Guest g) {
		if(coordinator == g){
			// commented out because removing coordinator may happen.
			// coordinator may switch rooms...in which case we promote a guest to a new coordinator
			// if no other guests in VCS, it will get removed during GuestPool.runOneIter()
			
			//System.err.println("Removing coordinator!");
			
			if (guests.size() > 1){
				// we need to find a new coordinator
				for (Guest aGuest : guests)
					if (aGuest.id != coordinator.id){
						coordinator = aGuest;
						break;
					}
			} else {
				// no one left in VCS...
				coordinator = null;
			}
		}
		if(guests.contains(g)) guests.remove(g);
	}
	
	public double calculateAttraction(Guest g) {
		double result = 0;
		for(int i = 0; i<goals.size();i++) {
			double ar;
			if (SmartPartySimulation.useNetflixProfiles || SmartPartySimulation.USETRACKGOALS)
				ar = g.getArtistRating(goals.elementAt(i));
			else
				ar = g.getArtistRating(goals.elementAt(i)+"^");
			//System.out.println("Guest " + g.id + "'s  rating for " + goals.elementAt(i) + " is " + ar);
			result+= ar;
		}
		//System.out.println(result + "," + goals.size());
		return result/goals.size();
	}
	
	public boolean proposeAlternateArtist(String artist, String artistToReplace, Guest proposer) {
		int messages = 0;
		int guestcount = guests.size();
		int preferOld = 0;
		int preferNew = 0;
		int dontCare = 0;
		boolean improved = false;
		if(!goals.contains(artistToReplace)) {
			System.out.println("VCS does not contain " +artistToReplace);
			return false;
		}
		if(goals.contains(artist)) {
			System.out.println("VCS already contains " +artist);
			return false;
		}
		coordinator.incrementMessageCount();
		messages++;
		//see if a minority prefer the artistToReplace
		boolean unplayedSongExistsNewArtist = false;
		boolean unplayedSongExistsOldArtist = false;
		for(int i = 0;i<guestcount;i++) {
			if(coordinator!=guests.elementAt(i) && proposer !=guests.elementAt(i)) {
				guests.elementAt(i).incrementMessageCount();
				messages++;
			}
			unplayedSongExistsNewArtist = unplayedSongExistsNewArtist ? unplayedSongExistsNewArtist : guests.elementAt(i).hasUnplayedSong(artist);
			unplayedSongExistsOldArtist = unplayedSongExistsOldArtist ? unplayedSongExistsOldArtist : guests.elementAt(i).hasUnplayedSong(artistToReplace);
			double ratingOld = guests.elementAt(i).getArtistRating(artistToReplace);
			double ratingNew = guests.elementAt(i).getArtistRating(artist);
			if(ratingOld > ratingNew) 
				preferOld++;
			if(ratingNew > ratingOld)
				preferNew++;
			if(ratingOld == ratingNew) 
				dontCare++;
			
			//coordinator.incrementMessageCount();
		}
		
		//preferOld += pool.getVCSScore(artistToReplace) > 0 ? 1: 0;
		//preferNew += pool.getVCSScore(artist) > 0 ? 1 : 0;
//		if(coordinator.getArtistRating(artistToReplace)>coordinator.getArtistRating(artist))
	//		preferOld++;
		
		//System.out.println("VCS:  guestcount is " + guestcount);
		//System.out.println("VCS: PreferOld: " + preferOld + ", needs " + (guestcount/2));
		//System.out.println("GC - proposing artist cost " + messages);
		//if(preferOld>=(guestcount/2)) return false;
		
		System.out.println("VCS : unplayedSongOld " + unplayedSongExistsOldArtist + " unplayedSongNew " + unplayedSongExistsNewArtist);
		System.out.println("VCS : preferOld " + preferOld + " preferNew " + preferNew);
		//if(!(preferNew>=3) && unplayedSongExistsOldArtist) return false; 
		boolean removed = false;
		if(unplayedSongExistsOldArtist) {
			if(preferOld>=preferNew) return false;
		} else {
			goals.remove(artistToReplace);
			
			//preferOld = 1; //artist is gone, reset preference
			improved = true;
		}
		
		if(unplayedSongExistsNewArtist) {
			//if(preferNew>preferOld) {// || preferNew==preferOld) {
				System.out.println("VCS" + id + "Removing " + artistToReplace + " and adding " + artist);
				if(goals.contains(artistToReplace)) goals.remove(artistToReplace);
				goals.add(artist);
				newGoals.add(artist);
				return true;
	//		} 
			
		}
	
		if(improved) {
			goals.add("PlaceHolder");
		}
		
		//System.out.println("VCS" + id + "Removing " + artistToReplace + " and adding " + artist);
		//goals.remove(artistToReplace);
		//goals.add(artist);
		//newGoals.add(artist);
		return improved;
		
	}
	
	public boolean canRemove(String artist) {
		return !newGoals.contains(artist);
	}
	
	public void resetNewGoals() {
		newGoals = new Vector<String>();
	}
	
	public boolean contains(String song) {
		String artist = song;
		if (!SmartPartySimulation.useNetflixProfiles && !SmartPartySimulation.USETRACKGOALS)
			artist = song.substring(0,song.indexOf('^'));
		//System.out.println("Checking " + artist + ": " + goals.contains(artist));
		if(goals.contains(artist)) return true;
		return false;
	}
	
	public void timeStep() {
		
	}
	
	public SortedVector<SimRatedContent> getTierCandidates(int numVotes) {
		SortedVector<SimRatedContent> votes = new SortedVector<SimRatedContent>(); //the candidate set
		Hashtable<SimRatedContent,Integer> ratings = new Hashtable<SimRatedContent,Integer>();
		for(Guest g : guests) {
			//Walk through guests
			boolean voted = false;
			if(g.isActive()) {
				
				//coordinator sends a message
				if(g!=coordinator) {
					coordinator.incrementMessageCount();
					g.incrementMessageCount();
				}
				//
				
				for(int i = 0; i<numVotes; i++) {
					SimRatedContent r = null;
					//g.prefVector = refreshSortedVector(g.prefVector);
					for(int j = 0; j<g.prefVector.size();j++) {
						r = g.prefVector.elementAt(j);
						System.out.println("Guest " + g.id + " considering " + r);
						if(contains(r.getName())) break;
					}
				
					if(!contains(r.getName()) || r.getRating()<=0) {
							// System.err.println("Guest " + g.id + " can't
							// find compatible song to suggest");
							r = null;
						}
					
					System.out.println("Guest " + g.id + " suggests " + r);
					if(r!=null) {
						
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
				
			if(voted && g!=coordinator) {
				//guest and coordinator exchange a message
				g.incrementMessageCount();
				coordinator.incrementMessageCount();
				//
			}
			}
		}
			
			for(SimRatedContent rc : ratings.keySet()) {
				System.out.println(rc.getName() + ":"+ratings.get(rc));
				//MediaMetaData mmd = pool.getContentDescriptor(rc.getName());
				votes.add(new SimRatedContent(rc.getName(),ratings.get(rc)));
			}
			return votes;
	}
	
	public SortedVector<SimRatedContent> getTierVotes(SortedVector<SimRatedContent> candidates, int numVotes) {
		SortedVector<SimRatedContent> votes = new SortedVector<SimRatedContent>();
		Hashtable<SimRatedContent,Integer> ratings = new Hashtable<SimRatedContent,Integer>();
		for(SimRatedContent rc : candidates)
			votes.add(rc);

		while(votes.size()>numVotes) {
			int lastsize = 0;
			boolean prune = false;
			while(votes.size()>numVotes) {
				if(votes.size() == lastsize) {
					prune = true;  
				} else {
					lastsize = votes.size();
					prune = false;
				}
				// System.out.println(communalPrefs.size() + " ");
				votes = SortedVector.refreshSortedVector(votes);
				votes = iterateVotes(prune,votes);
				}
					
			}
				
			return votes;
			}
	
	public SortedVector<SimRatedContent> iterateVotes(boolean prune, SortedVector<SimRatedContent> votes) {
		//double maxScore = communalPrefs.elementAt(0).getRating();
		// System.out.println("Max Score is : " + maxScore);
		
		SortedVector<SimRatedContent> newVotes = new SortedVector<SimRatedContent>();
		SortedVector<SimRatedContent> guestVote;
		SortedVector<SimRatedContent> proxyVote;
		Hashtable<SimRatedContent,Double> ratings = new Hashtable<SimRatedContent,Double>(); 	
		
		for( Guest g : guests) {
			boolean voted = false;
			if(g.isActive()) {
				
				//coordinator sends a message
				if(g!=coordinator) {
					coordinator.incrementMessageCount();
					g.incrementMessageCount();
				}
				//
				
				guestVote = g.getVotes(votes);
				if (g.maxRatingOnBallot > 2)
					System.out.println("MAXRATINGONBALLOT: " + "true" + " " + g.maxRatingOnBallot);
				else
					System.out.println("MAXRATINGONBALLOT: " + "false" + " " + g.maxRatingOnBallot);
				for(int i = 0;i<guestVote.size();i++) {
					SimRatedContent r = guestVote.elementAt(i);
					Double rating = ratings.get(r);
					System.out.println("Guest " + g.id + " vote : " + r.getName() + " is " + i + " (" + r.getRating()+")");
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
				/*
				if(SmartPartySimulation.PROXYINGON==1) {
					proxyVote = g.getProxyVotes(communalPrefs,guestVote);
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
					if(voted) locMessageCount++;
					}*/
			} else {
					// System.out.println("Discounting inactive guest");
			}
			if(voted) {
				//count the response packets
				if(g!=coordinator) {
					coordinator.incrementMessageCount();
					g.incrementMessageCount();
				}
			}
		}
		
		for(SimRatedContent rc : ratings.keySet()) {
			//MediaMetaData mmd = pool.getContentDescriptor(rc.getName());
			newVotes.add(new SimRatedContent(rc.getName(),ratings.get(rc)));
		}

		
		// prune bottom half of elements
		if(prune) {
			
			int halfsize = newVotes.size()/2;
			//int halfsize = newVotes.size()-1;
			// System.out.println("half size is " + halfsize);
			while(newVotes.size() > halfsize) 
				newVotes.remove(halfsize);
			
		}
		
		return newVotes;
	}

	public void reportSatisfaction(int sat) {
		// TODO Auto-generated method stub
		
	}

	public void improveBasedOnFeedback() {
		// TODO Auto-generated method stub
		
	}
	
}
