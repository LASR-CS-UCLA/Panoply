package panoply.apps.smartparty.simulation;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Random;
import java.util.StringTokenizer;
import java.util.Vector;

import panoply.apps.smartparty.RatedContent;
import panoply.apps.smartparty.UserPair;
import panoply.utils.SortedVector;

/**
 * Profile containing the preferences of some Last.FM user.<br><br>
 * Not to be confused with a {@link Guest} at the simulated party.
 *
 */
public class GuestProfile {
	SortedVector<SimRatedContent> sortedContentVec;
	Vector<SimRatedContent> contentVec;
	SortedVector<RatedContent> sortedArtistVec;
	
	/**
	 * If this is a profile for a party simulation, load predicted ratings.
	 * Otherwise, this is a profile to be used to generate predicted ratings and we
	 * should not try to load them.
	 */
	boolean isPartyProfile = true;
	
	/**
	 * Stores predicted ratings for this profile loaded from the file username.predicted-ratings.
	 * These ratings are generally more accurate, and only used to determine satisfaction after hearing
	 * a song, but not used for voting and song selection. The idea is that if this guest heard a song that
	 * they had no rating for, they may still get some satisfaction. These ratings are precalculated from a
	 * large pool of guests. Not to be confused with {@link #partyPredictions}.
	 */
	Hashtable<String, Double> precalculatedPredictions = new Hashtable<String,Double>();
	Vector<RatedContent> artistVec;
	UserBasedCollaborativeFilter myCf;
	Hashtable<String,Double> titles;
	Hashtable<String,Double> playcounts = new Hashtable<String,Double>();
	Hashtable<String,Double> artistPlaycounts = new Hashtable<String,Double>();
	
	/**
	 * Table of the ratings this user has for songs. Data is stored in (song, rating) pairs.
	 */
	Hashtable<String,Double> myratings = new Hashtable<String,Double>();
	
	/**
	 * Stores the correlation coefficients between this user and all other users.
	 * Data is in (username, correlation coefficient) pairs, and is calculated by
	 * {@link #pearsonCorrelationTo(GuestProfile)}.
	 */
	Hashtable<String,BigDecimal> pearsonCorrelationCoefficients = new Hashtable<String, BigDecimal>();
	
	/**
	 * Stores the correlation coefficients between this user and this user's neighbors.
	 * Data is in (username, correlation coefficient) pairs, and is calculated by
	 * {@link #findBestNeighbors(int)}.
	 */
	Hashtable<String,BigDecimal> neighbors = new Hashtable<String, BigDecimal>();
	
	/**
	 * Stores predicted ratings calculated from the pool of guests present at the party. These ratings are less
	 * accurate, but feasibly could somehow be calculated during an actual Smart Party to aid in song selection. 
	 * These ratings are used to select songs. Once a song is heard, this raitng may be overridden by a rating 
	 * in {@link #precalculatedPredictions}, which is more accurate but impossible to know before hearing the song.
	 */
	Hashtable<String,Double> partyPredictions = new Hashtable<String, Double>();
	
	/**
	 * Mean rating for all songs that this guest has rated.
	 */
	BigDecimal myratingMean;
	
	/**
	 * Song to withhold from this profile and compute a prediction for.
	 * Used to test the accuracy of the {@link UserBasedCollaborativeFilter} class.
	 * @see UserBasedCollaborativeFilter#main(String[])
	 * 
	 */
	String withholdSong = null;
	
	/**
	 * The guest's user name. This name tells us where the user's preference data is located, since the filename will
	 * be name.trackinfo-norm and predicted ratings will be in name.predicted-ratings.
	 */
	String name;
	
	public boolean inuse = false;
	
