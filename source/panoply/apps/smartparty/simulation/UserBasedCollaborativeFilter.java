package panoply.apps.smartparty.simulation;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.LinkedList;
import java.util.Random;
import java.util.Vector;

/**
 * Takes a list of users and uses similarities between user preferences to predict ratings for songs.
 * This user-based approach is designed to be used on last.FM data, since it has more tracks than users.
 * 
 * Based on ideas presented in the paper "An Algorithmic Framework for Performing Collaborative Filtering"
 * by Herlocker, Konstan, Borchers, Riedl, published 1999. 
 * @author jstoops
 *
 */
public class UserBasedCollaborativeFilter {
	
	/**
	 * If true, scale correlations between users based on the number of items they share. 
	 * Takes into account that high or perfect correlation between two users with 2 items
	 * in common is less significant than a lower correlation between users with 40 items 
	 * in common.
	 * 
	 * @see #SIGNIFICANTNUMBEROFSONGS
	 */
	public boolean SIGNIFICANCEWEIGHTING = true;
	
	/**
	 * how many neighbors a user should have.
	 * take the top NUMBEROFNEIGHBORS users with the highest correlations to some active user.
	 * this group then becomes the active user's neighborhood from which to make predictions.
	 */
	public int NUMBEROFNEIGHBORS = 30;

	/**
	 * the threshold above which more songs are not considered to significantly
	 * improve the ability of a user to reccomend songs for some active user.
	 * only used if SIGNIFICANCEWEIGHTING is enabled.
	 * 
	 * @see #SIGNIFICANCEWEIGHTING
	 */
	public int SIGNIFICANTNUMBEROFSONGS = 50;

	/**
	 * the threshold below which users will not be allowed to be neighbors.
	 * guarantees a minimum correlation for all users in the neighborhood of some active user.
	 */
	public double CORRELATIONTHRESHOLD = 0.1;
	
	/**
	 * the number of neighbors who must have ratings for a song before
	 * a recommendation can be calculated at all for the active user.
	 */
	public int NEIGHBORHITSREQUIRED = 2;
	
	/**
	 * if true, shrink the rating of songs with fewer neighbor ratings toward the user's mean rating.
	 * 
	 * @see #predictionShrinkageCoefficient
	 */
	public boolean shrinkPredictionsToMean = true;

	/**
	 * A value that affects the extent of shrinking toward a mean value.
	 * Higher value gives takes more neighbor support to overcome.
	 * 
	 * @see #shrinkPredictionsToMean
	 */
	public double predictionShrinkageCoefficient = 6;
	
	/**
	 * location of the last.fm profile data. 
	 * this directory should include the [username].trackinfo-norm files as well
	 * as the user lists to be used.
	 * 
	 * @see #userDb
	 */
	public static final String lastfmdir = "./";
	
	/**
	 * this is the filename of the list of users for whom to generate neighborhoods and predictions.
	 * Should be locataed in {@link #lastfmdir}
	 */
	public static String userDb = "users-top100p";
	
	/**
	 * this is the filename of the list of users to use to build neighborhoods.
	 * generally should include the users listed in {@link #userDb}. 
	 */
	public static String allUserDb = "allusers";
	
	/**
	 * a collection of {@link GuestProfile}s to create predictions for.
	 */
	ArrayList<GuestProfile> predictGuestList = null;
	
	/**
	 * The list of {@link GuestProfile}s to create neighborhoods from. 
	 * When running on the guests in a party, this list is the same as {@link #predictGuestList}.
	 */
	ArrayList<GuestProfile> allGuestList = null;
	
	/**
	 * Allows lookup of the location of a profile in {@link #predictGuestList} by name.
	 */
	Hashtable<String, Integer> allGuestTable = new Hashtable<String, Integer>();
	
	private int entriesInDb;	
	
	/**
	 * Determines rounding done in collaborative filtering calculations
	 */
	static RoundingMode roundMode = RoundingMode.valueOf(BigDecimal.ROUND_HALF_UP);
	
	/**
	 * Determines the precision of collaborative filtering calculations. 
	 * also, includes {@link #roundMode}.
	 */
	static MathContext mc = new MathContext(100, roundMode);
	
