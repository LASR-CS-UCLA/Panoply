package panoply.apps.smartparty.simulation;


import java.io.*;
import java.math.BigDecimal;
import java.math.MathContext;
import java.nio.*;
import java.nio.channels.*;
import java.util.Collections;
import java.util.Hashtable;
import java.util.ArrayList;
import java.util.StringTokenizer;

/**
 * Standalone class to convert netflix movie ratings into binary data files 
 * sorted by user and by movie to use with smart party simulation.
 * 
 * Use this to convert a giant pile of download/training_set/mv_00?????.txt files
 * to the binary blobs named "*.dat" that the other classes use.
 * 
 * @author jstoops
 * @see NetflixUserProfileImporter
 * @see ItemBasedCollaborativeFilter
 *
 */
public class NetflixConverter {
	
	/**
	 * Number of movies in dataset
	 */
	static final int NUMITEMS = 17770;
	//static final int NUMITEMS = 500;	// for subset of first 500 movies
	/**
	 * Number of users in dataset
	 */
	static final int NUMUSERS = 480189;
	// static final int NUMUSERS = 370169; // for subset of first 500 movies.
	
	/**
	 * Number of ratings in dataset
	 */
	static final int NUMRATINGS = 100480507;
	//static final int NUMRATINGS = 2798704;	// for subset of first 500 movies
	
	/**
	 * Location where the netflix data resides. Should contain movie_titles.txt and a directory training_set.
	 */
	static String netflixDataDir = "/home/jstoops/netflix/download/";
	
	/**
	 * Where the ratings that are grouped by movie are stored. This is the form the ratings were in from netflix.
	 */
	static String ratingsByMovieDir = "training_set/";
	
	/**
	 * Subdirectory under netflixDataDir to store converted data for use with party simulation
	 */
	static String processedDataDir = "netflix_converter_data/";
	//static String ratingsByMovieDir = "training_subset_500/";	// for subset of first 500 movies
	
	ByteBuffer ratingsfile;
	ShortBuffer moviesfile;
	IntBuffer usersfile;
	IntBuffer movieindexfile;
	
	ByteBuffer ratingbyuserfile;
	ShortBuffer moviesbyuserfile;
	IntBuffer usersbyuserfile;
	IntBuffer userindexoutfile;
	
	int nextWriteIndex = 0;
	
	ArrayList<Integer> users = new ArrayList<Integer>();
	
	public NetflixConverter(){
		initNetflixStorage();
	}
	
	void initNetflixStorage(){
		
		try {
			FileChannel ratingch = new RandomAccessFile(netflixDataDir + processedDataDir + "ratingsfile.dat", "rw").getChannel();
			ratingsfile = ratingch.map(FileChannel.MapMode.READ_WRITE, 0, NUMRATINGS);
			ratingch.close();
			
			FileChannel userch = new RandomAccessFile(netflixDataDir + processedDataDir + "usersfile.dat", "rw").getChannel();
			usersfile = userch.map(FileChannel.MapMode.READ_WRITE, 0, NUMRATINGS * 4).asIntBuffer();
			userch.close();
			
			FileChannel moviech = new RandomAccessFile(netflixDataDir + processedDataDir + "moviesfile.dat", "rw").getChannel();
			moviesfile = moviech.map(FileChannel.MapMode.READ_WRITE, 0, NUMRATINGS * 2).asShortBuffer();
			moviech.close();
			
			FileChannel movieindexch = new RandomAccessFile(netflixDataDir + processedDataDir + "movieindexfile.dat", "rw").getChannel();
			movieindexfile = movieindexch.map(FileChannel.MapMode.READ_WRITE, 0, (NUMITEMS + 1) * 4).asIntBuffer();
			movieindexch.close();
			
			FileChannel ratingoch = new RandomAccessFile(netflixDataDir + processedDataDir + "ratingsfile.byuser.dat", "rw").getChannel();
			ratingbyuserfile = ratingoch.map(FileChannel.MapMode.READ_WRITE, 0, NUMRATINGS);
			ratingoch.close();
			
			FileChannel useroch = new RandomAccessFile(netflixDataDir + processedDataDir + "usersfile.byuser.dat", "rw").getChannel();
			usersbyuserfile = useroch.map(FileChannel.MapMode.READ_WRITE, 0, NUMRATINGS * 4).asIntBuffer();
			useroch.close();
			
			FileChannel movieoch = new RandomAccessFile(netflixDataDir + processedDataDir + "moviesfile.byuser.dat", "rw").getChannel();
			moviesbyuserfile = movieoch.map(FileChannel.MapMode.READ_WRITE, 0, NUMRATINGS * 2).asShortBuffer();
			movieoch.close();
			
			FileChannel userindexch = new RandomAccessFile(netflixDataDir + processedDataDir + "userindexfile.byuser.dat", "rw").getChannel();
			userindexoutfile = userindexch.map(FileChannel.MapMode.READ_WRITE, 0, NUMUSERS * 4).asIntBuffer();
			userindexch.close();
			
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		} catch (IOException ioe) {
			ioe.printStackTrace();
		}
	}
	