	/**
	 * Base for exponential song ratings.<br><br>
	 * Songs are placed into five buckets, and ratings for songs in bucket k are 2^k.
	 */
	public static int RATINGBASE = 2;
	public int fives = 0;
	public int fours = 0;
	public int threes = 0;
	public int twos = 0;
	public int ones = 0;
	
	
	/**
	 * Constructor used when using netflix ratings.
	 * @param customerId
	 */
	public GuestProfile(Integer customerId){
		contentVec = new Vector<SimRatedContent>();
		artistVec = new Vector<RatedContent>();
		sortedContentVec = new SortedVector<SimRatedContent>();
		sortedArtistVec = new SortedVector<RatedContent>();
		titles = new Hashtable<String,Double>();
		name = customerId.toString();
	}
	
	
	/**
	 * Create a new GuestProfile from another GuestProfile. References to read only fields are shared. 
	 * fields are recreated. 
	 */
	public GuestProfile(GuestProfile other){
		this.artistPlaycounts = other.artistPlaycounts;
		this.artistVec = other.artistVec;
		this.contentVec = other.contentVec;
		this.fives = other.fives;
		this.inuse = false;
		this.isPartyProfile = other.isPartyProfile;
		this.myratings = other.myratings;
		this.myratingMean = other.myratingMean;
		this.name = other.name;
		this.neighbors = new Hashtable<String, BigDecimal>();
		this.ones = other.ones;
		this.partyPredictions = new Hashtable<String, Double>();
		this.pearsonCorrelationCoefficients = new Hashtable<String,BigDecimal>();
		this.playcounts = other.playcounts;
		this.precalculatedPredictions = other.precalculatedPredictions;
		this.sortedArtistVec = other.sortedArtistVec;
		this.sortedContentVec = other.sortedContentVec;
		this.threes = other.threes;
		this.twos = other.twos;
	}
	
