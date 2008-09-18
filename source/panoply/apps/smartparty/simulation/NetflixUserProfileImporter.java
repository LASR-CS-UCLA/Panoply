package panoply.apps.smartparty.simulation;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Hashtable;
import java.util.Random;
import java.util.StringTokenizer;
import java.util.Vector;

public class NetflixUserProfileImporter {
	Random rng = new Random();
	Object rngLock = new Object();
	
	/**
	 * Number of ratings in dataset
	 */
	static final int NUMRATINGS = 100480507;
	
	/**
	 * Number of users in the dataset.
	 */
	public static final int NUMUSERS = 480189;
	
	/**
	 * Number of movies in dataset
	 */
	static final int NUMITEMS = 17770;
	
	/**
	 * Location where the netflix data resides. Should contain movie_titles.txt and a directory training_set.
	 */
	static String netflixDataDir = "./";

	/**
	 * Where the ratings that are grouped by user are stored.
	 */
	static String ratingsByUserDir = "netflix_converter_data/";
	
	/**
	 * Maps movie IDs used by netflix data to titles for display purposes.
	 */
	ArrayList<String> movieTitles = new ArrayList<String>(NUMITEMS+1);
	
	/**
	 * Maps movie title to netflix movieIds.
	 */
	Hashtable<String, Integer> movieIdLookup = new Hashtable<String, Integer>();
	
	ByteBuffer ratingsfile;
	ShortBuffer moviesfile;
	IntBuffer usersfile;
	IntBuffer userindexfile;
	
	public NetflixUserProfileImporter() throws FileNotFoundException {
		rng.setSeed(10965);	// seed number is arbitrary, just ensures that tests are more repeatable.
		initNetflixStorage();
		importMovieTitles();
	}
	
	/**
	 * Check to make sure that netflix data files exist. Map netflix data files to memory
	 */
	void initNetflixStorage() throws FileNotFoundException{
		// ensure files exist.
		if (!(new File(netflixDataDir + ratingsByUserDir + "ratingsfile.byuser.dat")).exists() ||
				!(new File(netflixDataDir + ratingsByUserDir + "usersfile.byuser.dat")).exists() ||
				!(new File(netflixDataDir + ratingsByUserDir + "moviesfile.byuser.dat")).exists() ||
				!(new File(netflixDataDir + ratingsByUserDir + "userindexfile.byuser.dat")).exists())
			throw new FileNotFoundException();
		
		try {
			FileChannel ratingch = new RandomAccessFile(netflixDataDir + ratingsByUserDir + "ratingsfile.byuser.dat", "r").getChannel();
			ratingsfile = ratingch.map(FileChannel.MapMode.READ_ONLY, 0, NUMRATINGS);
			ratingch.close();
			
			FileChannel userch = new RandomAccessFile(netflixDataDir + ratingsByUserDir + "usersfile.byuser.dat", "r").getChannel();
			usersfile = userch.map(FileChannel.MapMode.READ_ONLY, 0, NUMRATINGS * 4).asIntBuffer();
			userch.close();
			
			FileChannel moviech = new RandomAccessFile(netflixDataDir + ratingsByUserDir + "moviesfile.byuser.dat", "r").getChannel();
			moviesfile = moviech.map(FileChannel.MapMode.READ_ONLY, 0, NUMRATINGS * 2).asShortBuffer();
			moviech.close();
			
			FileChannel userindexch = new RandomAccessFile(netflixDataDir + ratingsByUserDir + "userindexfile.byuser.dat", "r").getChannel();
			userindexfile = userindexch.map(FileChannel.MapMode.READ_ONLY, 0, NUMUSERS * 4).asIntBuffer();
			userindexch.close();
			
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		} catch (IOException ioe) {
			ioe.printStackTrace();
		}
	}
	
	byte getRating(int index){
		//return ratings[index];
		return ratingsfile.get(index);
	}
	
	int getUser(int index){
		//return users[index];
		return usersfile.get(index);
	}
	
	short getMovie(int index){
		//return movies[index];
		return moviesfile.get(index);
	}
	
	/**
	 * Uses dense user indexes to return starting index of user ratings
	 * @param index User i to retrieve starting point for.
	 * @return Starting index in netflix ratings.
	 */
	int getUserIndex(int index){
		return userindexfile.get(index);
	}
	
	/**
	 * Converts a dense user index into a netflix customer id.
	 * @param index User i to retrieve
	 * @return Netflix customer id associated with user i.
	 */
	int getUserId(int index){
		int userStartingIndex = getUserIndex(index);
		return getUser(userStartingIndex);
	}
	
	/**
	 * Build list and hashtable of movie titles.
	 */
	void importMovieTitles(){
		movieTitles = readMovieTitlesFromFile();
		// build movie lookup table.
		for (int id = 1; id <= NUMITEMS; id++){
			String title = movieTitles.get(id);
			movieIdLookup.put(title, id);
		}
	}
	
