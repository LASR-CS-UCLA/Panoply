package panoply.apps.smartparty.simulation;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.util.Hashtable;
import java.util.Random;
import java.util.Vector;
import java.util.Date;
import panoply.apps.smartparty.MediaMetaData;
import panoply.utils.GiniCoefficient;
import panoply.utils.SortedVector;
import panoply.utils.Statistics;
import panoply.utils.StatisticsException;

public class SmartPartySimulation implements Runnable {
	// static int MEDIAPOOLSIZE = 50; //number of songs at party
	static Integer NUMGUESTS = 12; //generally overridden at command line
	static Integer NUMROOMS = 1;	// also generally overridden at command line
	static int NUMGUESTSONGS = 20;
	static int SONGLENGTH = 3;
	static int PARTYLENGTH = 30; // number of songs in a party
	static double DYNAMISM = 0;
	static Integer ITERATIONS = 150;	//original value for simulating.
	//static Integer ITERATIONS = 15;	//temporary for testing after modifications.
	static double DYNINCR = 0.05;
	static double DIBEGIN = 0.0;
	static double MAXDI = 0.05;
	static int MAXGUESTS = 16;
	static int MINGUESTS = 16;
	static int GUESTINCR = 5;
	static boolean isRunning = true;
	static int VOTE = 0;
	static int MAXSAT = 1;
	static int MAXFAIR = 2;
	static int MAXHYBRID = 3;
	static int TIERVOTE = 4;
	static int ROUNDROBIN = 5;
	static int LOCALVOTE = 6;
	static int GOALBASED = 7;
	static int GROUPCOALESCE = 8;
	
	static int PARTYMODE = VOTE;
	
	// the following are constants for choosing mobility models
	// 
	static final int NOMOVE = 0;	//users do not move once in a room.
	static final int RANDOM = 1;	//users move randomly, without regard to music being played anywhere.
	//the following 2 models utilize MEDIAHISTORYLENGTH and SATTHRESHOLD:
	static final int THRESHOLDRANDOM = 2;	// guests move to random room
	static final int THRESHOLDLEASTCROWDED = 3; // guests move to least crowded room
	static final int THRESHOLDHIGHESTSAT = 4; // guests move to room with highest satisfaction in history (may stay in current room)
	static final int THRESHOLDHIGHESTSATCOMMIT = 5; // guests move to room with highest average satisfaction in history that is not current room.
	static final int THRESHOLDRANDOMPOPWEIGHTED = 6;	//next room chosen at random, but weighted by population in each room. less crowded -> more likely
	static final int VCBASED = 7;	// choose room that contains the VC we are most attracted to, using kevins attraction rules and threshold.
	
	/*
	 * the values for each model were computed through many simulations of 18 and 30 guests 
	 * they are associated with the constants defined above...
	 * 
	 * that is, MEDIAHISTORYLENGTH[THRESHOLDRANDOM] is the media history 
	 * length for the theshold-based random movement model
	 * 
	 * if average sat across last MEDIAHISTORYLENGTH songs drops 
	 * below SATTHRESHOLD, the guest will seek out a new room
	 * 
	 * if GIVEROOMACHANCE, guest will wait in a room for MEDIAHISTORYLENGTH songs
	 * before deciding if their average satisfaction is above SATTHRESHOLD 
	 */
	
	// not final in case they need to be overridden from command line later on
	// i.e. if new mobility models are added and need to be tested with a range of values.
	
	static int MEDIAHISTORYLENGTH[] = {1,1,4,4,2,2,5,1}; // values for each mobility model.
	static double SATTHRESHOLD[] = {0,0,1,1,2.25,2.25,0.5,0}; // values for each mobility model
	
	static final boolean GIVEROOMACHANCE = false; 

	static int MOBILITYMODEL = THRESHOLDHIGHESTSAT; // determines mobility model to be used.
													// generally overridden on command line
	
	static double HYBRIDWEIGHT = 0.0015;
	static int NUMVOTES = 1;
	// sleep rate is statically defined
	static boolean STATICSLEEPRATE = true;
	// do we use separate artist pref vector?
	static boolean USEARTISTINFO = true;
	// is vote proxying enabled?
	static int PROXYINGON = 0;
	static int PROXYCAP = 10;
	
	// is voting coordinated?0
	static boolean COORDINATEVOTE = true;
	
	
	// is vote proxying coordinated?
	static int COORDINATEPROXY = 0;
	// is vote proxying secure?
	static int SECUREPROXYING = 0;
	// attraction threshold to voting coordination spheres
	static double ATTRACTTHRESHOLD = 0.25;
	// are we using a guest db (real data?)
	// static boolean USEGUESTDB = false;
	static boolean USEGUESTDB = true;
	// if we're using an artificial population, we need to know
	
	static int RATINGDECREMENT = 2;
	// Rating will be divided by RATINGINCREMENT*GuestProfile.RATINGBASE each time song is heard.
	// Effectively knocks a song down this many "stars" on a 1-5 star scale each time the song is heard.
	