	/**
	 * Create a new GuestProfile from Last.FM data.
	 * @param guestName Name of the user to load preferences for.
	 * @param isPartyProfile True if this is a profile loaded by {@link GuestPool}. False if this is a profile loaded by {@link UserBasedCollaborativeFilter}.
	 */
	public GuestProfile(String guestName, boolean isPartyProfile) { 
		this.isPartyProfile = isPartyProfile;
		
		FileInputStream fis = null;
		contentVec = new Vector<SimRatedContent>();
		artistVec = new Vector<RatedContent>();
		sortedContentVec = new SortedVector<SimRatedContent>();
		sortedArtistVec = new SortedVector<RatedContent>();
		titles = new Hashtable<String,Double>();
		name = guestName;
		
		int maxPref =0, minPref = 0; 
		try {
			fis = new FileInputStream(guestName+".trackinfo-norm");
		} catch (FileNotFoundException fnfe ) {
			fnfe.printStackTrace();
			return;
		}
		BufferedReader br = new BufferedReader(new InputStreamReader(fis));
		try {
			while(br.ready()) {
				StringTokenizer st = new StringTokenizer(br.readLine(),"^");
				if(st.countTokens()!=3) { 
					//System.err.println("Error! Line has " + st.countTokens() + " tokens");
					continue;
				}
				String artist = st.nextToken();
				String title = st.nextToken();
				String playCount = st.nextToken();
				int count = 0; 
				try {
				if(playCount.trim().equals("once")) count = 1;
				else count = Integer.parseInt(playCount.trim().substring(0,playCount.trim().length()-6));
				} catch (NumberFormatException nfe) { continue; }
				 catch (StringIndexOutOfBoundsException so) {
					 so.printStackTrace();
					 System.err.println(guestName + ","+artist+","+title+","+ playCount);
				 }
				if(count>maxPref) maxPref = count;
				if(count<minPref) minPref = count;
				SimRatedContent rc = new SimRatedContent(artist.trim()+"^"+title.trim(),count);
				RatedContent arc = new RatedContent(artist.trim(),count);
				playcounts.put(artist.trim()+"^"+title.trim(),Double.valueOf(count));
				//RatedContent rc = new RatedContent(artist.trim(),count);
				
				contentVec.add(rc);
				artistVec.add(arc);
			}

			if(maxPref<=10) { 
				//System.out.println("         Skipping user--too few plays");
				return;
			}
			
			
			double bucket = Math.ceil((maxPref-minPref)/6.0);
			//System.out.println("Bucket size is " + bucket);
			//Vector<SimRatedContent> newContentVec = new Vector<SimRatedContent>(contentVec);

			while(contentVec.size()>0) {
				SimRatedContent rc = contentVec.elementAt(0);
				double rate = rc.getRating();
				contentVec.remove(0);
				int num = 1;
				while(contentVec.contains(rc)) {
					int idx = contentVec.indexOf(rc);
					SimRatedContent rc2 = contentVec.get(idx);
					contentVec.remove(idx);
					num++;
					rate += rc2.getRating();
				}	
				
				
				for(int i = 1;i<6;i++) {
					if((Math.round(rate/num))>(maxPref-(i*bucket))) {
						if(5-(i-1) == 5) fives++;
						if(5-(i-1) == 4) fours++;
						if(5-(i-1) == 3) threes++;
						if(5-(i-1) == 2) twos++;
						if(5-(i-1) == 1) ones++;
						
						sortedContentVec.add(new SimRatedContent(rc.getName(),Math.pow(RATINGBASE,5-(i-1))));
						titles.put(rc.getName(),new Double(Math.round(rate/num)));
						//System.err.println(Math.pow(RATINGBASE,5-(i-1)));
						//System.out.println(rc.getName() + "--" + (5-(i-1)));
						break;
					}
						
				}
			}
			
			while(artistVec.size()>0) {
				RatedContent rc = artistVec.elementAt(0);
				double rate = rc.getRating();
				artistVec.remove(0);
				int num = 1;
				while(artistVec.contains(rc)) {
					int idx = artistVec.indexOf(rc);
					RatedContent rc2 = artistVec.get(idx);
					artistVec.remove(idx);
					num++;
					/*if(rate>rc2.getRating())
						rate = rc2.getRating();*/
					rate += rc2.getRating();
				}	
				
				
				for(int i = 1;i<6;i++) {
					//if((Math.round(rate))>(maxPref-(i*bucket))) {
					if((Math.round(rate/num))>(maxPref-(i*bucket))) {
						//System.out.println(rc.getName() + "," + (5-(i-1)));
						sortedArtistVec.add(new RatedContent(rc.getName(),Math.pow(RATINGBASE,5-(i-1))));
						//System.out.println("rating for " + rc.getName() + " is " + Math.pow(RATINGBASE,5-(i-1)));
						//titles.put(rc.getName(),new Double(Math.round(rate/num)));
						//System.out.println(rc.getName() + "--" + (5-(i-1)));
						break;
					}
						
				}
			}
			
			//System.out.println("Guest artist range is " + sortedArtistVec.elementAt(0).getRating() + " to " + sortedArtistVec.elementAt(sortedArtistVec.size()-1).getRating());
			
			if(sortedContentVec.size()<25) {
				titles.clear();
				sortedContentVec.clear();
				//System.out.print("--skipping, too few rated songs");
			}
			//System.out.print("--" + sortedContentVec.size());
			
			//System.out.println("   User has " + sortedContentVec.size() + " songs in pref vector");
		} catch (IOException ie) {ie.printStackTrace();}
		
		Vector<Double> ratings = new Vector<Double>();
		for (SimRatedContent src : sortedContentVec){
			double rating = src.getRating();
			myratings.put(src.getName(), rating);
			ratings.add(rating);
		}
		myratingMean = UserBasedCollaborativeFilter.mean(ratings); 
		
		if (SmartPartySimulation.usePrecalculatedPredictionsForSatisfaction && isPartyProfile){
			try {
				fis = new FileInputStream(guestName+".predicted-ratings");
			} catch (FileNotFoundException fnfe ){
				System.out.println("Predicted ratings not found, precalculating predicted ratings using all Last.FM\ndata. This will take a few minutes but only needs to be done once...");
				new UserBasedCollaborativeFilter(true);
				System.out.println("Done precalculating ratings.");
				
				// attempt to open predicted-ratings again.
				try {
					fis = new FileInputStream(guestName+".predicted-ratings");
				} catch (FileNotFoundException anotherFnfe) { return; }
				return;
			}
			br = new BufferedReader(new InputStreamReader(fis));
			try {
				while(br.ready()) {
					StringTokenizer st = new StringTokenizer(br.readLine(),"^");
					if(st.countTokens()!=3) { 
						//System.err.println("Error! Line has " + st.countTokens() + " tokens");
						continue;
					}
					String artist = st.nextToken().trim();
					String title = st.nextToken().trim();
					String ratingstring = st.nextToken().trim();

					Double rating = Double.valueOf(ratingstring);

					precalculatedPredictions.put(artist+"^"+title, rating);
				}
			} catch (IOException ioe) { ioe.printStackTrace(); }
		}
	}
	
