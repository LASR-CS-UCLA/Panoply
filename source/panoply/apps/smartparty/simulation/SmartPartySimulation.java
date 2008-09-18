package panoply.apps.smartparty.simulation;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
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
	
	/**
	 * Number of guests in each iteration of the party. Generally overridden at the command line. 
	 */
	static Integer NUMGUESTS = 12; 
	
	/**
	 * Number of rooms in the party. Generally overridden at the command line.
	 */
	static Integer NUMROOMS = 1;
	static int NUMGUESTSONGS = 20;
	static int SONGLENGTH = 3;
	
	/**
	 * The number of songs to be played in each party iteration.
	 */
	static int PARTYLENGTH = 30;
	static double DYNAMISM = 0;
	
	/**
	 * The number of iterations to run using these settings. 
	 * Each iteration will have a random group of guests with a random subset of their available media. 
	 */
	//static Integer ITERATIONS = 150;	//original value for simulating.
	static Integer ITERATIONS = 25;	//temporary for testing after modifications.
	static double DYNINCR = 0.05;
	static double DIBEGIN = 0.0;
	static double MAXDI = 0.05;
	static int MAXGUESTS = 16;
	static int MINGUESTS = 16;
	static int GUESTINCR = 5;
	static boolean isRunning = true;
	
	/**
	 * Voting song selection. May or may not use {@link #COORDINATEVOTE}.
	 * {@link #PARTYMODE} constant. 
	 * @see GuestPool#updateCommunalPrefsVote(int)
	 */
	static int VOTE = 0;
	
	/**
	 * Oracular song selection to maximize satisfaction. 
	 * {@link #PARTYMODE} constant.
	 */
	static int MAXSAT = 1;
	
	/**
	 * Oracular song selection to maximize fairness. 
	 * {@link #PARTYMODE} constant.
	 * @see GuestPool#updateCommunalPrefsMaxFair()
	 */
	static int MAXFAIR = 2;
	
	/**
	 * Oracular song selection to compromise between max satisfaction and max fairness. 
	 * {@link #PARTYMODE} constant.
	 * @see GuestPool#updateCommunalPrefsMaxHybrid()
	 */
	static int MAXHYBRID = 3;
	
	/**
	 * Tiered voting song selection. 
	 * {@link #PARTYMODE} constant.
	 * @see GuestPool#updateCommunalPrefsVoteTiered(int) 
	 */
	static int TIERVOTE = 4;
	
	/**
	 * Round robin song selection. 
	 * {@link #PARTYMODE} constant.
	 * @see GuestPool#updateCommunalPrefsRoundRobin()
	 */
	static int ROUNDROBIN = 5;
	
	/**
	 * Coordinated voting with local song votes. 
	 * {@link #PARTYMODE} constant.
	 * @see GuestPool#updateCommunalPrefsVoteLocal(int)
	 */
	static int LOCALVOTE = 6;
	
	/**
	 * Goal based coordinated song selection. 
	 * {@link #PARTYMODE} constant.
	 * @see GuestPool#updateCommunalPrefsGoalBased()
	 */
	static int GOALBASED = 7;
	
	/**
	 * Group coalesce coordinated song selection. {@link #PARTYMODE} constant.
	 * @see GuestPool#updateCommunalPrefsCoalesceGroups()
	 */
	static int GROUPCOALESCE = 8;
	
	/**
	 * Voting song selection. Guests only vote if they have a preference above {@link #STRONGPREFVOTETHRESHOLD}. 
	 * {@link #PARTYMODE} constant.
	 */
	static int STRONGPREFVOTE = 9;
	
	/**
	 * Guests are chosen at random to dictate songs played at the party.
	 * {@link #PARTYMODE} constant.
	 * @see GuestPool#updateCommunalPrefsRandomDJ()
	 */
	static int RANDOMDJ = 10;
	
	/**
	 * Guests nominate a playlist and a DJ is chosen by individual voting. 
	 * {@link #PARTYMODE} constant.
	 * @see GuestPool#updateCommunalPrefsRandomDJ()
	 */
	static int VOTEDJ = 11;
	
	/**
	 * Individual voting, except guests assume songs they've never 
	 * heard have a rating of {@link #NEWMUSICRATING} and vote accordingly.
	 * {@link #PARTYMODE} constant.
	 * @see GuestPool#updateCommunalPrefsVote(int)
	 */
	static int VOTENEWMUSIC = 12;
	
	/**
	 * Coordinated voting, except guests assume songs they've never 
	 * heard have a rating of {@link #NEWMUSICRATING} and vote accordingly.
	 * {@link #PARTYMODE} constant.
	 * @see GuestPool#updateCommunalPrefsVote(int)
	 */
	static int COORDINATEVOTENEWMUSIC = 13;
	
	/**
	 * The method of song selection to use at the party. Generally overridden at the command line.
	 * @see #VOTE
	 * @see #MAXSAT
	 * @see #MAXFAIR
	 * @see #MAXHYBRID
	 * @see #TIERVOTE
	 * @see #ROUNDROBIN
	 * @see #LOCALVOTE
	 * @see #GOALBASED
	 * @see #GROUPCOALESCE
	 * @see #STRONGPREFVOTE
	 * @see #RANDOMDJ
	 * @see #VOTEDJ
	 * @see #VOTENEWMUSIC
	 * @see #COORDINATEVOTENEWMUSIC
	 * @see #COORDINATEVOTE
	 */
	static int PARTYMODE = VOTE;
	
	// the following are constants for choosing mobility models
	// 
	/**
	 * Guests do not move between rooms.
	 * {@link #MOBILITYMODEL} constant.
	 */
	static final int NOMOVE = 0;
	
	/**
	 * Guests move between rooms randomly, without regard to the music being played in each room.
	 * {@link #MOBILITYMODEL} constant.
	 * @see Guest#nextRoomRandom()
	 */
	static final int RANDOM = 1;
	
	/**
	 * Guests move to a random room if their average satisfaction 
	 * across {@link #MEDIAHISTORYLENGTH} songs drops below {@link #SATTHRESHOLD}.
	 * {@link #MOBILITYMODEL} constant.
	 * @see Guest#nextRoomThresholdRandom()
	 */
	static final int THRESHOLDRANDOM = 2;
	
	/**
	 * Guests move to the least crowded room if their average satisfaction
	 * across {@link #MEDIAHISTORYLENGTH} songs drops below {@link #SATTHRESHOLD}.
	 * {@link #MOBILITYMODEL} constant.
	 * @see Guest#nextRoomThresholdLeastCrowded()
	 */
	static final int THRESHOLDLEASTCROWDED = 3; // guests move to least crowded room
	
	/**
	 * Guests move to the room that played the songs they have the highest ratings 
	 * for in the last {@link #MEDIAHISTORYLENGTH} rounds if their average satisfaction
	 * across {@link #MEDIAHISTORYLENGTH} songs drops below {@link #SATTHRESHOLD}.
	 * {@link #MOBILITYMODEL} constant.
	 * @see Guest#nextRoomThresholdHighestSat(boolean)
	 */
	static final int THRESHOLDHIGHESTSAT = 4;
	
	/**
	 * Guests move to the room that played the songs they have the highest ratings 
	 * for in the last {@link #MEDIAHISTORYLENGTH} rounds if their average satisfaction
	 * across {@link #MEDIAHISTORYLENGTH} songs drops below {@link #SATTHRESHOLD}.
	 * Guests MUST switch rooms, even if the current room has the best history.
	 * {@link #MOBILITYMODEL} constant.
	 * @see Guest#nextRoomThresholdHighestSat(boolean)
	 */
	static final int THRESHOLDHIGHESTSATCOMMIT = 5;
	
	/**
	 * Guests move to a random room, but are more likely to move to less crowded rooms
	 * if their average satisfaction across {@link #MEDIAHISTORYLENGTH} songs falls below
	 * {@link #SATTHRESHOLD}.
	 * {@link #MOBILITYMODEL} constant.
	 * @see Guest#nextRoomRandomPopWeighted()
	 */
	static final int THRESHOLDRANDOMPOPWEIGHTED = 6;
	
	/**
	 * Guests evaluate their attraction to all {@link VoteCoordinator}s at the party and 
	 * move to the room which contains the group they are most attracted to.
	 * {@link #MOBILITYMODEL} constant.
	 * @see Guest#nextRoomVCAttraction()
	 */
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
	
	/**
	 * The number of songs to keep track of in each room. 
	 * This history is used in threshold based movement models such as {@link #THRESHOLDHIGHESTSAT} and {@link #THRESHOLDRANDOM}.
	 * The indices of values correspond to the {@link #MOBILITYMODEL} constants.
	 * These values were selected by trying many values in simulations of 18 and 30 guests.
	 */
	static int MEDIAHISTORYLENGTH[] = {1,1,4,4,2,2,5,1}; // values for each mobility model.
	
	/**
	 * The satisfaction threhsold for staying in a room.
	 * This threshold is used in threshold based movement models such as {@link #THRESHOLDHIGHESTSAT} and {@link #THRESHOLDRANDOM}.
	 * The indices of values correspond to the {@link #MOBILITYMODEL} constants.
	 * These values were selected by trying many values in simulations of 18 and 30 guests.
	 */
	static double SATTHRESHOLD[] = {0,0,1,1,2.25,2.25,0.5,0}; // values for each mobility model
	
	/**
	 * Determines if the guest waits in a room for {@link #MEDIAHISTORYLENGTH} rounds before considering a room change.
	 * If false, history does not have to be full to consider moving.
	 */
	static final boolean GIVEROOMACHANCE = false; 

	/**
	 * Determines how guests move between rooms.
	 * @see #NOMOVE
	 * @see #RANDOM
	 * @see #THRESHOLDRANDOM
	 * @see #THRESHOLDLEASTCROWDED
	 * @see #THRESHOLDHIGHESTSAT
	 * @see #THRESHOLDHIGHESTSATCOMMIT
	 * @see #THRESHOLDRANDOMPOPWEIGHTED
	 * @see #VCBASED
	 */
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
	/**
	 * Determines if voting is coordinated.
	 * @see #PARTYMODE
	 */
	static boolean COORDINATEVOTE = true;
	
	/**
	 * Instead of using artists for group goals and group association, use tracks.
	 * @see #PARTYMODE
	 */
	static boolean USETRACKGOALS = false;
	
	/**
	 * Under the {@link #STRONGPREFVOTE} song selection mode, 
	 * guests do not vote for a song if they have a preference
	 * less than this value. 
	 */
	static Double STRONGPREFVOTETHRESHOLD = 32.0;
	
	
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
	
	/**
	 * Rating will be divided by {@link #RATINGDECREMENT} * {@link GuestProfile#RATINGBASE} each time song is heard.
	 * Effectively knocks a song down this many "stars" on a 1-5 star scale each time the song is heard.
	 */
	static int RATINGDECREMENT = 2;
	
	/**
	 * Use collaborative filtering to predict ratings for voting purposes using guests present at the current party iteration.
	 * @see UserBasedCollaborativeFilter
	 */
	static boolean usePartyPredictionsForVoting = false;
	
	/**
	 * Load precalculated predicted ratings for each guest, determined 
	 * by running a collaborative filtering algorithm on a large database of Last.FM profiles we have available. 
	 * These ratings are used when a song is heard but no rating is known for it. The idea is that
	 * a guest could enjoy a song they have never heard before. Not to be confused with {@link #usePartyPredictionsForVoting}
	 * which calculates predicted ratings only using guests present at the party.
	 */
	static boolean usePrecalculatedPredictionsForSatisfaction = false ; // use predicted ratings for a user if present.
	
	// begin settings for dj party modes (RANDOMDJ and VOTEDJ)
	/**
	 * Mean satisfaction threshold below which a DJ may be fired. Only takes into account the last song played (i.e. no history).
	 * 0 means keep the dj until he leaves.
	 * {@link #RANDOMDJ} and {@link #VOTEDJ} use this value.
	 */
	static double RDJTHRESHOLD = 5.5;
	
	/**
	 * The number of rounds to guarantee the DJ will get to choose songs, regardless of mean satisfaction.
	 * {@link #RANDOMDJ} and {@link #VOTEDJ} use this value.
	 */
	static int RDJNUMROUNDS = 1;	// how many rounds to keep a DJ. 0 means keep the dj until he leaves. 
	
	/**
	 * The length of the playlist that a DJ may nominate under {@link #VOTEDJ}.
	 */
	static int VDJPLAYLISTLENGTH = 1;
	
	/**
	 * Are DJs voted for, or selected at random?
	 * @see #VOTEDJ
	 * @see #RANDOMDJ
	 */
	static boolean VOTEFORDJ = true;
	// end settings for dj party modes.
	
	/**
	 * The rating given to unknown songs for voting purposes in {@link #VOTENEWMUSIC}.
	 */
	static double NEWMUSICRATING = 32;
	
	/**
	 * For {@link #COORDINATEVOTENEWMUSIC}, tells us whether or not to 
	 * use the group attraction for our default new music rating in voting.
	 */
	static boolean USEATTRACTFORNEWMUSICRATING = true;	
	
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
	
	/**
	 * The name of the file containing the list of Last.FM users to use.
	 */
	public static String userDb = "users-top100p";
	
	/**
	 * If true, uses netflix profiles instead of last.fm profiles.
	 */
	public static boolean useNetflixProfiles = true;
	
	public static NetflixUserProfileImporter netflix;	
	
	public static ItemBasedCollaborativeFilter collaborativeFilter;
	
	static Hashtable<Double, Vector<Double>> gActiveRates = new Hashtable<Double, Vector<Double>>();
	int numGroups;
	int occupiedGroupSlots = 0;
	GuestPool guests;
	Vector groups;
	MediaPool pool; // the pool of all media available at the party
	String fileprefix;
	Number num;
	Random rng = null;
	
	/**
	 * Number of threads to keep running at the same time.
	 * If you set this to 1, it makes StdOut MUCH easier to read. 
	 * Otherwise you have output messages from multiple parties interleaved.
	 * StdErr is pretty coherent, however.
	 */
	int numPartyThreads = Runtime.getRuntime().availableProcessors();
	
	/**
	 * Number of iterations that have finished running.
	 */
	Integer iterationsComplete = 0;
	
	/**
	 * Number of iterations currently running.
	 */
	Integer numIterationThreadsRunning = 0;
	
	/**
	 * A lock to ensure that only one {@link PartyIteration} writes to
	 * the various {@link Statistics} objects in this class at a time. 
	 */
	Object lock = new Object();
	
	/**
	 * A table of all the songs played. Integer is always 1. 
	 * We just want to see how many unique songs get played in a simulation.
	 */
	Hashtable<String, Integer> uniqueSongs = new Hashtable<String, Integer>();
	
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
	
	Vector<Double>[] songhitsmed;
	Vector<Double>[] artisthitsmed;
	Vector<Double>[] cfsonghitsmed;
	Vector<Double>[] partycfsonghitsmed;
	Vector<Double>[] songmissesmed;
	
	Vector<Double>[] songhitsqu;
	Vector<Double>[] artisthitsqu;
	Vector<Double>[] cfsonghitsqu;
	Vector<Double>[] partycfsonghitsqu;
	Vector<Double>[] songmissesqu;
	
	Vector<Double>[] songhitsqd;
	Vector<Double>[] artisthitsqd;
	Vector<Double>[] cfsonghitsqd;
	Vector<Double>[] partycfsonghitsqd;
	Vector<Double>[] songmissesqd;
	
	Vector<Double>[][] songhitsatperround;
	Vector<Double>[][] artisthitsatperround;
	Vector<Double>[][] cfsonghitsatperround;
	Vector<Double>[][] partycfsonghitsatperround;
	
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
	
	Statistics songhitStats = new Statistics();
	Statistics artisthitStats = new Statistics();
	Statistics cfsonghitStats = new Statistics();
	Statistics partycfsonghitStats = new Statistics();
	Statistics songmissStats = new Statistics();
	
	Statistics songhitsatStats[] = new Statistics[PARTYLENGTH];
	Statistics artisthitsatStats[] = new Statistics[PARTYLENGTH];
	Statistics cfsonghitsatStats[] = new Statistics[PARTYLENGTH];
	Statistics partycfsonghitsatStats[] = new Statistics[PARTYLENGTH];
	
	Statistics ratingPerRoundStats[] = new Statistics[PARTYLENGTH];
	Statistics gcPerRoundStats[] = new Statistics[PARTYLENGTH];
	Statistics roomChangePerRoundStats[] = new Statistics[PARTYLENGTH];
	Statistics roomPopStats[] = new Statistics[NUMROOMS];
	Statistics roomPopStDevStats[] = new Statistics[PARTYLENGTH];
	Statistics vcsstats = new Statistics();

	/**
	 * List of Last.FM profiles loaded for use in the simulation.
	 */
	static ArrayList<GuestProfile> guestList;
	static ArtificialGuestProfiles agp = null;
	
	public static final boolean USECLIENTFEEDBACK = true;

	public SmartPartySimulation(int numberOfGuests, double dynamism) {
		// initialize();
		// arrays of vectors for storing results are initialized to proper size.

		if (useNetflixProfiles){
			try {
				netflix = new NetflixUserProfileImporter();
			} catch (FileNotFoundException fnfe){
				NetflixUserProfileImporter.printMissingFileMessage();
				System.exit(1);
			}
			try{
				collaborativeFilter = new ItemBasedCollaborativeFilter(netflix); 
			} catch (FileNotFoundException fnfe){
				ItemBasedCollaborativeFilter.printMissingFileMessage();
				System.exit(1);
			}

		}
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
		
		songhitsmed = new Vector[(int) (1 / DYNINCR)];
		artisthitsmed = new Vector[(int) (1 / DYNINCR)];
		cfsonghitsmed = new Vector[(int) (1 / DYNINCR)];
		partycfsonghitsmed = new Vector[(int) (1 / DYNINCR)];
		songmissesmed = new Vector[(int) (1 / DYNINCR)];
		
		songhitsqu = new Vector[(int) (1 / DYNINCR)];
		artisthitsqu = new Vector[(int) (1 / DYNINCR)];
		cfsonghitsqu = new Vector[(int) (1 / DYNINCR)];
		partycfsonghitsqu = new Vector[(int) (1 / DYNINCR)];
		songmissesqu = new Vector[(int) (1 / DYNINCR)];
		
		songhitsqd = new Vector[(int) (1 / DYNINCR)];
		artisthitsqd = new Vector[(int) (1 / DYNINCR)];
		cfsonghitsqd = new Vector[(int) (1 / DYNINCR)];
		partycfsonghitsqd = new Vector[(int) (1 / DYNINCR)];
		songmissesqd = new Vector[(int) (1 / DYNINCR)];
		
		songhitsatperround = new Vector[(int) (1 / DYNINCR)][PARTYLENGTH];
		artisthitsatperround = new Vector[(int) (1 / DYNINCR)][PARTYLENGTH];
		cfsonghitsatperround = new Vector[(int) (1 / DYNINCR)][PARTYLENGTH];
		partycfsonghitsatperround = new Vector[(int) (1 / DYNINCR)][PARTYLENGTH];
		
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
				songhitsatperround[i][round] = new Vector<Double>();
				artisthitsatperround[i][round] = new Vector<Double>();
				cfsonghitsatperround[i][round] = new Vector<Double>();
				partycfsonghitsatperround[i][round] = new Vector<Double>();
			}
			
			roomchangeresults[i] = new Vector<Double>();
			roomchangeuresults[i] = new Vector<Double>();
			roomchangedresults[i] = new Vector<Double>();
			
			songhitsmed[i] = new Vector<Double>();
			artisthitsmed[i] = new Vector<Double>();
			cfsonghitsmed[i] = new Vector<Double>();
			songmissesmed[i] = new Vector<Double>();
			
			songhitsmed[i] = new Vector<Double>();
			artisthitsmed[i] = new Vector<Double>();
			cfsonghitsmed[i] = new Vector<Double>();
			songmissesmed[i] = new Vector<Double>();
			
			songhitsmed[i] = new Vector<Double>();
			artisthitsmed[i] = new Vector<Double>();
			cfsonghitsmed[i] = new Vector<Double>();
			partycfsonghitsmed[i] = new Vector<Double>();
			songmissesmed[i] = new Vector<Double>();
			
			songhitsqu[i] = new Vector<Double>();
			artisthitsqu[i] = new Vector<Double>();
			cfsonghitsqu[i] = new Vector<Double>();
			partycfsonghitsqu[i] = new Vector<Double>();
			songmissesqu[i] = new Vector<Double>();
			
			songhitsqd[i] = new Vector<Double>();
			artisthitsqd[i] = new Vector<Double>();
			cfsonghitsqd[i] = new Vector<Double>();
			partycfsonghitsqd[i] = new Vector<Double>();
			songmissesqd[i] = new Vector<Double>();
			
		}
	}

	public boolean initialize(int iteration) {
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
			guests = new GuestPool(NUMGUESTS, pool, iteration);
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
		
		for (int numGuests = MINGUESTS; numGuests <= MAXGUESTS; numGuests += GUESTINCR) {
			System.err.print("Rooms=" + NUMROOMS + " Guests=" + numGuests + " ");
			for (int dyn = (int) (DIBEGIN / DYNINCR); dyn < MAXDI / DYNINCR; dyn++) {
				NUMGUESTS = numGuests;
				DYNAMISM = dyn * DYNINCR;
				
				// if number of rooms has changed at cmd line, arrays dependent on NUMROOMS must be reinitialized to proper size
				if (roompopresults[0].length != NUMROOMS){
					// NUMROOMS passed on command line was different from when smartpartysimulation was created
					// updating
					roompopresults = new Vector[(int) (1 / DYNINCR)][NUMROOMS];
					roomPopStats = new Statistics[NUMROOMS];
					for (int i = 0; i < 1 / DYNINCR; i++)
						for (int room = 0; room < NUMROOMS; room++)
							roompopresults[i][room] = new Vector<Double>();
				}

				
				for (int i = 0; i < PARTYLENGTH; i++){
					songhitsatStats[i] = new Statistics();
					artisthitsatStats[i] = new Statistics();
					cfsonghitsatStats[i] = new Statistics();
					partycfsonghitsatStats[i] = new Statistics();
				}
				
				// find the mean satisfaction for each round i in all party iterations.
				// example: we want the average satisfaction for round 1 in every party, round 2 in every party, etc.
				
				for (int i = 0; i < PARTYLENGTH; i++)
					ratingPerRoundStats[i]= new Statistics();
				
				// find the mean satisfaction for each round i in all party iterations.				
				
				for (int i = 0; i < PARTYLENGTH; i++)
					gcPerRoundStats[i] = new Statistics();
				
				// find the mean room changes for each round i in all party iterations.
				// used to find out if party "stabilizes" and if so, after how many rounds.
				
				for (int i = 0; i < PARTYLENGTH; i++)
					roomChangePerRoundStats[i] = new Statistics();
				
				// track stats on populations of each room.
				
				for (int room = 0; room < NUMROOMS; room++)
					roomPopStats[room] = new Statistics();
				
				
				for (int i = 0; i < PARTYLENGTH; i++)
					roomPopStDevStats[i] = new Statistics();
				
				if (!useNetflixProfiles){
					System.out.print("Loading guest profiles...");
					loadGuests();
					System.out.print("done!\n");
				}
				
				System.err.println(DYNAMISM + ":");
				Date startDate = new Date();
				
				int iterationsStarted = 0;
				
				// here the actual iteration running takes place.
				synchronized (lock) {
					
					// start iterations while there are iterations left to run.
					while (iterationsComplete < ITERATIONS){
						
						// if we have a free cpu and have iterations left to start, start one.
						while(numIterationThreadsRunning < numPartyThreads && iterationsStarted < ITERATIONS){
							numIterationThreadsRunning++;
							System.err.println("Starting iteration:" + iterationsStarted);
							new Thread(new PartyIteration(iterationsStarted++, this)).start();
						}
						
						// calculate progress, estimate remaining time left in simulation
						BigDecimal percentComplete = new BigDecimal((iterationsComplete * 100.0 / ITERATIONS), new MathContext(3));
						if (iterationsComplete >= numPartyThreads){
							Date currentDate = new Date();
							
							long msecsElapsed = currentDate.getTime() - startDate.getTime();
							long msecsPerIteration = msecsElapsed / iterationsComplete;
							int iterationsLeft = ITERATIONS - iterationsComplete;
							long msecsRemaining = iterationsLeft * msecsPerIteration;
							
							long secsRemaining = msecsRemaining / 1000;
							long secs = secsRemaining % 60;
							long minsRemaining = secsRemaining / 60;
							long mins = minsRemaining % 60;
							long hrs = minsRemaining / 60;
							
							System.err.println(percentComplete + "% complete. Time remaining: " + hrs + "hours, " + mins + " minutes, " + secs + " seconds");
						} else
							System.err.println(percentComplete + "% complete.");
					
						// wait for an iteration to finish.
						try {
							lock.wait();
						} catch (InterruptedException e) {
							e.printStackTrace();
						}
					}
				}
				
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
				
				System.err.println("Number of unique songs played: " + uniqueSongs.size());
				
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
					//aresults[dyn].add(availabilityStats.average() / guests.songCount);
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
						double songhitsatmedian = songhitsatStats[round].median();
						double artisthitsatmedian = 0;
						if (artisthitsatStats[round].samples() > 0)
							artisthitsatmedian = artisthitsatStats[round].median();
						double cfsonghitsatmedian = 0;
						if (cfsonghitsatStats[round].samples() > 0)
							cfsonghitsatmedian = cfsonghitsatStats[round].median();
						double partycfsonghitsatmedian = 0;
						if (partycfsonghitsatStats[round].samples() > 0)
							partycfsonghitsatmedian = partycfsonghitsatStats[round].median();
						
						roomchangeperroundresults[dyn][round].add(roomChangePerRoundMedian);
						ratingperroundresults[dyn][round].add(ratingPerRoundMedian);
						gcperroundresults[dyn][round].add(gcPerRoundMedian);
						roomsdresults[dyn][round].add(roomPopStDevMedian);
						songhitsatperround[dyn][round].add(songhitsatmedian);
						artisthitsatperround[dyn][round].add(artisthitsatmedian);
						cfsonghitsatperround[dyn][round].add(cfsonghitsatmedian);
						partycfsonghitsatperround[dyn][round].add(partycfsonghitsatmedian);
					}
					
					// for each room, gather room population results
					for (int room = 0; room < NUMROOMS; room++){
						double k = roomPopStats[room].median();
						roompopresults[dyn][room].add(k);
					}
					
					roomchangeresults[dyn].add(roomchangeStats.median());
					roomchangeuresults[dyn].add(roomchangeStats.seventyFifthQuartile());
					roomchangedresults[dyn].add(roomchangeStats.twentyFifthQuartile());
					
					songhitsmed[dyn].add(songhitStats.median());
					songhitsqu[dyn].add(songhitStats.seventyFifthQuartile());
					songhitsqd[dyn].add(songhitStats.twentyFifthQuartile());
					
					artisthitsmed[dyn].add(artisthitStats.median());
					artisthitsqu[dyn].add(artisthitStats.seventyFifthQuartile());
					artisthitsqd[dyn].add(artisthitStats.twentyFifthQuartile());
					
					cfsonghitsmed[dyn].add(cfsonghitStats.median());
					cfsonghitsqu[dyn].add(cfsonghitStats.seventyFifthQuartile());
					cfsonghitsqd[dyn].add(cfsonghitStats.twentyFifthQuartile());
					
					partycfsonghitsmed[dyn].add(partycfsonghitStats.median());
					partycfsonghitsqu[dyn].add(partycfsonghitStats.seventyFifthQuartile());
					partycfsonghitsqd[dyn].add(partycfsonghitStats.twentyFifthQuartile());
					
					songmissesmed[dyn].add(songmissStats.median());
					songmissesqu[dyn].add(songmissStats.seventyFifthQuartile());
					songmissesqd[dyn].add(songmissStats.twentyFifthQuartile());
					
										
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
				for (int c = 0; c < rresults[i].size(); c++) {
					
					//aw.write(aresults[i].elementAt(c) + " ");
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
					ratingprw.write("# Overall, From Song Hit, From Artist Hit, From CF Song Hit\n");
					gcprw.write("# Average instantaneous fairness for each round, starting at round 1.\n");
					rsdw.write("# Median of standard deviations among room populations for each round, starting at round 1.\n");
					// write out per-round statistics, newline separated.
					for (int round = 0; round < PARTYLENGTH; round++){
						
						roomcprw.write(roomchangeperroundresults[i][round].elementAt(c).toString() + '\n');
						ratingprw.write(ratingperroundresults[i][round].elementAt(c).toString() + ','
								+ songhitsatperround[i][round].elementAt(c).toString() + ','
								+ artisthitsatperround[i][round].elementAt(c).toString() + ','
								+ cfsonghitsatperround[i][round].elementAt(c).toString() + ','
								+ partycfsonghitsatperround[i][round].elementAt(c).toString() + '\n');
						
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
					else if (PARTYMODE == STRONGPREFVOTE) voteType = "StrongPrefVote";
					else if (PARTYMODE == RANDOMDJ) voteType = "RandomDJ";
					else if (PARTYMODE == VOTEDJ) voteType = "VoteDJ";
					else if (PARTYMODE == VOTENEWMUSIC) voteType = "VoteNewMusic";
					else if (PARTYMODE == COORDINATEVOTENEWMUSIC) voteType = "CoordinateVoteNewMusic";
					else voteType = "";
					
					if (PARTYMODE == RANDOMDJ || PARTYMODE == VOTEDJ){
						voteType += "-" + RDJTHRESHOLD + "-" + RDJNUMROUNDS;
						
						if (PARTYMODE == VOTEDJ){
							voteType += "-" + VDJPLAYLISTLENGTH;
						}
					}
					
					if (PARTYMODE == VOTENEWMUSIC)
						voteType += "-" + NEWMUSICRATING;
					
					if (PARTYMODE == STRONGPREFVOTE)
						voteType += "-" + STRONGPREFVOTETHRESHOLD;
					
					if (PARTYMODE == COORDINATEVOTENEWMUSIC){
						if (USEATTRACTFORNEWMUSICRATING)
							voteType += "-" + "useattract";
						else
							voteType += "-" + NEWMUSICRATING;
					}
					
					if (USETRACKGOALS)
						voteType += "-trackgoals";
					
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
					
					String precalcCFPredictions = "";
					if (usePrecalculatedPredictionsForSatisfaction)
						precalcCFPredictions = "on";
					else
						precalcCFPredictions = "off";
					
					String partyCFPredictions = "";
					if (usePartyPredictionsForVoting)
						partyCFPredictions = "on";
					else
						partyCFPredictions = "off";
					
					// write out header defining fields in summary
					sumw.write("# Format for summary is as follows:\n" +
							"Prefix,Iterations,Guests,Rooms,Selection,Mobility Model,Threshold,HistoryLength,Avg Sat,Avg Sat StDev,Sat Median,Sat 75th,Sat 25th,GC,GC 75th,GC 25th,GCI,GCI 75th,GCI 25th,Room Changes/Guest,RC/G 75th,RC/G 25th,Avg Room Pop,Last.FM CF Predictions,Party CF Predictions,NumRounds\n");
					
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
							+ roomPopSum / NUMROOMS + ','
							+ precalcCFPredictions + ','
							+ partyCFPredictions + ','
							+ PARTYLENGTH);
					
					// end summary writing
					
					// use the summary data again in the long summary
					// the long summary contains round by round information as well
					lsumw.write("# Format for summary is as follows:\n" +
					"Prefix,Iterations,Guests,Rooms,Selection,Mobility Model,Threshold,HistoryLength,Avg Sat,Avg Sat StDev,Sat Median,Sat 75th,Sat 25th,GC,GC 75th,GC 25th,GCI,GCI 75th,GCI 25th,Room Changes/Guest,RC/G 75th,RC/G 25th,Avg Room Pop,Last.FM CF Predictions,Party CF Predictions,NumRounds\n");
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
							+ roomPopSum / NUMROOMS + ','
							+ precalcCFPredictions + ','
							+ partyCFPredictions + ','
							+ PARTYLENGTH);
					lsumw.write("\n\n");
					
					lsumw.write("Round,Rating,GC,RoomChanges/Guest,RoomPop StDev,,,,Median,25th Q,75th\n");
					for(int round = 0; round < PARTYLENGTH; round++){
						lsumw.write( (round+1) + ",");
						lsumw.write(ratingperroundresults[i][round].elementAt(c).toString() + ",");
						lsumw.write(gcperroundresults[i][round].elementAt(c).toString() + ",");
						lsumw.write(roomchangeperroundresults[i][round].elementAt(c).toString() + ",");
						lsumw.write(roomsdresults[i][round].elementAt(c).toString());
						
						if (round == 0){
							lsumw.write(",,,SongHits/user," 
									+ songhitsmed[i].elementAt(c).toString() + "," 
									+ songhitsqd[i].elementAt(c).toString() + ","
									+ songhitsqu[i].elementAt(c).toString());
						} else if (round == 1){
							lsumw.write(",,,ArtistHits/user," 
									+ artisthitsmed[i].elementAt(c).toString() + "," 
									+ artisthitsqd[i].elementAt(c).toString() + ","
									+ artisthitsqu[i].elementAt(c).toString());
						} else if (round == 2){
							lsumw.write(",,,CFSongHits/user," 
									+ cfsonghitsmed[i].elementAt(c).toString() + "," 
									+ cfsonghitsqd[i].elementAt(c).toString() + ","
									+ cfsonghitsqu[i].elementAt(c).toString());
						} else if (round == 3){
							lsumw.write(",,,PartyCFSongHits/user," 
									+ partycfsonghitsmed[i].elementAt(c).toString() + "," 
									+ partycfsonghitsqd[i].elementAt(c).toString() + ","
									+ partycfsonghitsqu[i].elementAt(c).toString());
						} else if (round == 4){
							lsumw.write(",,,SongMisses/user," 
									+ songmissesmed[i].elementAt(c).toString() + "," 
									+ songmissesqd[i].elementAt(c).toString() + ","
									+ songmissesqu[i].elementAt(c).toString());
						}
						
						lsumw.write('\n');
					}
					lsumw.write("Number of Unique Songs," + uniqueSongs.size() + "\n");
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
	
	void loadGuests() {

		int entriesInDb = 0;
		
		if(SmartPartySimulation.USEGUESTDB) {
			if(guestList!=null) {
				for(GuestProfile gp : guestList) {
					gp.inuse = false;
				}
				return;
			}
			FileInputStream fis = null;
			try {
				fis = new FileInputStream(userDb);
			} catch (FileNotFoundException fnfe) { 
				fnfe.printStackTrace();
				System.out.println("Error: could not find the necessary file " + userDb + " in working directory.");
				System.exit(1);
			}
			BufferedReader br = new BufferedReader(new InputStreamReader(fis));
			guestList = new ArrayList<GuestProfile>();

			try {
				while(br.ready()) {
					String user = br.readLine().trim();
					// System.out.print("\nProcessing " + user);
					GuestProfile gn = new GuestProfile(user, true);
					if(gn.sortedContentVec.size()>0) {
						guestList.add(gn);
						entriesInDb++;
					}
				}
			} catch (IOException ie) { ie.printStackTrace(); }
		} else {
			agp = new ArtificialGuestProfiles();
			guestList = agp.getGuests();
			entriesInDb=guestList.size();
			agp.printOverlap();
		}
	}
	
	public static void printUsage(){
		System.err.println("usage: java panoply.apps.smartparty.simulation.SmartPartySimulation");
		System.err.println("	<sim output prefix>");
		System.err.println("optional parameters (in order):");
		System.err.println("   <song selection mode (see SmartPartySimulation.PARTYMODE constants)>");
		System.err.println("   <number of guests>");
		System.err.println("   <number of rooms>");
		System.err.println("   <mobility model [0-6]>");
		System.err.println("   <use precalculated predictions>");
		System.err.println("   <use in-party predictions>");
		System.err.println("   <length of party>");
		System.err.println("\nTo specify an optional parameter, all parameters before it must also be\nspecified.");
		System.err.println("\nRun in same directory as lastfm/users/" + GuestPool.userDb);
		System.err.println("Last.fm profile data is located in Panoply CVS under \n\tresources/smartparty/simulation/lastfm.tar.gz");
		System.err.println("\nTo run with netflix data, set SmartPartySimulation.useNetflixProfiles = true");
		System.err.println("Ensure you have all of the necessary .dat files which can be found \nin Panoply CVS under \n\tresources/smartparty/simulation/netflix-data.tar.gz");
		System.err.println("\nThese files are 2.8 GB in size when decompressed.");
		System.err.println("Then, run the simulation in the directory the files were decompressed into.");
	}

	public static void main(String args[]) {
		if (args.length < 1) {
			printUsage();
			System.exit(0);
		}
		
		SmartPartySimulation sps = null;
		sps = new SmartPartySimulation(NUMGUESTS, DYNAMISM);
		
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
			else if (args[1].startsWith("strongprefvote")){
				SmartPartySimulation.COORDINATEVOTE = false;
				SmartPartySimulation.PARTYMODE = SmartPartySimulation.STRONGPREFVOTE;
				
				if (args[1].contains(",")){
					int first = args[1].indexOf(',');
					Double newMusicRating = Double.parseDouble(args[1].substring(first+1));
					if (newMusicRating != null){
						STRONGPREFVOTETHRESHOLD = newMusicRating;
					}
				}
			}
			else if (args[1].startsWith("randomdj")){
				SmartPartySimulation.COORDINATEVOTE = false;
				SmartPartySimulation.PARTYMODE = SmartPartySimulation.RANDOMDJ;
			}
			else if (args[1].startsWith("votedj")){
				SmartPartySimulation.COORDINATEVOTE = false;
				SmartPartySimulation.PARTYMODE = SmartPartySimulation.VOTEDJ;
			}
			else if (args[1].startsWith("votenewmusic")){
				SmartPartySimulation.COORDINATEVOTE = false;
				SmartPartySimulation.PARTYMODE = SmartPartySimulation.VOTENEWMUSIC;
				

				if (args[1].contains(",")){
					int first = args[1].indexOf(',');
					Double newMusicRating = Double.parseDouble(args[1].substring(first+1));
					if (newMusicRating != null){
						NEWMUSICRATING = newMusicRating;
					}
				}
			}
			else if (args[1].startsWith("coordinatevotenewmusic")){
				SmartPartySimulation.COORDINATEVOTE = true;
				SmartPartySimulation.PARTYMODE = SmartPartySimulation.COORDINATEVOTENEWMUSIC;
				
				if (args[1].contains(",")){
					int first = args[1].indexOf(',');
					if (args[1].substring(first+1).equals("useattract"))
						SmartPartySimulation.USEATTRACTFORNEWMUSICRATING = true;
					else{
						SmartPartySimulation.USEATTRACTFORNEWMUSICRATING = false;
						Double newMusicRating = Double.parseDouble(args[1].substring(first+1));
						if (newMusicRating != null){
							NEWMUSICRATING = newMusicRating;
						}
					}
				}
			}
			
			if (PARTYMODE == RANDOMDJ || PARTYMODE == VOTEDJ){
				// looking for arg of format randomdj,t.t,n or votedj,t.t,n,l
				// t.t is RDJTHRESHOLD in double
				// n is RDJNUMROUNDS in integer
				// l is VDJPLAYLISTLENGTH in integer
 
				if (args[1].contains(",")){
					int first = args[1].indexOf(',');
					int second = (first+1) + args[1].substring(first+1).indexOf(',');
					int third = args[1].length();
					if (args[1].lastIndexOf(',') != second)
						third = args[1].lastIndexOf(',');
					
					Double threshold = Double.parseDouble(args[1].substring(first+1, second));
					Integer numrounds = Integer.parseInt(args[1].substring(second+1, third));
					
					if (threshold !=  null && numrounds != null){
						RDJTHRESHOLD = threshold;
						RDJNUMROUNDS = numrounds;
					}
					
					if (PARTYMODE == VOTEDJ){
						if (third == args[1].length())
							VDJPLAYLISTLENGTH = RDJNUMROUNDS;
						else{
							Integer listlength = Integer.parseInt(args[1].substring(third+1));
							if (listlength != null)
								VDJPLAYLISTLENGTH = listlength;
						}
					}
					
				}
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
		if (args.length > 5){
			SmartPartySimulation.usePrecalculatedPredictionsForSatisfaction = args[5].equals("true"); 
		}
		if (args.length > 6){
			SmartPartySimulation.usePartyPredictionsForVoting = args[6].equals("true");
		}
		if (args.length > 7){
			SmartPartySimulation.PARTYLENGTH = Integer.parseInt(args[7]);
		}
		/*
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
		 */
		new Thread(sps).start();
	}
}