	/*
	 * Group Dynamics
	 * 
	 */
	// number of separable groups
	static int GGROUPS = 3;
	// number of members in a group
	static int GSIZE = 4;
	// minimum library size
	static int MINLIBRARYSIZE = 100;
	// inside each separable group
	// degree of individual overlap (what fraction of user content overlaps with
	// another with the group)
	static double GOVERLAP = 0.20; // Auto correlation
	static double GLINKCHANCE = 1.0; // chance of link to a group member
	// inter-group overlap
	// fraction of an individual's content that overlaps with members outside
	// the group
	static double IGOVERLAP = 0.0; // overlap with non-group members
	static double IGLINKCHANCE = 1.00; // chance of a link to a non-group
										// member
	/*
	 * Preference Dynamics Shape of user preference curves (in terms of song
	 * graph popularity?) --constant (equal preferences--every) --linear (# of
	 * artists = value) --convex/concave
	 * 
	 * Overlap dynamics
	 */
	/*
	 * 0 is constant 1 is linear X*scaling 2 is polynomial (X^2?) *scaling 3 is
	 * exponential 2^X * scaling
	 * 
	 * 4 is logarithmic ln(x) * scaling is U shaped is hyperbolic (1/log(x))
	 */
	static int PREFERENCESHAPE = 1;
	/*
	 * Artist Dynamics Artist popularity Artist linkages
	 */
	static double ARTISTCHANCE = 0.01; // raw chance of having an artist in
	// isolation of other effects
	static Hashtable<Double, Vector<Double>> gActiveRates = new Hashtable<Double, Vector<Double>>();
	int numGroups;
	int occupiedGroupSlots = 0;
	GuestPool guests;
	Vector groups;
	MediaPool pool; // the pool of all media available at the party
	String fileprefix;
	Number num;
	Random rng = null;
	
	// vectors for storing results of simulation
	Vector<Double>[] rresults;
	Vector<Double>[] rresultssd;
	Vector<Double>[] rmresults;
	Vector<Double>[] rmiquresults;
	Vector<Double>[] rmiqdresults;
	
	Vector<Double>[] rxresults;
	Vector<Double>[] rnresults;
	Vector<Double>[] rsresults;
	Vector<Double>[] presults;
	Vector<Double>[] aresults;
	Vector<Double>[] gcresults;
	Vector<Double>[] gciquresults;
	
	Vector<Double>[] gciqdresults;

	Vector<Double>[] gciresults; //instantaneous fairness
	Vector<Double>[] gciiquresults; //instantaneous fairness
	Vector<Double>[] gciiqdresults; //instantaneous fairness
	
	
	Vector<Double>[] msgresults;
	Vector<Double>[] lmsgresults;
	
	Vector<Double>[][] roompopresults;
	Vector<Double>[][] roomsdresults;
	Vector<Double>[] roomchangeresults;
	Vector<Double>[] roomchangeuresults;
	Vector<Double>[] roomchangedresults;
	
	Vector<Double>[][] roomchangeperroundresults;
	Vector<Double>[][] ratingperroundresults;
	Vector<Double>[][] gcperroundresults;
	public static final boolean USECLIENTFEEDBACK = true;

	public SmartPartySimulation(int numberOfGuests, double dynamism) {
		// initialize();
		// arrays of vectors for storing results are initialized to proper size.
		rresults = new Vector[(int) (1 / DYNINCR)];
		rresultssd = new Vector[(int) (1 / DYNINCR)];
		for (int i = 0; i < 1 / DYNINCR; i++) {
			rresults[i] = new Vector<Double>();
			rresultssd[i] = new Vector<Double>();
		}
		rmresults = new Vector[(int) (1 / DYNINCR)];
		rmiquresults = new Vector[(int) (1 / DYNINCR)];
		rmiqdresults = new Vector[(int) (1 / DYNINCR)];
		
		rsresults = new Vector[(int) (1 / DYNINCR)];
		for (int i = 0; i < 1 / DYNINCR; i++) {
			rmresults[i] = new Vector<Double>();
			rmiquresults[i] = new Vector<Double>();
			rmiqdresults[i] = new Vector<Double>();
			rsresults[i] = new Vector<Double>();
		}
		rxresults = new Vector[(int) (1 / DYNINCR)];
		for (int i = 0; i < 1 / DYNINCR; i++) {
			rxresults[i] = new Vector<Double>();
		}
		rnresults = new Vector[(int) (1 / DYNINCR)];
		for (int i = 0; i < 1 / DYNINCR; i++) {
			rnresults[i] = new Vector<Double>();
		}
		presults = new Vector[(int) (1 / DYNINCR)];
		for (int i = 0; i < 1 / DYNINCR; i++) {
			presults[i] = new Vector<Double>();
		}
		aresults = new Vector[(int) (1 / DYNINCR)];
		gcresults = new Vector[(int) (1 / DYNINCR)];
		gciquresults = new Vector[(int) (1 / DYNINCR)];
		gciqdresults = new Vector[(int) (1 / DYNINCR)];
	
		gciresults = new Vector[(int) (1 / DYNINCR)];
		gciiquresults = new Vector[(int) (1 / DYNINCR)];
		gciiqdresults = new Vector[(int) (1 / DYNINCR)];
	
		
		msgresults = new Vector[(int) (1 / DYNINCR)];
		lmsgresults = new Vector[(int) (1 / DYNINCR)];
		
		// we need an index for each room to store average room population 
		roompopresults = new Vector[(int) (1 / DYNINCR)][NUMROOMS];
		
		roomchangeresults = new Vector[(int) (1 / DYNINCR)];
		roomchangeuresults = new Vector[(int) (1 / DYNINCR)];
		roomchangedresults = new Vector[(int) (1 / DYNINCR)];
		
		// need an index for each round
		// stores statistics on per round basis
		// an average value is found for all round ones, all round twos, etc.
		ratingperroundresults = new Vector[(int) (1 / DYNINCR)][PARTYLENGTH];	// average satisfaction
		gcperroundresults = new Vector[(int) (1 / DYNINCR)][PARTYLENGTH];	// average instantaneous fairness
		roomchangeperroundresults = new Vector[(int) (1 / DYNINCR)][PARTYLENGTH];	// average room changes per guest
		roomsdresults = new Vector[(int) (1 / DYNINCR)][PARTYLENGTH];	//this vector stores the standard deviation in room population for a round.
		
		// now the actual vectors are initialized
		for (int i = 0; i < 1 / DYNINCR; i++) {
			aresults[i] = new Vector<Double>();
			gcresults[i] = new Vector<Double>();
			
			gciquresults[i] = new Vector<Double>();
			gciqdresults[i] = new Vector<Double>();
			
			gciresults[i] = new Vector<Double>();
			gciiquresults[i] = new Vector<Double>();
			gciiqdresults[i] = new Vector<Double>();
			
			msgresults[i] = new Vector<Double>();
			lmsgresults[i] = new Vector<Double>();
			
			for (int room = 0; room < NUMROOMS; room++)
				roompopresults[i][room] = new Vector<Double>();
			
			for (int round = 0; round < PARTYLENGTH; round++){
				ratingperroundresults[i][round] = new Vector<Double>();
				roomchangeperroundresults[i][round] = new Vector<Double>();
				gcperroundresults[i][round] = new Vector<Double>();
				roomsdresults[i][round] = new Vector<Double>();
			}
			
			roomchangeresults[i] = new Vector<Double>();
			roomchangeuresults[i] = new Vector<Double>();
			roomchangedresults[i] = new Vector<Double>();
		}
	}