	void loadRatings(){
		
		Integer numMovies = 0;
		nextWriteIndex = 0;
		
		// for each movie rating file
		while (numMovies < NUMITEMS){
			numMovies++;
			// figure out filename.
			String filename = "mv_";
			for (int i = 0; i < (7 - numMovies.toString().length()); i++){
				filename += "0";
			}
			filename += numMovies.toString();
			filename += ".txt";
			
			// open the movie file
			FileInputStream fis = null;
			try{
				fis = new FileInputStream(netflixDataDir + ratingsByMovieDir + filename);
			} catch (FileNotFoundException fnfe) { 
				System.err.println("Could not find original netflix training_set rating files.\n" +
						"In particular, I was looking for " + netflixDataDir + ratingsByMovieDir + filename);
				System.err.println("\n\nThese can be found in the netflix dataset distribution. \n" +
						"Mine was called download_2242315513.tar.gz\n" +
						"Obtained at http://www.netflixprize.com/download\n\n" +
						"If you already have these files, try changing the value of\n" +
						"\tpanoply.apps.smartparty.simulation.NetflixConverter.netflixDataDir\n" +
						"to match the location of the dataset.");
				fnfe.printStackTrace(); System.exit(1);
			}
			
			BufferedReader br = new BufferedReader(new InputStreamReader(fis));
			try{
				// read movie number off first line.
				String firstline = br.readLine();
				int movieId = Integer.parseInt(firstline.substring(0, firstline.length()-1));
				
				if (movieId != numMovies)
					System.out.println("Not equal: " + movieId + " not equal to " + numMovies);
				
				putMovieIndex((short) movieId, nextWriteIndex);
				
				while (br.ready()){
					// we want to read lines of form "customerId,rating,date"
					StringTokenizer st= new StringTokenizer(br.readLine(), ",");
					
					// skip lines that dont have 3 fields
					if (st.countTokens() < 3)
						continue;
					
					String customerIdString = st.nextToken();
					String ratingString = st.nextToken();
					String dateString = st.nextToken();
					
					int customerId = Integer.parseInt(customerIdString);
					int rating = Integer.parseInt(ratingString);
					
					storeRating(customerId, (short) movieId, (byte) rating);
				}
				
				//close the file
				fis.close();
				
			} catch (IOException ioe) { 
				ioe.printStackTrace();
			}
			
			// That file was a movie, increment number of movies we have.
			
			
			// Figure out how far along we are.
			BigDecimal percentComplete = new BigDecimal((numMovies * 100.0 / NUMITEMS), new MathContext(3));
			
			// print some statistics since this takes forever.
			System.out.println(percentComplete.toString() + "%, " + numMovies + " of " + NUMITEMS + " imported.");
			
		}

	}
	
	void makeUserList(){
		int numUsers = 0;
		Hashtable<Integer, Integer> userhash = new Hashtable<Integer, Integer>();
		for (int i = 0; i < NUMRATINGS; i++){
			
			int userId = getUser(i);
			
			if (!userhash.containsKey(userId)){
				if (++numUsers % 500 == 0)
					System.out.println("Adding user " + numUsers + " of " + NUMUSERS);
				userhash.put(userId,1);
				if (numUsers == NUMUSERS)
					break;
			}
		}
		System.out.println("Done finding users!");
		
		System.out.print("Putting users into ArrayList...");
		for (Integer userx : userhash.keySet()){
			users.add(userx);
		}
		System.out.println("done!");
		
		System.out.print("Sorting users...");
		Collections.sort(users);
		System.out.println("done!");
	}
	
