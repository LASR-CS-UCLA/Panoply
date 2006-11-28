package panoply.apps.smartparty.simulation;

import java.util.Vector;

public class VoteCoordinator extends Guest {
	Vector<Guest> guests = new Vector<Guest>();
	Vector<String> goals = new Vector<String>();
	Vector<String> newGoals = new Vector<String>();
	
	Guest coordinator = null;
	public VoteCoordinator(Guest g) {
		super(-1,0);
		g.clearVCS();
		g.setVCS(this);
		g.setHasVCS(true);
		coordinator = g;
		guests.add(g);
		double maxScore = g.prefArtistVector.elementAt(0).getRating();
		goals.add(g.prefArtistVector.elementAt(0).getName());
		double threshold = g.getAttractThreshold();
		for( int i = 1; i< g.prefArtistVector.size(); i++) {
			if(g.prefArtistVector.elementAt(i).getRating()>=maxScore)
				goals.add(g.prefArtistVector.elementAt(i).getName());
		}
		
				
		while(goals.size() < 5) { //was 7
			for( int i = 1; i< g.prefArtistVector.size(); i++) {
				if(g.prefArtistVector.elementAt(i).getRating()<maxScore && !goals.contains(g.prefArtistVector.elementAt(i).getName())) {
					goals.add(g.prefArtistVector.elementAt(i).getName());
					break;
				}
			}	
		}
		
		for(int j=0;j<goals.size();j++)
			System.out.println("Goals for VC : " + goals.elementAt(j));
	}
	
	public void add(Guest g) {
		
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
		if(coordinator == g) System.err.println("Removing coordinator!");
		if(guests.contains(g)) guests.remove(g);
	}
	
	public double calculateAttraction(Guest g) {
		double result = 0;
		for(int i = 0; i<goals.size();i++) {
			double ar = g.getArtistRating(goals.elementAt(i)+"^");
			System.out.println("Guest " + g.id + "'s  rating for " + goals.elementAt(i) + " is " + ar);
			result+= ar;
		}
		//System.out.println(result + "," + goals.size());
		return result/goals.size();
	}
	
	
	public boolean proposeAlternateArtist(String artist, String artistToReplace, Guest proposer) {
		int messages = 0;
		int guestcount = guests.size();
		int preferOld = 0;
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
		for(int i = 0;i<guestcount;i++) {
			if(coordinator!=guests.elementAt(i) && proposer !=guests.elementAt(i)) {
				guests.elementAt(i).incrementMessageCount();
				messages++;
			}
			if(guests.elementAt(i).getArtistRating(artistToReplace)>guests.elementAt(i).getArtistRating(artist)) 
				preferOld++;
			//coordinator.incrementMessageCount();
		}
		
//		if(coordinator.getArtistRating(artistToReplace)>coordinator.getArtistRating(artist))
	//		preferOld++;
		
		//System.out.println("VCS:  guestcount is " + guestcount);
		System.out.println("VCS: PreferOld: " + preferOld + ", needs " + (guestcount/2));
		//System.out.println("GC - proposing artist cost " + messages);
		if(preferOld>=(guestcount/2)) return false;
		System.out.println("VCS" + id + "Removing " + artistToReplace + " and adding " + artist);
		goals.remove(artistToReplace);
		goals.add(artist);
		newGoals.add(artist);
		return true;
		
	}
	
	public boolean canRemove(String artist) {
		return !newGoals.contains(artist);
	}
	
	public void resetNewGoals() {
		newGoals = new Vector<String>();
	}
	
	public boolean contains(String song) {
		String artist = song.substring(0,song.indexOf('^'));
		//System.out.println("Checking " + artist + ": " + goals.contains(artist));
		if(goals.contains(artist)) return true;
		return false;
	}

}