	/**
	 * Creates a {@link UserBasedCollaborativeFilter} object that will compute predicted ratings for
	 * the guests in the list passed as an argument. Used for computing predictions for the guests in a party.
	 * @param writeRatings If true, write out the *predicted-ratings files.
	 */
	public UserBasedCollaborativeFilter(boolean writeRatings){
		
		// require fewer neighborhood hits for a song to get more coverage for predictions made with all last.fm data.
		// we are working with a larger pool of potential neighbors, so the quality of our neighborhood
		// will be better than the neighborhoods built only from the guests in each party.
		NEIGHBORHITSREQUIRED = 1;
		
		loadGuests();
		
		setGuestsCollaborativeFilter();

		if (writeRatings){
			findSimilarities();

			System.out.println("Neighborhoods built, predicting ratings for each user based on the preferences\n" +
				"of guests in their neighborhood.");
			computePredictedRatings();
			System.out.println("Done. Writing predictions to *.predicted-ratings files.");

			writePredictedRatings();
		}
	}
	
	/**
	 * Creates a {@link UserBasedCollaborativeFilter} object that will compute predicted ratings for
	 * the guests in the list passed as an argument. Used for computing predictions for the guests in a party.
	 * @param guestList the pool of guests to use in calculating predictions, and for whom to calculate predictions.
	 */
	public UserBasedCollaborativeFilter(ArrayList<GuestProfile> guestList){
		this.predictGuestList = guestList;
		this.allGuestList = guestList;
		
		// build the guest table.
		for (int i = 0; i < guestList.size(); i++){
			GuestProfile gp = guestList.get(i);
			allGuestTable.put(gp.name, i);
		}
		
		reinitializeGuestCFFields();
		
		setGuestsCollaborativeFilter();
		
		findSimilarities();
		
		computePredictedRatings();
		
		/*
		// print the list of correlations calculated for each guest in the party.
		for (GuestProfile gp : guestList){
			gp.printSortedPCC();
		}
		*/
	}
	
	/**
	 * Clears the fields used for collaborative filtering calculations in the {@link GuestProfile}s
	 * listed in {@link #predictGuestList}. 
	 */
	public void reinitializeGuestCFFields(){
		for (GuestProfile gp : predictGuestList){
			gp.reInitializeCFFields();
		}
	}

	/**
	 * Calculates the standard deviation of a set of data.
	 * @param data the data set to use
	 * @return the standard deviation of the items in the dataset.
	 */
	static BigDecimal stDev(Vector<Double> data){
		BigDecimal mean = mean(data);
		int n = data.size();

		if (n == 0)
			return null;

		BigDecimal squaredSum = new BigDecimal(0);

		for (Double y : data){
			BigDecimal x = new BigDecimal(y);
			squaredSum = squaredSum.add(x.multiply(x));
		}

		BigDecimal stdev = new BigDecimal(Math.sqrt((squaredSum.divide(new BigDecimal(n), mc)).subtract((mean.multiply(mean))).doubleValue()));

		return stdev;
	}

	/**
	 * Calculates the mean value of a set of data
	 * @param data the dataset for which to calculate the mean
	 * @return the mean value of the dataset.
	 */
	static BigDecimal mean(Vector<Double> data){
		int n = data.size();

		if (n == 0)
			return null;

		BigDecimal sum = new BigDecimal(0);

		for (Double y : data){
			BigDecimal x = new BigDecimal(y);
			sum = sum.add(x);
		}

		BigDecimal mean = sum.divide(new BigDecimal(n), mc);

		return mean;
	}
	