	void writeDataByUser(){
		int i = 0;
		nextWriteIndex = 0;
		
		while (i < users.size()){
			
			int blocksize = 10000;
			if (i + blocksize >= users.size()){
				blocksize = users.size() - i;
			}
			
			System.out.println("Writing block of " + blocksize + " users starting at user " + i + " of " + users.size());
			
			int[] userblock = new int[blocksize]; 
			
			for (int j = 0; j < blocksize; j++){
				userblock[j] = getUser(i);
				
			}
			
			ArrayList<Hashtable<Short, Byte>> userblockRatings = findAllRatingsForUsers(userblock);
			
			for (int j = 0; j < blocksize; j++){
				int user = userblock[j];
				putUserIndex(i, nextWriteIndex);
				Hashtable<Short, Byte> currentUserRatings = userblockRatings.get(j);
				for (short movie : currentUserRatings.keySet()){
					byte rating = currentUserRatings.get(movie);
					putMovie(movie);
					putUser(user);
					putRating(rating);
					nextWriteIndex++;
				}
				i++;
			}
		}
	}
	
	ArrayList<Hashtable<Short, Byte>> findAllRatingsForUsers(int[] users){
		// stores users and indexes for quick lookup
		Hashtable<Integer, Integer> userBlock = new Hashtable<Integer, Integer>();
		for (int i = 0; i < users.length; i++){
			userBlock.put(users[i], i);
		}
		
		// initialize return structure
		ArrayList<Hashtable<Short, Byte>> blockRatings = new ArrayList<Hashtable<Short, Byte>>();
		for (int i = 0; i < users.length; i++)
			blockRatings.add(new Hashtable<Short, Byte>());
		
		// find ratings for users in block
		for (int i = 0; i < NUMRATINGS; i++){
			int thisUser = getUser(i);
			if (userBlock.containsKey(thisUser)){
				int blockIndex = userBlock.get(thisUser);
				blockRatings.get(blockIndex).put(getMovie(i), getRating(i));
			}
		}
		
		return blockRatings;
	}
	
	Hashtable<Short, Byte> findAllRatingsForUser(int user){
		Hashtable<Short, Byte> r = new Hashtable<Short, Byte>();
		for (int i = 0; i < NUMRATINGS; i++){
			int thisUser = getUser(i);
			if (thisUser == user){
				r.put(getMovie(i), getRating(i));
			}
		}
		return r;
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
	
	void putRating(byte value){
		ratingbyuserfile.put(value);
	}
	
	void putUser(int user){
		usersbyuserfile.put(user);
	}
	
	void putMovie(short movie){
		moviesbyuserfile.put(movie);
	}
	
	void putUserIndex(int i, int value){
		//movieIndex[i] = value;
		userindexoutfile.put(i, value);
	}
	
	void putMovieIndex(short i, int value){
		//movieIndex[i] = value;
		movieindexfile.put(i, value);
	}
	
	
	void storeRating(int userId, short movieId, byte rating){
		ratingsfile.put(rating);
		moviesfile.put(movieId);
		usersfile.put(userId);
		nextWriteIndex++;
	}
	
	void printCompletionMessage(){
		System.out.println("Done converting netflix data. If you want to use collaborative\n" +
						   "filtering to predict ratings for this data, some precalculation\n" +
						   "is necessary. Run panoply.apps.smartparty.simulation.ItemBasedCollaborativeFilter.\n" +
						   "Be warned: it takes a VERY long time and requires 1.5GB free space.");
	}

	/**
	 * Runs the conversion process.
	 * @param args None.
	 */
	public static void main(String[] args) {
		NetflixConverter ncmm = new NetflixConverter();
		ncmm.loadRatings();
		ncmm.makeUserList();
		ncmm.writeDataByUser();
		ncmm.printCompletionMessage();
	}
}
