package panoply.apps.smartparty.simulation;

import java.io.*;
import java.nio.*;
import java.nio.channels.*;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.LinkedList;
import java.util.StringTokenizer;
import java.util.Vector;

import org.jscience.mathematics.number.Real;
import org.jscience.mathematics.vector.DenseMatrix;
import org.jscience.mathematics.vector.DenseVector;

import panoply.apps.smartparty.simulation.ItemBasedCollaborativeFilter.SimilarityComputingThread;

/**
 * Provides item based collaborative filtering to the {@link SmartPartySimulation} when using netflix ratings. 
 * Based on techniques described in "Improved Neighborhood-based Collaborative Filtering" by Robert M. Bell and Yehuda Koren.
 * 
 * The main() function in this class can be used to precalculate values needed for rating prediction. 
 * 
 * @author jstoops
 * @see NetflixUserProfileImporter
 */
public class ItemBasedCollaborativeFilter {
	
	/**
	 * Number of movies in dataset
	 */
	static final int NUMITEMS = 17770;
	//static final int NUMITEMS = 500;	// for subset of first 500 movies
	/**
	 * Number of users in dataset
	 */
	//static final int NUMUSERS = 480189;
	
	/**
	 * Number of ratings in dataset
	 */
	static final int NUMRATINGS = 100480507;
	//static final int NUMRATINGS = 2798704;	// for subset of first 500 movies
	
	/**
	 * Number of neighbors to use.
	 */
	static final int NUMNEIGHBORS = 20;
	
	/**
	 * Size of our right triangular matrices
	 */
	static final int NUMCOMPARISONS = (NUMITEMS * NUMITEMS / 2) + (NUMITEMS / 2);
	
	/**
	 * Controls shrinkage of item correlations with low support.
	 */
	static final int ALPHA = 5;
	
	/**
	 * Controls shrinkage of values in matrix a toward common mean;
	 */
	static final int BETA = 500;
	
	/**
	 * Location where the netflix data resides. Should contain movie_titles.txt and a directory training_set.
	 */
	static String netflixDataDir = "/home/jstoops/netflix/download/";
	
	/**
	 * Subdirectory under netflixDataDir to store converted data for use with party simulation
	 */
	static String processedDataDir = "netflix_converter_data/";
	
	/**
	 * Maps movie IDs used by netflix data to titles for display purposes.
	 */
	ArrayList<String> movieTitles = new ArrayList<String>(NUMITEMS+1);
	
	/**
	 * Maps movie title to netflix movieIds.
	 */
	Hashtable<String, Integer> movieIdLookup = new Hashtable<String, Integer>();
	
	/*
	 * Buffers that are memory mapped to the files containing ratings, movies, and users.
	 * Tuples are (ratingsfile[i], moviesfile[i], usersfile[i]).
	 */
	ByteBuffer ratingsfile;
	ShortBuffer moviesfile;
	IntBuffer usersfile;
	
	int nextWriteIndex = 0;
	
	/** 
	 * Index the ratings data by movie.
	 * movieIndex[i] = first rating index for movie i in the (user, movie, rating) arrays.
	 */
	
	//int[] movieIndex = new int[NUMITEMS+1];
	IntBuffer movieindexfile;
	
	/**
	 * Stores item to item correlations
	 */
	//float[][] itemSimilarities;
	FloatBuffer similaritiesfile;
	
	/**
	 * Stores values for matrix A as defined in Bell / Koren paper.
	 */
	//float[][] a;
	FloatBuffer amatrixfile;
	
	/**
	 * entry [i][j] stores the number of users who rated both movies i and j
	 */
	//short[][] usersWhoRatedBothMovies;
	ShortBuffer commonusersfile;
	
	/**
	 * Store three shorts.
	 * progressfile[0] = 0 if reading netflix data, 1 if computing similarities and abar, 2 if converting to ahat.
	 * progressfile[1] = current i
	 * progressfile[2] = current j
	 * progressfile[3] = numcomparisonsdone
	 */
	IntBuffer progressfile;
	
	double aAverage = 0;
	double aNonDiagonalAverage = 0;
	
	/**
	 * Alternative constructor that doesn't specify a {@link NetflixUserProfileImporter}. 
	 * Calls regular constructor with null argument.
	 * @throws FileNotFoundException
	 */
	public ItemBasedCollaborativeFilter() throws FileNotFoundException{
		this(null);
	}
	