	public GuestProfile() {
		Random rng = new Random();
		name = "GuestProfile" + rng.nextDouble();
	}
	
	@Override
	public int hashCode() {
		return name.hashCode();
	}
	public void setArtistVec(SortedVector<RatedContent> rc) {
		sortedArtistVec = rc;
	}
	
	public void setContentVec(SortedVector<SimRatedContent> rc) {
		sortedContentVec = rc;
	}
	
	int calculateOverlap(GuestProfile target) {
		int overlap = 0;
		for(String title : titles.keySet()) {
			if(target.titles.containsKey(title)) 
				overlap++;
		}
		return overlap;
	}
		public static void main(String args[]) throws Exception {
			FileInputStream fis = new FileInputStream(args[0]);
			BufferedReader br = new BufferedReader(new InputStreamReader(fis));
			ArrayList guestList = new ArrayList();
			SortedVector<UserPair> upVec = new SortedVector<UserPair>();
			
			while(br.ready()) {
				String user = br.readLine().trim();
				//System.out.print("\nProcessing " + user);
				GuestProfile gn = new GuestProfile(user, false);
				if(gn.sortedContentVec.size()>200)
					guestList.add(gn);
			}
			for(int i = 0; i<guestList.size();i++) {
				GuestProfile g = (GuestProfile) guestList.get(i);
				for(int j = 0 ; j<guestList.size();j++) {
					if(i==j) continue;
					GuestProfile g2 =(GuestProfile) guestList.get(j);
					UserPair up = new UserPair(g.name,g2.name,0);
					if(!upVec.contains(up)) {
						int overlap = g.calculateOverlap(g2);
						if(overlap>0) {
							//System.out.println(g.name + " overlap with " + g2.name + " is " + overlap);
							up.setOverlap(overlap);
						}
						upVec.add(up);
					}
				
				}
			}
			
			//System.out.println();
			//Calculate total connectedness of each guest to rest of guests
			
			Hashtable<String,Integer> userTable = new Hashtable<String,Integer>();
			SortedVector<SimRatedContent> userVec = new SortedVector<SimRatedContent>(); 
			for(UserPair up : upVec) {
				//System.out.println(up.getUserName1()+","+up.getUserName2());
				Integer userScore = userTable.get(up.getUserName1());
				if(userScore==null) {
					userTable.put(up.getUserName1(),new Integer(up.getUserScore()));
				} else userTable.put(up.getUserName1(),userScore+up.getUserScore());
				
				userScore = userTable.get(up.getUserName2());
				if(userScore==null) {
					userTable.put(up.getUserName2(),new Integer(up.getUserScore()));
				} else userTable.put(up.getUserName2(),userScore+up.getUserScore());
				//System.out.println(up.getUserName1() +","+up.getUserName2()+","+up.getUserScore());
			}
			
			for(String user : userTable.keySet()) {
				userVec.add(new SimRatedContent(user,userTable.get(user)));
			}
			
			for(SimRatedContent rc : userVec) {
				System.out.println(rc);
			}
		
		}
		
		/**
		 * Calculates the Pearson correlation coefficient between this {@link GuestProfile} and another.
		 * Also, stores the result in {@link #pearsonCorrelationCoefficients} in both guests.
		 * @param other The {@link GuestProfile} to compare this profile to.
		 * @return the Pearson correlation coefficient, or similarity, between the two profiles.
		 */
		Double pearsonCorrelationTo(GuestProfile other){
			if (pearsonCorrelationCoefficients.containsKey(other.name))
				return pearsonCorrelationCoefficients.get(other.name).doubleValue();
			
			Vector<Double> myRatings = new Vector<Double>();
			Vector<Double> otherRatings = new Vector<Double>();
					
			int numItemsInCommon = 0;
			
			for (String song : playcounts.keySet()){
				if (song.equals(withholdSong)) continue; // skip the song we're withholding if we're testing our accuracy.
				
				if (other.playcounts.containsKey(song)){
					numItemsInCommon++;
					myRatings.add(playcounts.get(song));
					otherRatings.add(other.playcounts.get(song));
				}
			}
			
			if (numItemsInCommon < 2)
				// cant get a good correlation since stdev = 0
				return null;
			
			BigDecimal pccbd = BigDecimal.ZERO;
			
			pccbd = UserBasedCollaborativeFilter.pearsonCorrelationCoefficient(myRatings, otherRatings);
			
			if (pccbd == null)
				return null;
			
			if (myCf.SIGNIFICANCEWEIGHTING){
				
				if (numItemsInCommon < myCf.SIGNIFICANTNUMBEROFSONGS){
					pccbd = pccbd.multiply((new BigDecimal(numItemsInCommon)).divide(new BigDecimal(myCf.SIGNIFICANTNUMBEROFSONGS), UserBasedCollaborativeFilter.mc));
				}
			}
			
			Double pcc = new Double(pccbd.doubleValue());
			
			pearsonCorrelationCoefficients.put(other.name, pccbd);
			other.pearsonCorrelationCoefficients.put(name, pccbd);

			return pcc;
		}
		