	/**
	 * Given two preference vectors of equal length, calculate the Pearson Correlation Coefficient of these two vectors.
	 * This value is used to determine the similarity of the preferences of two users.
	 * Both vectors must be the same length and d1.elementAt(i) and d2.elementAt(i) must be ratings for the same song.<br>
	 * Specifically, pcc = (1 / n) * ( sum( (d1[i] - d1mean) * (d2[i] - d2mean)) / (stdev(d1) * stdev(d2)))<br>
	 * Correlation is undefined if stdev(d1) = 0 or stdev(d2) = 0. 
	 * @param d1 The preference vector of user 2.
	 * @param d2 The preference vector of user 2.
	 * @return the Pearson correlation coefficient for the two users (their similarity).
	 */
	static BigDecimal pearsonCorrelationCoefficient(Vector<Double> d1, Vector<Double> d2){
		if (d1.size() != d2.size()){
			System.err.println("ERROR: Utils.pearsonCorrelationCoefficient: Vectors are not equal size.");
			System.err.println("\t\t" + d1.toString() + "\n\t\t" + d2.toString());
			return null;
		}

		// return 0 if there are no items in common to examine.
		if (d1.size() == 0)
			return BigDecimal.ZERO;

		int n = d1.size();

		// mean value of the first vector
		BigDecimal d1m = mean(d1);
		
		// standard deviation of the first vector
		BigDecimal d1sd = stDev(d1);
		
		// mean of the second vector
		BigDecimal d2m = mean(d2);
		
		// standard deviation of the second vector
		BigDecimal d2sd = stDev(d2);
		
		// start with numerator = 0
		BigDecimal numerator = BigDecimal.ZERO;
		
		// denominator = d1sd * d2sd
		BigDecimal denominator = d1sd.multiply(d2sd);
		
		// if either standard deviation is 0, correlation is undefined. 
		if (denominator.compareTo(BigDecimal.ZERO) == 0)
			return null;

		// for each pair of ratings
		for (int i = 0; i < n; i++){
			// find the difference between each item's rating and the mean of the ratings

			// r1 = d1[i] - d1m
			BigDecimal r1 = (new BigDecimal(d1.elementAt(i))).subtract(d1m);
			
			// r2 = d2[i] - d2m
			BigDecimal r2 = (new BigDecimal(d2.elementAt(i))).subtract(d2m);

			// add the product of these differences to the numerator
			// numerator += r1 * r2
			numerator = numerator.add(r1.multiply(r2));
		}

		// bigN is the BigDecimal equivalent of n
		BigDecimal bigN = new BigDecimal(n);
		
		// oneOverN = 1 / n
		BigDecimal oneOverN = BigDecimal.ONE.divide(bigN, mc);

		// numerator / denominator
		BigDecimal numOverDen = numerator.divide(denominator, mc); 

		// pcc = (1 / n) * (numerator / denominator)
		// pcc = oneOverN * numOverDen 
		BigDecimal pcc = oneOverN.multiply(numOverDen);

		/*
		if (true){
			System.out.println("pearsonCorrelationCoefficient:");
			System.out.println("\td1m:" + d1m + " d1sd:" + d1sd + "\n\td2m:" + d2m + " d2sd:" + d2sd + "\n\tn:" + n);
			System.out.println("\tnumerator:" + numerator + " denominator:" + denominator);
			System.out.println("\toneOverN:" + oneOverN + " numOverDen:" + numOverDen);
			System.out.println("\tpcc:" + pcc);
		}
		 */

		return pcc;
	}
	
	/**
	 * Find the similarities between all guests, and use these similarities 
	 * to build neighborhoods of guests with similar tastes for each guest.
	 * 
	 * @see UserBasedCollaborativeFilter#pearsonCorrelationCoefficient(Vector, Vector)
	 * @see GuestProfile#findBestNeighbors(int)
	 */
	void findSimilarities(){
		// compare every guest to every other guest.
		for (int i = 0; i < predictGuestList.size(); i++){
			System.out.println("Finding correlations for guest " + (i+1) + " of " + predictGuestList.size());
			for (int j = 0; j < allGuestList.size(); j++){

				// dont compare a guest to itself.
				if (predictGuestList.get(i).name.equals(allGuestList.get(j).name)) continue;
				
				// compute the correlation betwee guests i and j.
				// this method also stores the computed value in guests i and j.
				Double pcc = predictGuestList.get(i).pearsonCorrelationTo(allGuestList.get(j));
				
				/*
				// print correlation between guests.
				if (pcc != null)
					System.out.println("Comparing guest " + i + " to guest " + j + ": pcc = " + pcc);
				else 
					System.out.println("Comparing guest " + i + " to guest " + j + ": pcc = null");
				*/
			}
		}
		
		// for each guest, compute the neighborhood of most similar users.
		for (GuestProfile gp : predictGuestList)
			gp.findBestNeighbors(NUMBEROFNEIGHBORS);
	}
	