	/**
	 * Netflix associates titles with movieIds (integers).
	 * Read these titles from a file. Shared by {@link ItemBasedCollaborativeFilter}.
	 */
	static ArrayList<String> readMovieTitlesFromFile(){
		ArrayList<String> titles = new ArrayList<String>();
		// the 0 element in movieTitles is not used. Movies number 1 thru 17770
		titles.add("");
		
		FileInputStream fis = null;

		try{
			fis = new FileInputStream(netflixDataDir + "movie_titles.txt");
		} catch (FileNotFoundException fnfe) {
			System.err.println("Expected to find movie_titles.txt at " + netflixDataDir);
			fnfe.printStackTrace(); System.exit(1);
		}
		BufferedReader br = new BufferedReader(new InputStreamReader(fis));
		try{
			while (br.ready()){
				// we want to read lines of the form "movieId,year,title".
				// we want to read lines of form "customerId,rating,date"
				StringTokenizer st= new StringTokenizer(br.readLine(), ",");
				
				// skip lines that dont have 3 fields
				if (st.countTokens() < 3)
					continue;
				
				String movieIdString = st.nextToken();
				String yearString = st.nextToken();
				String titleString = st.nextToken();
				while (st.hasMoreTokens()){
					titleString += "," + st.nextToken();
				}
				titleString += " (" + yearString + ")";
				
				titles.add(titleString);
			}

			//close the file
			fis.close();

		} catch (IOException ioe) { 
			ioe.printStackTrace();
		}
		
		return titles;
	}
	
	/**
	 * Returns some random {@link GuestProfile}s.
	 * @param numProfiles Number of random profiles to return.
	 * @return Array of {@link GuestProfile}s.
	 */
	public ArrayList<GuestProfile> getRandomProfiles(int numProfiles){
		ArrayList<Integer> customerIds = new ArrayList<Integer>(numProfiles);
		ArrayList<Integer> customerIndexes = new ArrayList<Integer>(numProfiles);
		synchronized (rngLock) {
			// choose numProfiles unique customer Ids.
			for (int i = 0; i < numProfiles; i++){
				Integer newId = null;
				Integer newIndex = null;
				do {
					newIndex = rng.nextInt(NUMUSERS);
					newId = getUserId(newIndex);
				} while (customerIds.contains(newId));

				customerIndexes.add(newIndex);
				customerIds.add(newId);
			}
		}
		
		// create profiles
		ArrayList<GuestProfile> profiles = new ArrayList<GuestProfile>(numProfiles);
		
		for (Integer customerId : customerIds){
			profiles.add(new GuestProfile(customerId));
		}
		
		// read ratings from data files.
		for (int i = 0; i < numProfiles; i++){
			int j = getUserIndex(customerIndexes.get(i));
			int user = customerIds.get(i);
			while(getUser(j) == user){
				int rating = getRating(j);
				rating = scaleRating(rating);
				short movieId = getMovie(j);
				String title = movieTitles.get(movieId);
				
				profiles.get(i).addRating(title, rating);
				
				j++;
			}
		}
		
		return profiles;
	}
	
	/**
	 * Adjust the ratings from a 1-5 scale to a 0-32 scale, to maintain compatability with 
	 * @param rating Rating for something on a 1-5 scale.
	 * @return That same rating scaled to the 0-32 scale.
	 */
	public int scaleRating(int rating){
		// this is the ratings to use for movies with 0-5 stars.
		// we assume 1 star movies were something we watched, but was awful.
		int[] ratingscale = {0,0,4,8,16,32};
		if (rating == 1)
			return ratingscale[1];
		else if (rating == 2)
			return ratingscale[2];
		else if (rating == 3)
			return ratingscale[3];
		else if (rating == 4)
			return ratingscale[4];
		else // rating == 5
			return ratingscale[5];
	}
	
	/**
	 * Find the mean value of a list of numbers
	 * @param data Vector of doubles to find mean value of
	 * @return Mean value of data.
	 */
	public static double mean(Vector<Double> data){
		if (data.size() == 0)
			return 0;
		
		double sum = 0;
		for (Double x : data)
			sum += x;
		
		return sum / data.size();		
	}
	
	/**
	 * Prints a message specifying the required read only files for the user's information 
	 */
	static void printMissingFileMessage(){
		System.err.println("Could not find all required files for netflix profile creation.\n" +
				"Expected to find:\n\t" +
				netflixDataDir + ratingsByUserDir + "ratingsfile.byuser.dat\n\t" + 
				netflixDataDir + ratingsByUserDir + "moviesfile.byuser.dat\n\t" +
				netflixDataDir + ratingsByUserDir + "usersfile.byuser.dat\n\t" +
				netflixDataDir + ratingsByUserDir + "userindexfile.byuser.dat");
		System.err.println("You might want to look into running panoply.apps.smartparty.simulation.NetflixConverter to generate these files.");
		System.err.println("\nThese files may also be present on lever.cs.ucla.edu:/home/jstoops/smartparty-netflix/netflix-cf-datfiles-full.tar.gz");
	}
	
	/**
	 * Test the class by generating three random netflix guest profiles.
	 * @param args None.
	 */
	public static void main(String[] args){
		NetflixUserProfileImporter nri = null;
		try {
			nri = new NetflixUserProfileImporter();
		} catch (FileNotFoundException fnfe){
			printMissingFileMessage();
			System.exit(1);
		}
		
		ArrayList<GuestProfile> profiles = nri.getRandomProfiles(3);
		
		for (GuestProfile p : profiles){
			System.out.println(p.name + " has ratings: " + p.sortedContentVec.toString());
		}
		
		System.out.println("Done!");
	}
}