		/**
		 * search through our {@link #pearsonCorrelationCoefficients} 
		 * and find the most similar users. Store these users and their correlation coefficients in {@link #neighbors}.
		 * @param n the number of neighbors to find. Usually this is {@link UserBasedCollaborativeFilter#NUMBEROFNEIGHBORS}
		 */
		void findBestNeighbors(int n){
			neighbors = new Hashtable<String, BigDecimal>();
			for (String name : pearsonCorrelationCoefficients.keySet()){
				BigDecimal pcc = pearsonCorrelationCoefficients.get(name);
				
				if (pcc.compareTo(new BigDecimal(myCf.CORRELATIONTHRESHOLD)) <= 0)
					continue;
				
				if (n == 0 || neighbors.size() < n){
					neighbors.put(name, pcc);
					continue;
				}
				
				String replaceName = null;
				BigDecimal replacepcc = null;
				for (String rn : neighbors.keySet()){
					BigDecimal rnpcc = neighbors.get(rn);
					if (replaceName == null){
						replaceName = rn;
						replacepcc = rnpcc; 
					}
					
					if (rnpcc.compareTo(replacepcc) < 0){
						replaceName = rn;
						replacepcc = rnpcc;
					}
				}
				
				if (pcc.compareTo(replacepcc) > 0){
					neighbors.remove(replaceName);
					neighbors.put(name, pcc);
				}
			}
			
			//System.out.println("findBestNeighbors: " + this.name + " has " + neighbors.size() + " neighbors");
		}
		
		/**
		 * prints all of the correlation coefficients computed and stored in {@link #pearsonCorrelationCoefficients} for this profile, sorted.
		 */
		void printSortedPCC(){
			System.out.println("printSortedPCC: begin.");
			SortedVector<Double> sortedPCCs = new SortedVector<Double>();
			
			for (String name : pearsonCorrelationCoefficients.keySet()){
				sortedPCCs.add(pearsonCorrelationCoefficients.get(name).doubleValue());
			}
			System.out.print("printSortedPCC: name:" + name + ", pccs: " + sortedPCCs.toString());
			System.out.println("printSortedPCC: done.");
		}
		
		/**
		 * using the neighborhood computed by {@link #findBestNeighbors(int)} and stored in {@link #neighbors},
		 * compute predicted ratings for songs. Store these song titles and ratings in {@link #partyPredictions}.
		 */
		void fillInPredictedRatings(){
			//System.err.println("Guest " + name + " has " + neighbors.size() + " neighbors.");
			for (String user : neighbors.keySet()){
				if (myCf == null)
					System.out.println("GuestProfile.fillInPredictedRatings: myCf is null");
				GuestProfile gp = myCf.getProfile(user);
				
				//System.err.println("Neighbor " + gp.name + " has " + gp.myratings.size() + " ratings.");
				
				for(String song: gp.myratings.keySet()){
					if (myratings.containsKey(song)) continue;
					if (partyPredictions.containsKey(song)) continue;
					
					Double prediction = getPrediction(song);
					
					//System.out.println(prediction + " ^ " + song);
					
					if (prediction != null)
						partyPredictions.put(song, prediction);
				}
			}
		}
		
