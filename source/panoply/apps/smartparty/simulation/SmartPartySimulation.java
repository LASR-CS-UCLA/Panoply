package panoply.apps.smartparty.simulation;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.util.Hashtable;
import java.util.Random;
import java.util.Vector;
import panoply.apps.smartparty.MediaMetaData;
import panoply.utils.GiniCoefficient;
import panoply.utils.SortedVector;
import panoply.utils.Statistics;
import panoply.utils.StatisticsException;

public class SmartPartySimulation implements Runnable {
	// static int MEDIAPOOLSIZE = 50; //number of songs at party
	static int NUMGUESTS = 12;
	static int NUMGUESTSONGS = 20;
	static int SONGLENGTH = 3;
	static int PARTYLENGTH = 30; // number of songs in a party
	static double DYNAMISM = 0;
	static int ITERATIONS = 150;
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
	
	static int PARTYMODE = VOTE;
	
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
	int numRooms;
	int numGroups;
	int occupiedGroupSlots = 0;
	GuestPool guests;
	Vector groups;
	MediaPool pool; // the pool of all media available at the party
	String fileprefix;
	Number num;
	Random rng = null;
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
	public static final boolean USECLIENTFEEDBACK = true;

	public SmartPartySimulation(int numberOfGuests, double dynamism) {
		// initialize();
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
		}
	}

	public boolean initialize() {
		numRooms = 1;
		pool = new MediaPool();
		//rng.setSeed(System.currentTimeMillis());
		if(rng == null) {
			rng = new Random();
			rng.setSeed(100);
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
			System.err.print(numGuests + " ");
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
				System.err.print(DYNAMISM + ":");
				for (int j = 0; j < ITERATIONS; j++) {
					System.err.print("Iter: " + j + "\n");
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
						guests.runOneIter(); // update preferences, dynamics
						// select proxies
						// voting should be handled here?
						while (!playedSong) {
							MediaMetaData song = guests.pickSong();
							// System.err.print("/");
							// if(guests.isMediaAvailable(song)) {
							System.out.println("Playing song " + song);
							// Media available
							guests.playSong(song);
							System.out.println("GC: "  + guests.getInstantRatingGC());
							gciStats.add(guests.getInstantRatingGC());
							playedSong = true;
							// System.err.println("\\");
							/*
							 * } else { System.out.println("Skipping song " +
							 * song); //Media unavailable guests.skipSong(song);
							 *  }
							 */
						}

						/*GiniCoefficient gc = new GiniCoefficient();
						for (int i = 0; i < numGuests; i++) {
							// System.out.println("Guest " + i + " total sat: "
							// + guests.getRatingInfo(i));
							gc.add(guests.getRatingInfo(i));
						}
						gcStats.add(gc.getCoef());
						*/
					} 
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
						// Record the GiniCoefficient
						GiniCoefficient gc = new GiniCoefficient();
						for (int i = 0; i < numGuests; i++) {
							// System.out.println("Guest " + i + " total sat: "
							// + guests.getRatingInfo(i));
							gc.add(guests.getRatingInfo(i));
						}
						gcStats.add(gc.getCoef());
						
						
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
				/*
				 * record statistics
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
				} catch (StatisticsException se) {
					se.printStackTrace();
				}
			}// end of dynamic increment
		}
		try {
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
			rw.write("#" + "Iterations: " + ITERATIONS + ", DynIncr: "
					+ DYNINCR + ", MinGuests: " + MINGUESTS + ", MaxGuests: "
					+ MAXGUESTS + ", GuestIncr: " + GUESTINCR
					+ ", PartyLength: " + PARTYLENGTH + "\n");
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
			}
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
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static void main(String args[]) {
		SmartPartySimulation sps = null;
		sps = new SmartPartySimulation(NUMGUESTS, DYNAMISM);
		if (args.length < 1) {
			System.err.println("usage: <program> simoutputprefix");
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
			// System.err.println("|"+args[1]+"|");
			//if (!SmartPartySimulation.COORDINATEVOTE)
			//	SmartPartySimulation.ITERATIONS = 50;
		}
		if(args.length > 2) {
			SmartPartySimulation.MINGUESTS = Integer.parseInt(args[2]);
			SmartPartySimulation.MAXGUESTS = Integer.parseInt(args[2]);
		}
		if (args.length > 3) {
			SmartPartySimulation.GOVERLAP = Double.parseDouble(args[3]);
			SmartPartySimulation.IGOVERLAP = Double.parseDouble(args[4]);
		}
		if (args.length > 5) {
			SmartPartySimulation.PREFERENCESHAPE = Integer.parseInt(args[5]);
		}
		if (args.length > 6) {
			SmartPartySimulation.ATTRACTTHRESHOLD = Double.parseDouble(args[6]);
		}
		new Thread(sps).start();
	}
}