	/**
	 * For all guests in {@link #predictGuestList}, compute the predicted ratings using users in their neighborhood.
	 */
	void computePredictedRatings(){
		int counter = 1;
		for (GuestProfile gp : predictGuestList){
			System.out.println("Predicting ratings for guest " + counter + " of " + predictGuestList.size());
			gp.fillInPredictedRatings();
			counter++;
		}
	}

	/**
	 * look up a {@link GuestProfile} by user name.
	 * @param name the user name to lookup.
	 * @return the {@link GuestProfile} object with that user name.
	 */
	public GuestProfile getProfile(String name){
		// get the index of the guest with that name
		int gpIndex = this.allGuestTable.get(name);
		
		// get the profile at that index.
		GuestProfile gp = this.allGuestList.get(gpIndex);
		
		return gp;
	}
	
	/**
	 * Get a users rating for a particular song.
	 * @param name the name of the user whose song raitng we want.
	 * @param song the name of the song to look up.
	 * @return the rating given to that song by that user.
	 */
	public Double getRating(String name, String song){
		// get the profile for that name
		GuestProfile gp = getProfile(name);
		
		// get the rating for that song from the profile we just looked up.
		Double rating = gp.myratings.get(song);
		
		return rating;
	}
	
	/**
	 * look up the mean rating a user has for all songs.
	 * @param name the user name to look up
	 * @return the user's mean rating across all their songs.
	 */
	public BigDecimal getMeanRating(String name){
	
		// get the profile for that name
		GuestProfile gp = getProfile(name);
		
		// get the mean rating for that profile.
		BigDecimal rating = gp.myratingMean;
		
		return rating;
	}
	
	/**
	 * A helper function to set a necessary field in all the {@link GuestProfile}s 
	 * which needs to point to this {@link UserBasedCollaborativeFilter} object.
	 */
	void setGuestsCollaborativeFilter() {
		for (GuestProfile gp : allGuestList){
			gp.myCf = this;
		}
		
	}
	
	/**
	 * Get the results of the collaborative filtering process.
	 * @return Table that pairs user names with tables that, in turn, pair song names to predicted ratings.
	 */
	public Hashtable<String, Hashtable<String,Double>> getPartyCFRatings(){
		Hashtable<String, Hashtable<String,Double>> r = new Hashtable<String, Hashtable<String,Double>>();
		
		for (GuestProfile gp : predictGuestList){
			r.put(gp.name, gp.partyPredictions);
		}
		
		return r;
	}
	
	/**
	 * If computing the precalculated ratings from all Last.FM data, load the Last.FM profiles using the
	 * specified user lists.
	 */
	void loadGuests() {

		FileInputStream fis = null;

		fis = null;
		try {
			fis = new FileInputStream(lastfmdir + allUserDb);
		} catch (FileNotFoundException fnfe) { 
			fnfe.printStackTrace();
			System.out.println("Error: could not find the necessary file " + allUserDb + " in working directory. This file should contain the usernames of all users we have Last.FM profiles for.");
			System.exit(1);
		}
		BufferedReader br = new BufferedReader(new InputStreamReader(fis));
		allGuestList = new ArrayList<GuestProfile>();

		try {
			while(br.ready()) {
				String user = br.readLine().trim();
				// System.out.print("\nProcessing " + user);
				GuestProfile gn = new GuestProfile(user, false);
				if(gn.sortedContentVec.size()>0) {
					allGuestList.add(gn);
				}
			}
		} catch (IOException ie) { ie.printStackTrace(); }

		// put all guests' names and indices into the guest table.
		for (int i = 0; i < allGuestList.size(); i++){
			GuestProfile gp = allGuestList.get(i);
			allGuestTable.put(gp.name, i);
		}


		try {
			fis = new FileInputStream(lastfmdir + userDb);
		} catch (FileNotFoundException fnfe) { 
			fnfe.printStackTrace();
			System.out.println("Error: could not find the necessary file " + userDb + " in working directory. This file should contain the names of users to precalculate predictions for.");
			System.exit(1);
		}
		br = new BufferedReader(new InputStreamReader(fis));
		predictGuestList = new ArrayList<GuestProfile>();

		try {
			while(br.ready()) {
				String user = br.readLine().trim();
				// System.out.print("\nProcessing " + user);
				predictGuestList.add(getProfile(user));
			}
		} catch (IOException ie) { ie.printStackTrace(); }
	}