	public boolean initialize() {
		pool = new MediaPool();
		//rng.setSeed(System.currentTimeMillis());
		if(rng == null) {
			rng = new Random();
			rng.setSeed(100);
		}
		
		
		// necessary, since initialization happens before command line parsing...
		// if number of rooms has changed, arrays dependent on NUMROOMS must be reinitialized to proper size
		if (roompopresults[0].length != NUMROOMS){
			// NUMROOMS passed on command line was different from when smartpartysimulation was created
			// updating
			roompopresults = new Vector[(int) (1 / DYNINCR)][NUMROOMS];
			for (int i = 0; i < 1 / DYNINCR; i++)
				for (int room = 0; room < NUMROOMS; room++)
					roompopresults[i][room] = new Vector<Double>();
		}
			
		
		try {
			guests = new GuestPool(NUMGUESTS, pool);
			// System.out.println("Song Overlap: " +
			// guests.calculateSongOverlap());
			// System.out.println("Artist Overlap: " +
			// guests.calculateArtistOverlap());
			// System.out.println(GuestProfile.fives + " " + GuestProfile.fours
			// + " " + GuestProfile.threes + " " + GuestProfile.twos + " " +
			// GuestProfile.ones);
		} catch (GuestException ge) {
			return false;
		}
		return true;
	}

