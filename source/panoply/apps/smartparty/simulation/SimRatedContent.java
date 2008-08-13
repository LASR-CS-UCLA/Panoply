package panoply.apps.smartparty.simulation;

import panoply.apps.smartparty.MediaMetaData;
import panoply.apps.smartparty.simulation.GuestProfile;

/*
 * class SimRatedContent
 * 
 * motivation: to provide way to handle repeated songs
 * 
 * rather than setting rating to a negative number,
 * rating is divided by 2*RATINGBASE for each time song is heard
 * 
 * tracks how many times a song has been heard.
 */

/**
 * Container for song info, rating, and associated decaying mechanism.
 * 
 * Rating is divided by {@link SmartPartySimulation#RATINGDECREMENT} * {@link GuestProfile#RATINGBASE} each time a song is heard.
 */
public class SimRatedContent implements Comparable<SimRatedContent> {
	
	/**
	 * Song name.
	 */
	String name;
	
	/**
	 * Associated metadata for this song.
	 */
	MediaMetaData content;
	
	/**
	 * Raw rating for this song (before decay based on number of plays).
	 */
	double rating;
	
	/**
	 * Number of times the guest has heard this song
	 */
	int numTimesHeard;
	
	/**
	 * Describes where song rating comes from. Uses constants {@link #PARTYCF}, {@link #MYPREFS}.
	 */
	int source = MYPREFS;
	
	/**
	 * This is a song that the guest has heard before. The rating for this song comes from play counts.
	 */
	static final int MYPREFS = 0;
	
	/**
	 * The rating for this song comes from applying collaborative filtering to the party guests.
	 * It is a predicted rating based on the prefs of other guests.
	 */
	static final int PARTYCF = 1;
	
	public SimRatedContent(String name, double rating){
		this.name = name;
		this.rating = rating;
		this.numTimesHeard = 0;
	}
	
	public SimRatedContent(MediaMetaData media, double rating){
		this.name = media.getFilename();
		this.content = media;
		this.rating = rating;
	}
	
	// used for sorting to ensure that heard songs are
	// at the end of the SortedVector.
	public double getCompareRating(){
		double compRating = getRating();
		
		//sort by rating, but if we've heard the song already,
		//return a negative value so that it goes to the end of the list.
		
		//by subtracting 2*RATINGBASE^5 we ensure that heard songs are in same rating order.
		if (hasBeenHeard())
			compRating -= 2*Math.pow(GuestProfile.RATINGBASE, 5);
		return compRating;
	}
	
	public int compareTo(SimRatedContent other) {
		if((getCompareRating()) < (other.getCompareRating())) return -1;
		if((getCompareRating()) == (other.getCompareRating())) return 0;
		return 1;
	}
	
	public String toString() {
		return name + ";" + getRating();
	}
	
	@Override
	public int hashCode() {
		return name.hashCode();
	}
	
	@Override 
	public boolean equals(Object rc) {
		
		if(this.name.equals(((SimRatedContent) rc).name)) return true;
		else return false;
	}
	
	public double getPureRating() {
		return rating;
	}

	public void setRating(double val) {
		rating =  val;
	}

	public String getName() {
		return name;
	}
	
	public void heardSong() {
		numTimesHeard++;
	}
	
	public boolean hasBeenHeard(){
		if (numTimesHeard == 0)
			return false;
		else
			return true;
	}
	
	public void resetHasBeenHeard(){
		numTimesHeard=0;
	}
	
	public int getNumTimesHeard(){
		return numTimesHeard;
	}
	
	public double getRating(){
		if (numTimesHeard == 0)
			return rating;
		else {
			// we want to divide by (RATINGDECREMENT * RATINGBASE) for each repeat.
			double divisor = Math.pow(SmartPartySimulation.RATINGDECREMENT * GuestProfile.RATINGBASE, numTimesHeard);
			return rating / divisor;
		}
	}
	
	
	public void setSource(int s){
		source = s;
	}
	
	public int getSource(){
		return source;
	}
	
	public boolean isCFRecommendation(){
		return source == PARTYCF;
	}
}