	/**
	 * Writes a file called user.predicted-ratings for each user that contains the precalculated rating predictions.
	 */
	void writePredictedRatings(){
		for (GuestProfile gp : predictGuestList){
			if (gp.partyPredictions.size() == 0){
				System.out.println("Guest " + gp.name + " has no predictions.");
				continue;
			}
			try{
				FileWriter f = new FileWriter(lastfmdir + gp.name + ".predicted-ratings");
				for (String song : gp.partyPredictions.keySet()){
					f.write(song + "^" + gp.partyPredictions.get(song) + "\n");
				}
				f.close();
			}
			catch (IOException ioe) { ioe.printStackTrace(); }
		}
	}
	
	/**
	 * This method is used to test the accuracy of the collaborative filtering predictions.
	 * @param args See usage message printed when run with no arguments.
	 */
	public static void main(String[] args) {
		
		int i = 0;
		
		if (args.length < 5){
			System.out.println("usage: java panoply.apps.smartparty.simulation.UserBasedCollaborativeFilter " +
					"<numTests> <NumNeighbors> <CorrelationThreshold> <NeighborHitsRequired> <ShrinkPredictionsTowardMean?> <Shrinkage Coefficient>");
			System.exit(1);
		}
		
		UserBasedCollaborativeFilter ubcf = new UserBasedCollaborativeFilter(false);
		
		int numTests = Integer.parseInt(args[i++]);
		ubcf.NUMBEROFNEIGHBORS = Integer.parseInt(args[i++]);
		ubcf.CORRELATIONTHRESHOLD = Double.parseDouble(args[i++]);
		ubcf.NEIGHBORHITSREQUIRED = Integer.parseInt(args[i++]);
		ubcf.shrinkPredictionsToMean = args[i++].equalsIgnoreCase("true");
		if (ubcf.shrinkPredictionsToMean)
			ubcf.predictionShrinkageCoefficient = Double.parseDouble(args[i++]);
		
		LinkedList<Double> errors = new LinkedList<Double>();
		Random rng = new Random();
		rng.setSeed(1221257308);
		
		for (i = 0; i < numTests; i++){
			double doublei = Double.valueOf(i);
			if (doublei % (numTests / 100) == 0)
				System.out.println((doublei * 100 / numTests) + "% complete.");
			
			// choose a user at random.
			int gpIndex = rng.nextInt(ubcf.predictGuestList.size());
			GuestProfile gp = ubcf.predictGuestList.get(gpIndex);
			
			// choose a song at random from the above user.
			int songIndex = rng.nextInt(gp.sortedContentVec.size());
			String song = gp.sortedContentVec.elementAt(songIndex).name;
			
			Double thisError = gp.getErrorInSongPrediction(song);
			
			if (thisError != null)
				errors.add(thisError);
		}
		
		double rmse = 0.0;
		
		for (Double x : errors){
			rmse += x * x;
		}
		
		rmse /= errors.size();
		
		rmse = Math.sqrt(rmse);
		
		System.out.println("Number of Neighbors\t" + ubcf.NUMBEROFNEIGHBORS);
		System.out.println("Correlation Threshold\t" + ubcf.CORRELATIONTHRESHOLD);
		System.out.println("Shrink Toward Mean?\t" + ubcf.shrinkPredictionsToMean);
		String coeffString = "";
		if (ubcf.shrinkPredictionsToMean)
			coeffString = Double.valueOf(ubcf.predictionShrinkageCoefficient).toString();
		else
			coeffString = "null";
		System.out.println("Shrinkage Coefficient\t" + coeffString);
		System.out.println("Neighbor Hits Required\t" + ubcf.NEIGHBORHITSREQUIRED);
		System.out.println("Attempts\t" + numTests);
		System.out.println("Predictions\t" + errors.size());
		System.out.println("Coverage\t" + (errors.size() * 100.0 / numTests));
		System.out.println("RMSE\t" + rmse + "\n\n");
	}
}