	public void run() {
		Statistics vcsstats = new Statistics();
		for (int numGuests = MINGUESTS; numGuests <= MAXGUESTS; numGuests += GUESTINCR) {
			System.err.print("Rooms=" + NUMROOMS + " Guests=" + numGuests + " ");
			for (int dyn = (int) (DIBEGIN / DYNINCR); dyn < MAXDI / DYNINCR; dyn++) {
				NUMGUESTS = numGuests;
				DYNAMISM = dyn * DYNINCR;
				Statistics powerStats = new Statistics();
				Statistics ratingStats = new Statistics();
				Statistics medRatingStats = new Statistics();
				Statistics medIQURatingStats = new Statistics();
				Statistics medIQDRatingStats = new Statistics();
				
				Statistics minRatingStats = new Statistics();
				Statistics maxRatingStats = new Statistics();
				Statistics sumRatingStats = new Statistics();
				Statistics availabilityStats = new Statistics();
				Statistics gcStats = new Statistics();
				Statistics gcIQUStats = new Statistics();
				Statistics gcIQDStats = new Statistics();
				
				Statistics gciStats = new Statistics();
				Statistics gciIQUStats = new Statistics();
				Statistics gciIQDStats = new Statistics();
				
				Statistics msgStats = new Statistics();
				Statistics lmsgStats = new Statistics();
				
				Statistics roomchangeStats = new Statistics();
				
				// find the mean satisfaction for each round i in all party iterations.
				// example: we want the average satisfaction for round 1 in every party, round 2 in every party, etc.
				Statistics ratingPerRoundStats[] = new Statistics[PARTYLENGTH];
				for (int i = 0; i < PARTYLENGTH; i++)
					ratingPerRoundStats[i]= new Statistics();
				
				// find the mean satisfaction for each round i in all party iterations.				
				Statistics gcPerRoundStats[] = new Statistics[PARTYLENGTH];
				for (int i = 0; i < PARTYLENGTH; i++)
					gcPerRoundStats[i] = new Statistics();
				
				// find the mean room changes for each round i in all party iterations.
				// used to find out if party "stabilizes" and if so, after how many rounds.
				Statistics roomChangePerRoundStats[] = new Statistics[PARTYLENGTH];
				for (int i = 0; i < PARTYLENGTH; i++)
					roomChangePerRoundStats[i] = new Statistics();
				
				// track stats on populations of each room.
				Statistics roomPopStats[] = new Statistics[NUMROOMS];
				for (int room = 0; room < NUMROOMS; room++)
					roomPopStats[room] = new Statistics();
				
				Statistics roomPopStDevStats[] = new Statistics[PARTYLENGTH];
				for (int i = 0; i < PARTYLENGTH; i++)
					roomPopStDevStats[i] = new Statistics();
				
				System.err.print(DYNAMISM + ":");
				Date startDate = new Date();
				
				for (int j = 0; j < ITERATIONS; j++) {
					System.err.print("Iter: " + j + "\n");
					
					// estimate remaining time left in simulation
					if (j > 0){
						Date currentDate = new Date();
						
						long msecsElapsed = currentDate.getTime() - startDate.getTime();
						long msecsPerIteration = msecsElapsed / j;
						int iterationsLeft = ITERATIONS - j;
						long msecsRemaining = iterationsLeft * msecsPerIteration;
						
						long secsRemaining = msecsRemaining / 1000;
						long secs = secsRemaining % 60;
						long minsRemaining = secsRemaining / 60;
						long mins = minsRemaining % 60;
						long hrs = minsRemaining / 60;
						
						System.err.println("Time remaining: " + hrs + "hours, " + mins + " minutes, " + secs + " seconds");
					}
					
					while (!initialize()) {
						// System.out.println("initialization failed ");
					}
					// regenerate guests if necessary
					guests.regenerate();
					for (int i = 0; i < NUMGUESTS; i++)
						System.out.println("MaxRating for guest "
								+ i
								+ " is "
								+ guests.guests[i].prefVector.elementAt(0).getRating());
					// System.out.println(NUMGUESTS + ","+DYNAMISM+","+j);
					for (int i = 0; i < PARTYLENGTH; i++) {
						boolean playedSong = false;
						
						if (i == 0)
							guests.runOneIter(false);	// guests dont move in first round.
						else
							guests.runOneIter(true);
						// update preferences, dynamics
						// select proxies
						// voting should be handled here?
						// guests move around.
						
						// song is selected and played.
						while (!playedSong) {
							Vector<MediaMetaData> songs = guests.pickSong();
							// System.err.print("/");
							// if(guests.isMediaAvailable(song)) {
							for (int ithRoom = 0; ithRoom < NUMROOMS; ithRoom++)
								System.out.println("Playing song " + songs.elementAt(ithRoom) + " in room " + ithRoom);
							// Media available
							guests.playSong(songs);
							
							// print instantaneous fairness for this round
							System.out.println("GC: "  + guests.getInstantRatingGC());
							
							// gather statistics on instantaneous fairness over entire party
							gciStats.add(guests.getInstantRatingGC());
							
							guests.printRoomPopulations();
							guests.printInstantRatingGCPerRoom();
							playedSong = true;
							// System.err.println("\\");
							/*
							 * } else { System.out.println("Skipping song " +
							 * song); //Media unavailable guests.skipSong(song);
							 *  }
							 */
						}
						
						// track round by round data for satisfaction, fairness, room changes.
						ratingPerRoundStats[i].add(guests.getLastRoundMeanRating());
						gcPerRoundStats[i].add(guests.getInstantRatingGC());
						roomChangePerRoundStats[i].add(guests.getLastRoundRoomChangesPerGuest());
						roomPopStDevStats[i].add(guests.getRoomPopulationStDev());

						/*GiniCoefficient gc = new GiniCoefficient();
						for (int i = 0; i < numGuests; i++) {
							// System.out.println("Guest " + i + " total sat: "
							// + guests.getRatingInfo(i));
							gc.add(guests.getRatingInfo(i));
						}
						gcStats.add(gc.getCoef());
						*/
					} 
					
					// gather end of iteration statistics.
					try {
						powerStats.add(guests.getPowerInfo().average());
						Statistics guestRating = guests.getRatingInfo();
						ratingStats.add(guestRating.average());
						// System.err.println(guestRating.median());
						// guestRating.dumpSamples();
						medRatingStats.add(guestRating.getData());
						//medIQURatingStats.add(guestRating.seventyFifthQuartile());
						//medIQDRatingStats.add(guestRating.twentyFifthQuartile());
						minRatingStats.add(guestRating.min());
						maxRatingStats.add(guestRating.max());
						sumRatingStats.add(guestRating.sum());
						availabilityStats.add(guests.getAvailabilityInfo().average()
								/ guests.songCount);
						// System.out.println(numGuests
						// +","+dyn*DYNINCR+","+j+","+guests.getRatingInfo().average());
						msgStats.add(guests.getMaxMessageCount());
						lmsgStats.add(guests.getLocMessageCount());
						
						int roomChangeSum = 0;
						for (int i = 0; i < NUMGUESTS; i++)
							roomChangeSum += guests.guests[i].numRoomChanges;
						roomchangeStats.add(roomChangeSum / NUMGUESTS);
						
						// Record the GiniCoefficient
						GiniCoefficient gc = new GiniCoefficient();
						for (int i = 0; i < numGuests; i++) {
							// System.out.println("Guest " + i + " total sat: "
							// + guests.getRatingInfo(i));
							gc.add(guests.getRatingInfo(i));
						}
						gcStats.add(gc.getCoef());
						
						for (int room = 0; room < NUMROOMS; room++){
							roomPopStats[room].add(guests.roomPopStats[room].average());
						}
						
						
						vcsstats.add(guests.vcs.size());
						System.out.println("This GC: " + gc.getCoef()
								+ ", rating: " + guestRating.average()
								+ ", # of VCS  " + guests.vcs.size()
								+ ", # of lmsgs: " + guests.getLocMessageCount());
						System.out.println("Average GC: " + gcStats.average()
								+ ", avg rating: " + ratingStats.average()
								+ ", # of VCS  " + vcsstats.average()
								+ ", median # of lmsgs: " + lmsgStats.median());
						System.out.println("GC (instant): " + gciStats.median());
					} catch (StatisticsException se) {
						se.printStackTrace();
					}
					// guests.printRatingInfo();
					// guests.printPowerInfo();
				}// end of single sim iteration
				System.err.println();
				
				//output elapsed time for this simulation
				Date currentDate = new Date();
				
				long msecsElapsed = currentDate.getTime() - startDate.getTime();
								
				long secsElapsed = msecsElapsed / 1000;
				long secs = secsElapsed % 60;
				long minsElapsed = secsElapsed / 60;
				long mins = minsElapsed % 60;
				long hrs = minsElapsed / 60;
				
				System.err.println("Total time elapsed: " + hrs + "hours, " + mins + " minutes, " + secs + " seconds");
				
				/*
				 * record statistics for this dynamism increment
				 */
				try {
					rresults[dyn].add(ratingStats.average());
					rresultssd[dyn].add(ratingStats.stdev());
					rmresults[dyn].add(medRatingStats.median());
					rmiquresults[dyn].add(medRatingStats.seventyFifthQuartile());
					rmiqdresults[dyn].add(medRatingStats.twentyFifthQuartile());
					rxresults[dyn].add(maxRatingStats.average());
					rnresults[dyn].add(minRatingStats.average());
					rsresults[dyn].add(sumRatingStats.average());
					aresults[dyn].add(availabilityStats.average()
							/ guests.songCount);
					presults[dyn].add(powerStats.average());
					gcresults[dyn].add(gcStats.median());
					gciquresults[dyn].add(gcStats.seventyFifthQuartile());
					gciqdresults[dyn].add(gcStats.twentyFifthQuartile());
					gciresults[dyn].add(gciStats.median());
					gciiquresults[dyn].add(gciStats.seventyFifthQuartile());
					gciiqdresults[dyn].add(gciStats.twentyFifthQuartile());
					msgresults[dyn].add(msgStats.median());
					lmsgresults[dyn].add(lmsgStats.median());
					
					// compute and store median values for per-round statistics 
					for (int round = 0; round < PARTYLENGTH; round++){
						double roomChangePerRoundMedian = roomChangePerRoundStats[round].median();
						double ratingPerRoundMedian = ratingPerRoundStats[round].median();
						double gcPerRoundMedian = gcPerRoundStats[round].median();
						double roomPopStDevMedian = roomPopStDevStats[round].median();
						roomchangeperroundresults[dyn][round].add(roomChangePerRoundMedian);
						ratingperroundresults[dyn][round].add(ratingPerRoundMedian);
						gcperroundresults[dyn][round].add(gcPerRoundMedian);
						roomsdresults[dyn][round].add(roomPopStDevMedian);
					}
					
					// for each room, gather room population results
					for (int room = 0; room < NUMROOMS; room++){
						double k = roomPopStats[room].median();
						roompopresults[dyn][room].add(k);
					}
					
					roomchangeresults[dyn].add(roomchangeStats.median());
					roomchangeuresults[dyn].add(roomchangeStats.seventyFifthQuartile());
					roomchangedresults[dyn].add(roomchangeStats.twentyFifthQuartile());
					
				} catch (StatisticsException se) {
					se.printStackTrace();
				}
			}// end of dynamic increment
		}
		try {
			// open output files for results.
			FileWriter aw = new FileWriter(fileprefix + "-avail");
			FileWriter rw = new FileWriter(fileprefix + "-rating-avg");
			FileWriter rxw = new FileWriter(fileprefix + "-rating-max");
			FileWriter rnw = new FileWriter(fileprefix + "-rating-min");
			FileWriter rmw = new FileWriter(fileprefix + "-rating-med");
			FileWriter rsw = new FileWriter(fileprefix + "-rating-sum");
			FileWriter pw = new FileWriter(fileprefix + "-power");
			FileWriter gcw = new FileWriter(fileprefix + "-gc");
			FileWriter gciw = new FileWriter(fileprefix + "-gci");
			FileWriter msgw = new FileWriter(fileprefix + "-msgs");
			FileWriter lmsgw = new FileWriter(fileprefix + "-lmsgs");
			FileWriter roomw = new FileWriter(fileprefix + "-room-pop");
			FileWriter roomcw = new FileWriter(fileprefix + "-room-changes");
			FileWriter roomcprw = new FileWriter(fileprefix + "-room-changes-per-round");
			FileWriter ratingprw = new FileWriter(fileprefix + "-rating-per-round");
			FileWriter gcprw = new FileWriter(fileprefix + "-gc-per-round");
			FileWriter sumw = new FileWriter(fileprefix + "-summary");
			FileWriter rsdw = new FileWriter(fileprefix + "-room-population-stdev-per-round");
			FileWriter lsumw = new FileWriter(fileprefix + "-long-summary");
			
			rw.write("#" + "Iterations: " + ITERATIONS + ", DynIncr: "
					+ DYNINCR + ", MinGuests: " + MINGUESTS + ", MaxGuests: "
					+ MAXGUESTS + ", GuestIncr: " + GUESTINCR
					+ ", PartyLength: " + PARTYLENGTH 
					+ ", NumRooms: " + NUMROOMS + "\n");
			rw.write("# Proxying on: " + PROXYINGON + " Decay Rate: "
					+ Guest.PREFDECAYRATE + " UseArtistInfo: " + USEARTISTINFO
					+ "\n");
			rw.write("#VCS " + vcsstats.average() + " GOVERLAP : " + GOVERLAP
					+ " IGOVERLAP : " + IGOVERLAP + "Preference Shape: "
					+ PREFERENCESHAPE + "\n");
			for (int i = (int) (DIBEGIN / DYNINCR); i < MAXDI / DYNINCR; i++) {
				aw.write(i * DYNINCR + " ");
				rw.write(i * DYNINCR + " ");
				rxw.write(i * DYNINCR + " ");
				rnw.write(i * DYNINCR + " ");
				rmw.write(i * DYNINCR + " ");
				rsw.write(i * DYNINCR + " ");
				pw.write(i * DYNINCR + " ");
				gcw.write(i * DYNINCR + " ");
				gciw.write(i * DYNINCR + " ");
				
				msgw.write(i * DYNINCR + " ");
				lmsgw.write(i * DYNINCR + " ");
				roomw.write(i * DYNINCR + " ");
				roomcw.write(i * DYNINCR + " ");
				for (int c = 0; c < aresults[i].size(); c++) {
					
					aw.write(aresults[i].elementAt(c) + " ");
					rw.write(rresults[i].elementAt(c) + " "
							+ rresultssd[i].elementAt(c));
					rxw.write(rxresults[i].elementAt(c) / PARTYLENGTH + " ");
					rnw.write(rnresults[i].elementAt(c) / PARTYLENGTH + " ");
					rmw.write(rmresults[i].elementAt(c) + " " 
							+ rmiquresults[i].elementAt(c) + " "
							+ + rmiqdresults[i].elementAt(c));
					rsw.write(rsresults[i].elementAt(c) + " ");
					pw.write(presults[i].elementAt(c) + " ");
					gcw.write(gcresults[i].elementAt(c) + " "
							+ gciquresults[i].elementAt(c) + " "
							+ gciqdresults[i].elementAt(c));
					gciw.write(gciresults[i].elementAt(c) + " "
							+ gciiquresults[i].elementAt(c) + " "
							+ gciiqdresults[i].elementAt(c));
					msgw.write(msgresults[i].elementAt(c) + " ");
					lmsgw.write(lmsgresults[i].elementAt(c) + " ");
					
					// write some headers so the user knows what they're looking at in the output
					roomcprw.write("# Average probability that a guest moves in each round, starting at round 1.\n");
					ratingprw.write("# Average satisfaction per user for each round, starting at round 1.\n");
					gcprw.write("# Average instantaneous fairness for each round, starting at round 1.\n");
					rsdw.write("# Median of standard deviations among room populations for each round, starting at round 1.\n");
					// write out per-round statistics, newline separated.
					for (int round = 0; round < PARTYLENGTH; round++){
						
						roomcprw.write(roomchangeperroundresults[i][round].elementAt(c).toString() + '\n');
						ratingprw.write(ratingperroundresults[i][round].elementAt(c).toString() + '\n');
						gcprw.write(gcperroundresults[i][round].elementAt(c).toString() + '\n');
						rsdw.write(roomsdresults[i][round].elementAt(c).toString() + '\n');
					}
					
					// write out room population stats
					double roomPopSum = 0;
					for (int room = 0; room < NUMROOMS; room++)
						roomPopSum += roompopresults[i][room].elementAt(c);
					
					roomw.write("\nAvg: " + roomPopSum/NUMROOMS + " ");
					
					for (int room = 0; room < NUMROOMS; room++){
						roomw.write("\nRoom " + room + ": " + roompopresults[i][room].elementAt(c) + " ");	
					}
					
					
					roomcw.write(roomchangeresults[i].elementAt(c) + " ");
					
					// write out comma separated summary file.
					// handy for quick spreadsheet imports!
					
					// compute string to print for song selection mode
					String voteType;
					if (PARTYMODE == VOTE){
						if (COORDINATEVOTE)
							voteType = "CoordinatedVote";
						else
							voteType = "Vote";
					}
					else if (PARTYMODE == TIERVOTE) voteType = "Tiervote";
					else if (PARTYMODE == ROUNDROBIN) voteType = "RoundRobin";
					else if (PARTYMODE == MAXSAT) voteType = "Maxsat";
					else if (PARTYMODE == MAXFAIR) voteType = "Maxfair";
					else if (PARTYMODE == MAXHYBRID) voteType = "Maxhybrid";
					else if (PARTYMODE == LOCALVOTE) voteType = "Localvote";
					else if (PARTYMODE == GOALBASED) voteType = "GoalBased";
					else if (PARTYMODE == GROUPCOALESCE) voteType = "GroupCoalesce";
					else voteType = "";
					
					// compute string to print for mobility model in use
					String mobilityModelType = "";
					if (MOBILITYMODEL == NOMOVE) mobilityModelType = "NOMOVE";
					else if (MOBILITYMODEL == RANDOM) mobilityModelType = "RANDOM";
					else if (MOBILITYMODEL == THRESHOLDRANDOM) mobilityModelType = "THRESHOLDRANDOM";
					else if (MOBILITYMODEL == THRESHOLDLEASTCROWDED) mobilityModelType = "THRESHOLDLEASTCROWDED";
					else if (MOBILITYMODEL == THRESHOLDHIGHESTSAT) mobilityModelType = "THRESHOLDHIGHESTSAT";
					else if (MOBILITYMODEL == THRESHOLDHIGHESTSATCOMMIT) mobilityModelType = "THRESHOLDHIGHESTSATCOMMIT";
					else if (MOBILITYMODEL == THRESHOLDRANDOMPOPWEIGHTED) mobilityModelType = "THRESHOLDRANDOMPOPWEIGHTED";
					else if (MOBILITYMODEL == VCBASED) mobilityModelType = "VCBASED";

					// write out header defining fields in summary
					sumw.write("# Format for summary is as follows:\n" +
							"Prefix,Iterations,Guests,Rooms,Selection,Mobility Model,Threshold,HistoryLength,Avg Sat,Avg Sat StDev,Sat Median,Sat 75th,Sat 25th,GC,GC 75th,GC 25th,GCI,GCI 75th,GCI 25th,Room Changes/Guest,RC/G 75th,RC/G 25th,Avg Room Pop\n");
					
					// write out summary information.
					sumw.write(fileprefix);
					sumw.write(',');
					sumw.write(ITERATIONS.toString());
					sumw.write(',');
					sumw.write(NUMGUESTS.toString());
					sumw.write(',');
					sumw.write(NUMROOMS.toString());
					sumw.write(',');
					sumw.write(voteType + ',' + mobilityModelType + ','
							+ SATTHRESHOLD[MOBILITYMODEL] + ',' + MEDIAHISTORYLENGTH[MOBILITYMODEL] + ','
							+ rresults[i].elementAt(c) + ',' 
							+ rresultssd[i].elementAt(c) + ','
							+ rmresults[i].elementAt(c) + ',' 
							+ rmiquresults[i].elementAt(c) + ','
							+ rmiqdresults[i].elementAt(c) + ','
							+ gcresults[i].elementAt(c) + ',' 
							+ gciquresults[i].elementAt(c) + ','
							+ gciqdresults[i].elementAt(c) + ','
							+ gciresults[i].elementAt(c) + ','
							+ gciiquresults[i].elementAt(c) + ','
							+ gciiqdresults[i].elementAt(c) + ','
							+ roomchangeresults[i].elementAt(c) + ','
							+ roomchangeuresults[i].elementAt(c) + ','
							+ roomchangedresults[i].elementAt(c) + ','
							+ roomPopSum / NUMROOMS);
					
					// end summary writing
					
					// use the summary data again in the long summary
					// the long summary contains round by round information as well
					lsumw.write("# Format for summary is as follows:\n" +
					"Prefix,Iterations,Guests,Rooms,Selection,Mobility Model,Threshold,HistoryLength,Avg Sat,Avg Sat StDev,Sat Median,Sat 75th,Sat 25th,GC,GC 75th,GC 25th,GCI,GCI 75th,GCI 25th,Room Changes/Guest,RC/G 75th,RC/G 25th,Avg Room Pop\n");
					lsumw.write(fileprefix);
					lsumw.write(',');
					lsumw.write(ITERATIONS.toString());
					lsumw.write(',');
					lsumw.write(NUMGUESTS.toString());
					lsumw.write(',');
					lsumw.write(NUMROOMS.toString());
					lsumw.write(',');
					lsumw.write(voteType + ',' + mobilityModelType + ','
							+ SATTHRESHOLD[MOBILITYMODEL] + ',' + MEDIAHISTORYLENGTH[MOBILITYMODEL] + ','
							+ rresults[i].elementAt(c) + ',' 
							+ rresultssd[i].elementAt(c) + ','
							+ rmresults[i].elementAt(c) + ',' 
							+ rmiquresults[i].elementAt(c) + ','
							+ rmiqdresults[i].elementAt(c) + ','
							+ gcresults[i].elementAt(c) + ',' 
							+ gciquresults[i].elementAt(c) + ','
							+ gciqdresults[i].elementAt(c) + ','
							+ gciresults[i].elementAt(c) + ','
							+ gciiquresults[i].elementAt(c) + ','
							+ gciiqdresults[i].elementAt(c) + ','
							+ roomchangeresults[i].elementAt(c) + ','
							+ roomchangeuresults[i].elementAt(c) + ','
							+ roomchangedresults[i].elementAt(c) + ','
							+ roomPopSum / NUMROOMS);
					lsumw.write("\n\n");
					
					lsumw.write("Round,Rating,GC,RoomChanges/Guest,RoomPop StDev\n");
					for(int round = 0; round < PARTYLENGTH; round++){
						lsumw.write( (round+1) + ",");
						lsumw.write(ratingperroundresults[i][round].elementAt(c).toString() + ",");
						lsumw.write(gcperroundresults[i][round].elementAt(c).toString() + ",");
						lsumw.write(roomchangeperroundresults[i][round].elementAt(c).toString() + ",");
						lsumw.write(roomsdresults[i][round].elementAt(c).toString() + '\n');
					}
					
				}
				aw.write("\n");
				rw.write("\n");
				rxw.write("\n");
				rnw.write("\n");
				rmw.write("\n");
				rsw.write("\n");
				pw.write("\n");
				gcw.write("\n");
				gciw.write("\n");
				msgw.write("\n");
				lmsgw.write("\n");
				roomw.write("\n");
				roomcw.write("\n");
				roomcprw.write("\n");
				ratingprw.write("\n");
				gcprw.write("\n");
				sumw.write("\n");
				rsdw.write("\n");
				lsumw.write("\n");
			}
			
			// dont forget to close files or else they aren't written to disk...
			aw.close();
			rw.close();
			rxw.close();
			rnw.close();
			rmw.close();
			rsw.close();
			pw.close();
			gcw.close();
			gciw.close();
			msgw.close();
			lmsgw.close();
			roomw.close();
			roomcw.close();
			roomcprw.close();
			ratingprw.close();
			gcprw.close();
			sumw.close();
			rsdw.close();
			lsumw.close();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static void main(String args[]) {
		SmartPartySimulation sps = null;
		sps = new SmartPartySimulation(NUMGUESTS, DYNAMISM);
		if (args.length < 1) {
			System.err.println("usage: <program> <sim output prefix>");
			System.err.println("optional parameters (in order):");
			System.err.println("   <song selection mode: [true|false|rr] >");
			System.err.println("   <number of guests>");
			System.err.println("   <number of rooms>");
			System.err.println("   <mobility model [0-6] >");
			System.err.println("   <attract threshold>");
			System.err.println("   <GOVERLAP>");
			System.err.println("   <IGOVERLAP>");
			System.err.println("   <preference shape>");
			System.err.println("To specify an optional parameter, all parameters before it must also be specified.");
			System.err.println("Run in same directory as lastfm/users/" + GuestPool.userDb);
			System.err.println("Last.fm profile data is located in Panoply CVS under resources/smartparty/simulation/lastfm.tar.gz");
			System.exit(0);
		}
		sps.fileprefix = args[0];
		if (args.length > 1) {
			if (args[1].equals("true"))
				SmartPartySimulation.COORDINATEVOTE = true;
			else if (args[1].equals("false"))
				SmartPartySimulation.COORDINATEVOTE = false;
			else if (args[1].equals("rr")) {
				SmartPartySimulation.COORDINATEVOTE = false;
				SmartPartySimulation.PARTYMODE = SmartPartySimulation.ROUNDROBIN;
			}
			else if (args[1].equals("localvote")){
				SmartPartySimulation.COORDINATEVOTE = true;
				SmartPartySimulation.PARTYMODE = SmartPartySimulation.LOCALVOTE;
			}
			else if (args[1].equals("goalbased")){
				SmartPartySimulation.COORDINATEVOTE = true;
				SmartPartySimulation.PARTYMODE = SmartPartySimulation.GOALBASED;
			}
			else if (args[1].equals("groupcoalesce")){
				SmartPartySimulation.COORDINATEVOTE = true;
				SmartPartySimulation.PARTYMODE = SmartPartySimulation.GROUPCOALESCE;
			}
			// System.err.println("|"+args[1]+"|");
			//if (!SmartPartySimulation.COORDINATEVOTE)
			//	SmartPartySimulation.ITERATIONS = 50;
		}
		if(args.length > 2) {
			SmartPartySimulation.MINGUESTS = Integer.parseInt(args[2]);
			SmartPartySimulation.MAXGUESTS = Integer.parseInt(args[2]);
		}
		if (args.length > 3) {
			SmartPartySimulation.NUMROOMS = Integer.parseInt(args[3]);
		}
		if (args.length > 4) {
			SmartPartySimulation.MOBILITYMODEL = Integer.parseInt(args[4]);
		}
		if (args.length > 5) {
			SmartPartySimulation.ATTRACTTHRESHOLD = Double.parseDouble(args[5]);
		}
		if (args.length > 6) {
			SmartPartySimulation.GOVERLAP = Double.parseDouble(args[6]);
			SmartPartySimulation.IGOVERLAP = Double.parseDouble(args[7]);
		}
		if (args.length > 8) {
			SmartPartySimulation.PREFERENCESHAPE = Integer.parseInt(args[8]);
		}

		new Thread(sps).start();
	}
}