		/**
		 * This is used to test the accuracy of the predictions we make against known values.
		 * @param song Some song that this user has rated.
		 * @return The absolute value of the difference between the predicted rating and the actual rating. Null if we could not make a prediction or we haven't rated the song.
		 */
		Double getErrorInSongPrediction(String song){
			Double actualRating = myratings.get(song);
			
			if (actualRating == null)
				return null;
			
			// signal that this song is to be withheld in computing similarities
			withholdSong = song;
			
			// clear out our list of similarities and compute new ones now that ew're withholding this song.
			pearsonCorrelationCoefficients = new Hashtable<String, BigDecimal>();
			
			for (GuestProfile gp : myCf.allGuestList){
				if (gp.name == this.name) continue;	// we dont want to have ourself as a neighbor... that defeats the whole point of this exercise.
				pearsonCorrelationTo(gp);
			}
			
			findBestNeighbors(myCf.NUMBEROFNEIGHBORS);
			
			Double predictedRating = getPrediction(song);
			
			withholdSong = null;
			
			if (predictedRating == null)
				return null;
			
			Double error = Math.abs(predictedRating - actualRating);
			
			return error;
		}
		
		/**
		 * For some song, compute it's predicted rating using the ratings of our {@link #neighbors}.
		 * 
		 * @param song Song to predict a rating for.
		 * @return the predicted rating for this song
		 * 
		 * @see UserBasedCollaborativeFilter
		 */
		Double getPrediction(String song){
			BigDecimal numerator = BigDecimal.ZERO;
			
			BigDecimal denominator = BigDecimal.ZERO;
			
			int numhits = 0; 
			
			for (String u: neighbors.keySet()){
				BigDecimal wau = neighbors.get(u);
				Double ruid = myCf.getRating(u,song);
				BigDecimal rui = null;
				if (ruid == null) 
					continue;
				else
					rui = new BigDecimal(ruid);
				
				numhits++;
				
				BigDecimal rumean = myCf.getMeanRating(u);
				
				numerator = numerator.add(rui.subtract(rumean).multiply(wau));
				denominator = denominator.add(wau);
			}
			
			if (numhits < myCf.NEIGHBORHITSREQUIRED){
				//System.err.println("Too few neighbors have song: " + song);
				return null; //too few neighbors have song.
			}
			
			if (denominator.compareTo(BigDecimal.ZERO) == 0)
				return null;
			
			BigDecimal prediction = myratingMean.add(numerator.divide(denominator, UserBasedCollaborativeFilter.mc));
			
			if (myCf.shrinkPredictionsToMean){
				// shrink our prediction toward our mean rating based on the number of hits.
				BigDecimal beta = BigDecimal.valueOf(myCf.predictionShrinkageCoefficient);
				BigDecimal n = BigDecimal.valueOf(numhits);
				prediction = prediction.multiply(n).add(beta.multiply(myratingMean)).divide(n.add(beta), UserBasedCollaborativeFilter.mc);
			}
			
			double ret = prediction.doubleValue();
					
			if (ret > 32)
				ret = 32;
			if (ret < 0)
				ret = 0;
			
			return ret;
		}

		/**
		 * clears certain fields so that collaborative filtering can be run using this profile in a different group of guests.
		 * clears {@link #neighbors}, {@link #pearsonCorrelationCoefficients}, and {@link #partyPredictions}.
		 */
		public void reInitializeCFFields(){
			neighbors = new Hashtable<String, BigDecimal>();
			pearsonCorrelationCoefficients = new Hashtable<String, BigDecimal>();
			partyPredictions = new Hashtable<String, Double>();
		}
		
		
		/**
		 * Add a rating to this profile. Does not compute artist mean rating if used for music.
		 * 
		 * @param title Title of media that was rated.
		 * @param rating Rating given to the media.
		 */
		public void addRating(String title, Integer rating){
			SimRatedContent src = new SimRatedContent(title, rating);
			RatedContent rc = new RatedContent(title, rating);
			sortedContentVec.add(src);
			contentVec.add(src);
			myratings.put(title, Double.valueOf(rating));
			
			if (SmartPartySimulation.useNetflixProfiles){
				sortedArtistVec.add(rc);
				artistVec.add(rc);
			}
		}
}