	public ItemBasedCollaborativeFilter(NetflixUserProfileImporter nupi) throws FileNotFoundException{
		
		initNetflixStorage(nupi);
	
		/*
		 * This precalculation process takes FOREVER (weeks). For this reason, progressfile.dat
		 * stores our progress every 1000 calculations (out of ~157 million). That way if we are
		 * interrupted, we can pick up where we left off.
		 */
		int state = progressfile.get(0);
		short startingi = (short) progressfile.get(1);
		short startingj = (short) progressfile.get(2);
		int numComparisonsDone = progressfile.get(3);
		
		/*
		 * Decide what to do based on the state saved in the progressfile.dat
		 */
		if (state == 0){
			// nothing has been done yet.
			System.out.println("Starting from beginning of precalculation");
			fillInSimilaritiesAndA((short) 0, (short) 0, 0);
			shrinkATowardMean((short) 0, (short) 0, numComparisonsDone);
		}
		if (state == 1){
			// we are in the middle of running fillInSimilaritiesAndA()
			System.out.println("Resuming at fillInSimilaritiesAndA(" + startingi + ", " + startingj + ", " + numComparisonsDone + ")");
			fillInSimilaritiesAndA(startingi, startingj, numComparisonsDone);
			shrinkATowardMean((short) 0, (short) 0, numComparisonsDone);
		} else if (state == 2){
			// We are in the middle of running shrinkATowardMean()
			System.out.println("Resuming at shrinkATowardMean(" + startingi + ", " + startingj + ", " + numComparisonsDone + ")");
			shrinkATowardMean(startingi, startingj, numComparisonsDone);
		} else if (state == 3){
			// precalculation done already
		}
		
		if (nupi == null)
			// generate our own list of movies.
			importMovieTitles();
		else{
			// use existing list of movies from NetflixUserProfileImporter here, too.
			movieTitles = nupi.movieTitles;
			movieIdLookup = nupi.movieIdLookup;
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
	 * Runnable for threads that are computing similarity and Abar values.
	 * @author jstoops
	 *
	 */
	class SimilarityComputingThread implements Runnable {
		int startingi;
		int startingj;
		int numComputationsToMake;
		Hashtable<Integer, Byte> ratingsi;
		HashSet<Integer> ratingseti;
		int numComputationsComplete = 0;
		
		/**
		 * @param i Starting movie i.
		 * @param j Starting movie j.
		 * @param computations Number of computations to make.
		 * @param ratingsi Ratings for movie i in (user, rating) pairs.
		 */
		public SimilarityComputingThread(int i, int j, int computations, Hashtable<Integer, Byte> ratingsi){
			startingi = i;
			startingj = j;
			numComputationsToMake = computations;
			this.ratingsi = ratingsi;
			this.ratingseti = new HashSet<Integer>(ratingsi.keySet());
		}
		
		public void run() {
			short i = (short) startingi;
			short j = (short) startingj;
			
			while (numComputationsComplete < numComputationsToMake){
				
				computeSimilarityAndAbar(i, j, ratingsi, ratingseti);
				
				numComputationsComplete++;
				j++;
				
				if (j > i){
					//  move to next row
					j = 0;
					i++;
					
					if (numComputationsComplete < numComputationsToMake){
						// find user ratings for movie
						ratingsi = getUserRatingsForMovie(i);
						ratingseti = new HashSet<Integer>(ratingsi.keySet());
					}
				}

			}
			
			System.out.print("Task done...");
		}
	}
	
	/**
	 * Calculate item similarities and A values. 
	 * The matrix A is defined in the Bell / Koren paper cited at the top of this file.
	 * We keep a computation thread running for each available processor on the machine.
	 * @param startingi If resuming, this is the value for i
	 * @param startingj If resuming, this is the value for j
	 * @param startingNumComparisonsDone If resuming, this is how many comparisons are done already.
	 */
	void fillInSimilaritiesAndA(short startingi, short startingj, int startingNumComparisonsDone){
		int numComparisonsDone = startingNumComparisonsDone;	// total progress
		int numComparisonsDispatched = 0;	// number of operations that have been dispatched to running threads
		int comparisonsDispatchIncrement = 5000;	// number of operations to dispatch at a time.
		
		short moviei = startingi;	// i index in similarity and A matrices
		short moviej = startingj;	// j index in similarity and A matrices
		
		// ratings for movie i in (user, rating) pairs
		// this is computed here to make the inner loop tighter since ratingsi will be the same for the whole row.
		Hashtable<Integer, Byte> ratingsi = getUserRatingsForMovie(moviei);
		
		// get number of processors, and keep that many threads running.
		int numThreadsToDispatch = Runtime.getRuntime().availableProcessors();
		
		// keep track of number of threads running.
		int numThreadsRunning = 0;
		
		// these lists keep track of threads and the tasks assigned to them
		// for the next 4 lists, all values at some index [i] are associated the thread at [i] in computingThreads.
		LinkedList<Thread> computingThreads = new LinkedList<Thread>();	// reference to actual threads
		// these three lists keep track of data we will write to the progressFile.
		// number of comparisons dispatched to the thread.
		LinkedList<Integer> computingThreadsComparisonCounts = new LinkedList<Integer>();
		LinkedList<Short> endingi = new LinkedList<Short>(); // ending i index for this thread.
		LinkedList<Short> endingj = new LinkedList<Short>(); // ending j index for this thread.
		
		while (numComparisonsDone < NUMCOMPARISONS){
			// create threads while we have free processors.
			while(numThreadsRunning < numThreadsToDispatch){
				// only create threads if we have more unassigned work to do
				if (numComparisonsDone + numComparisonsDispatched < NUMCOMPARISONS){
					// we have comparisons left to make, dispatch another thread.
					
					// figure out how much work is left to do
					int numUndispatchedComparisons = NUMCOMPARISONS - numComparisonsDispatched - numComparisonsDone;
					
					// assign comparisons to this new thread.
					int numComparisonsForThisThread = comparisonsDispatchIncrement;
					
					// make sure that we dont assign more work than we have left to do.
					if (numUndispatchedComparisons < comparisonsDispatchIncrement)
						numComparisonsForThisThread = numUndispatchedComparisons;
					
					// create the Runnable target.
					SimilarityComputingThread currentTask = new SimilarityComputingThread(moviei, moviej, numComparisonsForThisThread, ratingsi);
					
					// figure out the ending i and j indices we'll be at after this thread runs.
					int numIncremented = 0;
					int oldi = moviei;
					while (numIncremented < numComparisonsForThisThread){
						moviej++;
						if (moviej > moviei){
							moviei++;
							moviej = 0;
						}
						numIncremented++;
					}
					
					// if we changed rows, calculate ratingsi for the new row i.
					if (oldi != moviei){
						ratingsi = getUserRatingsForMovie(moviei);
					}
					
					// create the thread from the Runnable target.
					Thread currentThread = new Thread(currentTask);
					
					// add the thread and progress info to the end of our lists.
					computingThreads.add(currentThread);
					computingThreadsComparisonCounts.add(numComparisonsForThisThread);
					endingi.add(moviei);
					endingj.add(moviej);
					
					// keep track of the number of operations we just gave this thread.
					numComparisonsDispatched += numComparisonsForThisThread;
					
					// start the thread on its merry way.
					currentThread.start();
					
					// increment the number of running threads.
					numThreadsRunning++;
				}
				else{
					numThreadsToDispatch--;
					break; // stop dispatching threads, no more work to do.
				}
			}
			
			// wait for threads to finish.
			// keep waiting as long as all processors have a thread assigned. 
			while (numThreadsRunning == numThreadsToDispatch){
				try{
					// wait 5 seconds for the oldest thread to die.
					computingThreads.getFirst().join(5000);
				} catch (InterruptedException ie) {}
				
				// check for dead threads at the head of the list, since these are oldest.
				// save progress if they have completed.
				while (!computingThreads.isEmpty() && !computingThreads.getFirst().isAlive()){
					// oldest thread is done computing.
					// pull the thread off the list.
					computingThreads.removeFirst();
					
					// record the dead threads progress and remove progress info from lists.
					numComparisonsDone += computingThreadsComparisonCounts.getFirst();
					numComparisonsDispatched -= computingThreadsComparisonCounts.getFirst();
					computingThreadsComparisonCounts.removeFirst();
					
					// decrement number of running threads now that this thread is dead.
					numThreadsRunning--;
					
					// Figure out how far along we are.
					BigDecimal percentComplete = new BigDecimal((numComparisonsDone * 100.0 / NUMCOMPARISONS), new MathContext(3));
					
					// save progress
					progressfile.put(0, 1);
					progressfile.put(1, endingi.getFirst());
					endingi.removeFirst();
					progressfile.put(2, endingj.getFirst());
					endingj.removeFirst();
					progressfile.put(3, numComparisonsDone);
					
					// print some statistics since this takes forever.
					System.out.println(percentComplete.toString() + "%, " + numComparisonsDone + " of " + NUMCOMPARISONS + " item similarities.");
				}
				
				// update count of running threads, checking now to see if newer threads have died.
				// if some newer thread is dead, we'll start another thread so that we keep utilization up,
				// but we'll leave the progress info in the list until the oldest threads die, to ensure we record progress
				// in order.
				numThreadsRunning = 0;
				for (Thread t : computingThreads){
					if (t.isAlive())
						numThreadsRunning++;
				}					
				
			}
			

			//update count of running threads. 
			numThreadsRunning = 0;
			for (Thread t : computingThreads){
				if (t.isAlive())
					numThreadsRunning++;
			}	
			
			if (numThreadsRunning == 0)
				if (numComparisonsDone == NUMCOMPARISONS)
					break;	
			
		}
		
		// computation of similarity and Abar is complete!
		
		// save progress
		progressfile.put(0, 2);
		progressfile.put(1, 0);
		progressfile.put(2, 0);
		progressfile.put(3, 0);

		// print some statistics since this takes forever.
		System.out.println("Done! computed " + NUMCOMPARISONS + " item similarities.");
		
	}
	
	/**
	 * Take two movies and compute their correlation and A value.
	 * @param moviei
	 * @param moviej
	 * @param ratingsi Ratings for movie i in (user,rating) pairs.
	 * @param ratingseti Set of users who rated movie i.
	 */
	void computeSimilarityAndAbar(short moviei, short moviej, Hashtable<Integer, Byte> ratingsi, HashSet<Integer> ratingseti){
		Hashtable<Integer, Byte> ratingsj = getUserRatingsForMovie(moviej);
		
		// find the users who have rated both moviei and moviej
		HashSet<Integer> intersection = (HashSet<Integer>) ratingseti.clone();
		intersection.retainAll(ratingsj.keySet());
		
		// store ratings for moviei and moviej in these vectors
		// di[k] and dj[k] are ratings by the same user for movie i and movie j.
		Vector<Byte> di = new Vector<Byte>();
		Vector<Byte> dj = new Vector<Byte>();
		
		for (Integer user : intersection){
				di.add(ratingsi.get(user));
				dj.add(ratingsj.get(user));
		}
		
		// compute and record pearson correlation coefficient, A value, and number of users that have rated both movie i and j.
		putItemSimilarity(moviei, moviej, (float) pearsonCorrelationCoefficient(di, dj));
		putA(moviei, moviej, (float) computeAbar(di, dj));
		putCommonUsers(moviei, moviej,  (short) di.size());
	}
	
	/**
	 * Take two vectors that represent rating pairs and calculate Abar.
	 * (d1[i], d2[i]) are rating pairs from the same user for two different movies..
	 * @param d1
	 * @param d2
	 * @return Abar
	 */
	double computeAbar(Vector<Byte> d1, Vector<Byte> d2){
		if (d1.size() != d2.size() || d1.size() == 0 || d2.size() == 0){
			return Double.NaN;
		}
		
		int n = d1.size();
		
		double sum = 0.0;
		
		for (int i = 0; i < n; i++){
			sum += d1.elementAt(i) * d2.elementAt(i);
		}
		
		return sum / n;
	}
	
	/**
	 * Check to see if a particular user has rated a particular movie
	 * @param user
	 * @param movie
	 * @return True if user has a rating for the movie, else false.
	 */
	boolean userHasRated(int user, short movie){
		int i = getMovieIndex(movie);
		while (i < NUMRATINGS && getMovie(i) == movie){
			if (getUser(i) == user)
				return true;
			i++;
		}
		return false;
	}
	
	/**
	 * Get the a users rating for a particular movie. Only call after ensuring a rating exists using {@link #userHasRated(int, short)}.
	 * @param user
	 * @param movie
	 * @return User's rating for the movie
	 */
	byte ratingFor(int user, short movie){
		int i = getMovieIndex(movie);
		
		while (i < NUMRATINGS && getMovie(i) == movie){
			if (getUser(i) == user)
				return getRating(i);
			i++;
		}
		
		return Byte.MAX_VALUE;
	}
	
	/**
	 *
	 * @param movie
	 * @return A table of (User,Rating) pairs for a given movie.
	 */
	Hashtable<Integer, Byte> getUserRatingsForMovie(short movie){
		Hashtable<Integer, Byte> r = new Hashtable<Integer, Byte>();
		
		int i = getMovieIndex(movie);
		
		while (i < NUMRATINGS && getMovie(i) == movie ){
			r.put(getUser(i), getRating(i));
			i++;
		}
		
		return r;
	}
	
	/**
	 * Find the correlation between two items using rating pairs where (d1[i], d2[i]) are rating pairs.
	 * @param d1
	 * @param d2
	 * @return
	 */
	double pearsonCorrelationCoefficient(Vector<Byte> d1, Vector<Byte> d2){
		if (d1.size() != d2.size() || d1.size() == 0 || d2.size() == 0)
			return Double.NaN;
		
		int n = d1.size();
		double d1m = mean(d1);
		double d2m = mean(d2);
		double d1sd = stdev(d1);
		double d2sd = stdev(d2);
		
		double numerator = 0;
		double denominator = d1sd * d2sd * n;
		
		if (denominator == 0)
			return Double.NaN;
		
		for (int i = 0; i < n; i++){
			double r1 = d1.elementAt(i) - d1m;
			double r2 = d2.elementAt(i) - d2m;
			numerator += r1 * r2;
		}
		
		double unshrunkenPCC = numerator / denominator;
		double shrunkenPCC = unshrunkenPCC * n / (n + ALPHA);
		
		return shrunkenPCC;
	}
	
	/**
	 * Find the standard deviation of a set of data.
	 * @param data
	 * @return Standard deviation of the dataset.
	 */
	double stdev(Vector<Byte> data){
		
		if (data.size() == 0)
			return Double.NaN;
		
		double mean = mean(data);
		double squaredsum = 0;
		
		for (Byte x : data)
			squaredsum += Double.valueOf(x) * Double.valueOf(x);
		
		return Math.sqrt( (squaredsum / data.size()) - (mean * mean) );
	}
	
	/**
	 * Find the mean of a set of data.
	 * @param data
	 * @return Mean of the dataset.
	 */
	double mean(Vector<Byte> data){
		if (data.size() == 0)
			return Double.NaN;
		
		double sum = 0;
		for (Byte x : data)
			sum += x;
		return sum / data.size();
	}
	
	/**
	 * Ensure that files exist, and map all necessary files to memory.
	 * @throws FileNotFoundException
	 */
	void initNetflixStorage(NetflixUserProfileImporter nupi) throws FileNotFoundException{
		// ensure files exist.
		if (!(new File(netflixDataDir + processedDataDir + "ratingsfile.dat")).exists() ||
				!(new File(netflixDataDir + processedDataDir + "usersfile.dat")).exists() ||
				!(new File(netflixDataDir + processedDataDir + "moviesfile.dat")).exists() ||
				!(new File(netflixDataDir + processedDataDir + "movieindexfile.dat")).exists())
			throw new FileNotFoundException();
		
		try {
			if (nupi == null) {
				FileChannel ratingch = new RandomAccessFile(netflixDataDir + processedDataDir + "ratingsfile.dat", "r").getChannel();
				ratingsfile = ratingch.map(FileChannel.MapMode.READ_ONLY, 0, NUMRATINGS);
				ratingch.close();

				FileChannel userch = new RandomAccessFile(netflixDataDir + processedDataDir + "usersfile.dat", "r").getChannel();
				usersfile = userch.map(FileChannel.MapMode.READ_ONLY, 0, NUMRATINGS * 4).asIntBuffer();
				userch.close();

				FileChannel moviech = new RandomAccessFile(netflixDataDir + processedDataDir + "moviesfile.dat", "r").getChannel();
				moviesfile = moviech.map(FileChannel.MapMode.READ_ONLY, 0, NUMRATINGS * 2).asShortBuffer();
				moviech.close();
			} else {
				ratingsfile = nupi.ratingsfile;
				usersfile = nupi.usersfile;
				moviesfile = nupi.moviesfile;
			}

			FileChannel movieindexch = new RandomAccessFile(netflixDataDir + processedDataDir + "movieindexfile.dat", "r").getChannel();
			movieindexfile = movieindexch.map(FileChannel.MapMode.READ_ONLY, 0, (NUMITEMS + 1) * 4).asIntBuffer();
			movieindexch.close();
			
			FileChannel ach = new RandomAccessFile(netflixDataDir + processedDataDir + "amatrixfile.dat", "rw").getChannel();
			amatrixfile = ach.map(FileChannel.MapMode.READ_WRITE, 0, NUMCOMPARISONS * 4).asFloatBuffer();
			ach.close();
			
			FileChannel sch = new RandomAccessFile(netflixDataDir + processedDataDir + "similaritiesfile.dat", "rw").getChannel();
			similaritiesfile = sch.map(FileChannel.MapMode.READ_WRITE, 0, NUMCOMPARISONS * 4).asFloatBuffer();
			sch.close();
			
			FileChannel bch = new RandomAccessFile(netflixDataDir + processedDataDir + "commonusersfile.dat", "rw").getChannel();
			commonusersfile = bch.map(FileChannel.MapMode.READ_WRITE, 0, NUMCOMPARISONS * 2).asShortBuffer();
			bch.close();
			
			FileChannel pch = new RandomAccessFile(netflixDataDir + processedDataDir + "progress.dat", "rw").getChannel();
			progressfile = pch.map(FileChannel.MapMode.READ_WRITE, 0, 4 * 4).asIntBuffer();
			pch.close();
			
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		} catch (IOException ioe) {
			ioe.printStackTrace();
		}
	}
	
	/**
	 * Get the A value from amatrixfile.
	 * @param i
	 * @param j
	 * @return A[i,j]
	 */
	float getA(short i, short j){

		int index = convertTriangularCoordinates(i, j);
		
		return amatrixfile.get(index);
	}
	
	/**
	 * Maps a 2 dimensional triangular matrix to a 1 dimensional array.
	 * @param i
	 * @param j
	 * @return Index of (i,j) in array.
	 */
	int convertTriangularCoordinates(short i, short j){
		/*
		 * maps as follows:
		 * 
		 *  0  1  2  3  4
		 *  x  5  6  7  8
		 *  x  x  9  10 11
		 *  x  x  x  12 13
		 *  x  x  x  x  14
		 *  
		 */
		
		if (i < j){
			// swap values
			short k = i;
			i = j;
			j = k;
		}
		
		int index = 0;
		
		for (int x = 0; x < j; x++){
			index += NUMITEMS - x;
		}
		
		index += i - j;
		
		return index;
	}
	
	/**
	 * Get an item similarity value (correlation) from file. 
	 * @param i
	 * @param j
	 * @return similarity[i,j]
	 */
	float getItemSimilarity(short i, short j){
		/*
		if (i > j)
			return itemSimilarities[i][j];
		else
			return itemSimilarities[j][i];
		 */
		
		int index = convertTriangularCoordinates(i, j);
		
		return similaritiesfile.get(index);
	}
	
	/**
	 * Write an item similarity (correlation) to file.
	 * @param i
	 * @param j
	 * @param value s[i,j] to write.
	 */
	void putItemSimilarity(short i, short j, float value){
		int index = convertTriangularCoordinates(i, j);
		similaritiesfile.put(index, value);
	}
	
	/**
	 * Write A[i,j] to file.
	 * @param i
	 * @param j
	 * @param value A[i,j] to write to file.
	 */
	void putA(short i, short j, float value){
		int index = convertTriangularCoordinates(i, j);
		amatrixfile.put(index, value);
	}
	
	/**
	 * Write the number of users that have rated both movies i and j to file.
	 * @param i Some movie id.
	 * @param j Another movie id.
	 * @param value Number of users who have rated both movies.
	 */
	void putCommonUsers(short i, short j, short value){
		int index = convertTriangularCoordinates(i, j);
		commonusersfile.put(index, value);
	}
	
	/**
	 * Get the number of users that have rated both movies i and j from file.
	 * @param i Some movie id.
	 * @param j Another movie id.
	 * @return Number of users who have rated both movies.
	 */
	short getCommonUsers(short i, short j){
		int index = convertTriangularCoordinates(i, j);
		return commonusersfile.get(index);
	}
	
	/**
	 * Ratings are grouped by movie. Find the starting index in the ratings arrays for some movie.
	 * @param i Some movie to lookup.
	 * @return Starting index in ratings files.
	 */
	int getMovieIndex(short i){
		//return movieIndex[i];
		return movieindexfile.get(i);
	}
	
	/**
	 * For values of A that are not well supported (not many movies in common), shrink them towrad a common mean.
	 * @param startingi If resuming, this is the i index where we left off.
	 * @param startingj If resuming, this is the j index where we left off.
	 * @param numDone If resuming, this is the number of values already shrunken.
	 */
	void shrinkATowardMean(short startingi, short startingj, int numDone){
		// first we need to find the diagonal and nondiagonal mean.
		double sum = 0;
		double nonDiagonalSum = 0;
		
		int numItemsAveraged = 0;
		int nonDiagonalNumItemsAveraged = 0;
		
		for (short i = 0; i < NUMITEMS; i++){
			for (short j = 0; j < NUMITEMS; j++){
				float abarij = getA(i,j);

				if (Float.isNaN(abarij))
					continue;
				
				sum += abarij;
				numItemsAveraged++;
				
				if (i != j){
					nonDiagonalSum += abarij;
					nonDiagonalNumItemsAveraged++;
				}
			}
		}
		
		double average = sum / numItemsAveraged;
		double nonDiagonalAverage = nonDiagonalSum / nonDiagonalNumItemsAveraged;
		
		for (short moviei = startingi; moviei < NUMITEMS; moviei++){
			short moviej = 0;
			if (moviei == startingi)
				moviej = startingj;
			for (; moviej <= moviei; moviej++){
				float abar = getA(moviei, moviej);
				
				if (!Float.isNaN(abar)) {
					short n = getCommonUsers(moviei, moviej);
					
					double avg = nonDiagonalAverage;
					if (moviei == moviej)
						avg = average;

					putA(moviei, moviej, (float) (( (n * abar) + (BETA * avg) ) / (n + BETA)));
				}
				
				numDone++;
				
				if (numDone % 1000 == 0){
					progressfile.put(0, 2);
					progressfile.put(1, moviei);
					progressfile.put(2, moviej);
					progressfile.put(3, numDone);
				}
			}
		}
		
		progressfile.put(0, 3);
	}
	
	/**
	 * Find neighbor movies for active user and movie. 
	 * Neighbors must be rated by active user and be top 20 highest correlated items 
	 * @param user
	 * @param movie
	 * @return Array of movie ids that are neighbors.
	 */
	short[] findNeighborsFor(int user, short movie){
		// build our list of neighbors here.
		Vector<Short> currentNeighbors = new Vector<Short>();
		float minCorrelation = Float.NaN;
		short minCorrelationMovie = -1;
		for (short i = 0; i < NUMITEMS; i++){
			if (i == movie) continue; // dont include a movie as its own neighbor.
			
			float correlation = getItemSimilarity(movie, i);
			//System.out.print("Correlation for movie " + i + " is " + correlation + "...");
			
			// skip undefined correlations.
			if (Float.isNaN(correlation)){
				//System.out.print("but correlation is undefined.\n");
				continue;
			}
			
			// we only want movies the user has rated.
			if (!userHasRated(user, i)){
				//System.out.print("but user has not rated movie.\n");
				continue;
			}
			//System.out.print("and is candidate for adding to neighbors.\n");
			// if we dont have enough neighbors yet, see if we can add.
			if (currentNeighbors.size() < NUMNEIGHBORS){
				
				currentNeighbors.add(i);
				if (minCorrelation == Float.NaN || correlation < minCorrelation){
					minCorrelation = correlation;
					minCorrelationMovie = movie;
				}
			} else {
				// see if this correlation is greater than a neighbors already in our neighborhood.
				if (correlation > minCorrelation) {
					// remove the lowest correlated neighbor, add this movie.
					currentNeighbors.remove(currentNeighbors.indexOf(minCorrelationMovie));
					currentNeighbors.add(i);
					
					minCorrelation = Float.NaN;
					minCorrelationMovie = -1;
					
					// find new lowest correlation in neighbors. 
					for (Short x : currentNeighbors){
						if (minCorrelation == Float.NaN || getItemSimilarity(x, movie) < minCorrelation ){
							minCorrelationMovie = x;
							minCorrelation = getItemSimilarity(x, movie);
						}
					}
				}
			}
			
			
		}
		
		System.out.println("Found " + currentNeighbors.size() + " neighbors.");
		
		short[] neighborArray = new short[currentNeighbors.size()];
		
		// copy into primitive array.
		for (int i = 0; i < currentNeighbors.size(); i++){
			neighborArray[i] = currentNeighbors.elementAt(i);
		}
		
		return neighborArray;
	}
	
	/**
	 * Get a prediction for a movie title and netflix user
	 * @param user
	 * @param title
	 * @return Predicted rating for this user and movie
	 */
	public float getPrediction(int user, String title){
		System.err.println("Entering getPrediction(int,String)");
		int movieid = movieIdLookup.get(title).shortValue();
		System.err.println("movieid for " + title + "=" + movieid);
		Float result = getPrediction(user, (short) movieid);
		System.err.println("Returning " + result);
		return result;
	}
	
	/**
	 * Get a prediction for a movie title and netflix user
	 * @param user
	 * @param title
	 * @return Predicted rating for this user and movie
	 */
	public float getPrediction(int user, short movie){
		short[] neighborItems = findNeighborsFor(user, movie);
		
		if (neighborItems.length == 0){
			System.err.println("No neighbors found for user:" + user + ", movie:" + movie);
			return 0;
		}
		
		ArrayList<DenseVector<Real>> arows = new ArrayList<DenseVector<Real>>();
		ArrayList<Real> blist = new ArrayList<Real>();
		
		for (int i = 0; i < neighborItems.length; i++){
			ArrayList<Real> row = new ArrayList<Real>();
			for (int j = 0; j < neighborItems.length; j++){
				float thisa = Math.abs(getA(neighborItems[i], neighborItems[j]));
				System.out.print(thisa + "\t");
				row.add(Real.valueOf(thisa));
			}
			float thisb = getA(neighborItems[i], movie);
			System.out.println("\t\t" + thisb);
			blist.add(Real.valueOf(thisb));
			arows.add(DenseVector.valueOf(row));
		}
		
		DenseMatrix<Real> currentA = DenseMatrix.valueOf(arows);
		DenseVector<Real> currentb = DenseVector.valueOf(blist);
		
		DenseVector<Real> weights = (DenseVector<Real>) currentA.solve(currentb);
		
		float sum = 0;
		
		for (int i = 0; i < neighborItems.length; i++){
			byte rating = ratingFor(user, neighborItems[i]);
			float weight = weights.get(i).floatValue();
			
			System.out.println("Item: " + neighborItems[i] + "\t weight:" + weight + "\t rating:" + rating);
			
			float x = weight * rating;
			
			if (!Float.isNaN(x))
				sum += x;
		}
		
		if (sum > 5)
			sum = 5;
		if (sum < 0)
			sum = 0;
		
		System.err.println("IBCF.getPrediction: Predicting " + sum);
		
		return sum;
	}
	
	/**
	 * Reads the movie titles from a text file and builds a hashtable to map titles to ids.
	 */
	void importMovieTitles(){
		movieTitles = NetflixUserProfileImporter.readMovieTitlesFromFile();
		// build movie lookup table.
		for (int id = 1; id <= NUMITEMS; id++){
			String title = movieTitles.get(id);
			movieIdLookup.put(title, id);
		}
	}
	
	/**
	 * Prints a message specifying the required read only files for the user's information 
	 */
	static void printMissingFileMessage(){
		System.err.println("Could not find all required files for collaborative filtering prediction.\n" +
				"Expected to find:\n\t" +
				netflixDataDir + processedDataDir + "ratingsfile.dat\n\t" + 
				netflixDataDir + processedDataDir + "moviesfile.dat\n\t" +
				netflixDataDir + processedDataDir + "usersfile.dat\n\t" +
				netflixDataDir + processedDataDir + "movieindexfile.dat");
		System.err.println("You might want to look into running panoply.apps.smartparty.simulation.NetflixConverter to generate these files.");
	}
	
	/**
	 * Provides facility for stand alone precalculation of necessary values (which takes weeks)
	 * Also allows unit testing of prediction making if a user and movie are supplied on the command line.
	 * @param args
	 */
	public static void main(String[] args){
		ItemBasedCollaborativeFilter ibcf = null;
		try{
			ibcf = new ItemBasedCollaborativeFilter();
		} catch (FileNotFoundException fnfe){
			printMissingFileMessage();
			System.exit(1);
		}
		
		if (args.length == 0){
			System.out.println("Done!");
			System.exit(1);
		}
		
		if (args.length != 2){
			System.err.println("Usage: java panoply.apps.smartparty.simulation.ItemBasedCollaborativeFilter <user> <movieid>");
			System.exit(0);
		}
		
		System.out.println(ibcf.getPrediction(Integer.parseInt(args[0]), Short.parseShort(args[1])));
	}
}
