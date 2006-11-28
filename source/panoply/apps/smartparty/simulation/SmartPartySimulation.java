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
	
	//static int MEDIAPOOLSIZE = 50; //number of songs at party
	static int NUMGUESTS = 10;
	static int NUMGUESTSONGS = 20;
	static int SONGLENGTH = 3;
	static int PARTYLENGTH = 30; //number of songs in a party
	static double DYNAMISM = 0;
	static int ITERATIONS = 300;
	static double DYNINCR = 0.05;
	static double DIBEGIN = 0.0;
	static double MAXDI = 0.05;
	static int MAXGUESTS = 8;
	static int MINGUESTS = 8;
	static int GUESTINCR = 5;
	static boolean isRunning = true;
	
	static int VOTE = 0;
	static int MAXSAT = 1;
	static int MAXFAIR = 2;
	static int MAXHYBRID = 3;
	
	static int PARTYMODE = VOTE;
	
	static double HYBRIDWEIGHT = 0.0015;
	
	static int NUMVOTES = 1;
	
	//sleep rate is statically defined
	static boolean STATICSLEEPRATE = true;
	
	//do we use separate artist pref vector?
	static boolean USEARTISTINFO = true;
	
	//is vote proxying enabled?
	static int PROXYINGON = 0;
	static int PROXYCAP = 10;
	
	//is voting coordinated?
	static boolean COORDINATEVOTE = true;//true;
	
	//is vote proxying coordinated?
	static int COORDINATEPROXY = 0;
	
	//is vote proxying secure?
	static int SECUREPROXYING = 0;
	
	//attraction threshold to voting coordination spheres
	static int ATTRACTTHRESHOLD = 4;
	
	
	static Hashtable<Double,Vector<Double>> gActiveRates = new Hashtable<Double,Vector<Double>>();
	int numRooms;
	int numGroups;
	int occupiedGroupSlots = 0;
	GuestPool guests;
	Vector groups;
	MediaPool pool; // the pool of all media available at the party
	String fileprefix;
	Number num;
	
	Random rng = new Random();
	Vector<Double>[] rresults;
	Vector<Double>[] rresultssd;
	
	Vector<Double>[] rmresults;
	Vector<Double>[] rxresults;
	Vector<Double>[] rnresults;
	Vector<Double>[] rsresults;
	Vector<Double>[] presults;
	Vector<Double>[] aresults;
	
	Vector<Double>[] gcresults;
	Vector<Double>[] msgresults;
	Vector<Double>[] lmsgresults;
	
	public SmartPartySimulation(int numberOfGuests, double dynamism) {
		//initialize();
		
		rresults = new Vector[(int) (1/DYNINCR)];
		rresultssd = new Vector[(int) (1/DYNINCR)];
		for(int i = 0; i<1/DYNINCR; i++) {
			rresults[i] = new Vector<Double>();
			rresultssd[i] = new Vector<Double>();
		}
		
		rmresults = new Vector[(int) (1/DYNINCR)];
		rsresults = new Vector[(int) (1/DYNINCR)];
		for(int i = 0; i<1/DYNINCR; i++) {
			rmresults[i] = new Vector<Double>();
			rsresults[i] = new Vector<Double>();
		}
		
		rxresults = new Vector[(int) (1/DYNINCR)];
		for(int i = 0; i<1/DYNINCR; i++) {
			rxresults[i] = new Vector<Double>();
		}

		
		rnresults = new Vector[(int) (1/DYNINCR)];
		for(int i = 0; i<1/DYNINCR; i++) {
			rnresults[i] = new Vector<Double>();
		}

		
		presults = new Vector[(int) (1/DYNINCR)];
		for(int i = 0; i<1/DYNINCR; i++) {
			presults[i] = new Vector<Double>();
		}
		aresults = new Vector[(int) (1/DYNINCR)];
		gcresults = new Vector[(int) (1/DYNINCR)];
		msgresults = new Vector[(int) (1/DYNINCR)];
		lmsgresults = new Vector[(int) (1/DYNINCR)];
	
		for(int i = 0; i<1/DYNINCR; i++) {
			aresults[i] = new Vector<Double>();
			gcresults[i] = new Vector<Double>();
			msgresults[i] = new Vector<Double>();
			lmsgresults[i] = new Vector<Double>();
		}
	}
	
	public boolean initialize() {
		numRooms = 1;
		pool = new MediaPool();
		rng.setSeed(System.currentTimeMillis());
		try {
			guests = new GuestPool(NUMGUESTS,pool);
			//System.out.println("Song Overlap: " + guests.calculateSongOverlap());
			//System.out.println("Artist Overlap: " + guests.calculateArtistOverlap());
			//System.out.println(GuestProfile.fives + " " + GuestProfile.fours + " " + GuestProfile.threes + " " + GuestProfile.twos + " " + GuestProfile.ones);
		} catch(GuestException ge ) {
			return false;	
		}
		return true;
	}
	
	public void run() {
		Statistics vcsstats = new Statistics();
	for(int numGuests = MINGUESTS; numGuests<=MAXGUESTS; numGuests+=GUESTINCR) {
		System.err.print(numGuests+ " ");
		for(int dyn = (int) (DIBEGIN/DYNINCR); dyn<MAXDI/DYNINCR;dyn++) {
			NUMGUESTS = numGuests;
			DYNAMISM = dyn*DYNINCR;
			
			Statistics powerStats = new Statistics();
			Statistics ratingStats = new Statistics();
			Statistics medRatingStats = new Statistics();
			Statistics minRatingStats = new Statistics();
			Statistics maxRatingStats = new Statistics();
			Statistics sumRatingStats = new Statistics();
			Statistics availabilityStats = new Statistics();
			Statistics gcStats = new Statistics();
			Statistics msgStats = new Statistics();
			Statistics lmsgStats = new Statistics();
			
			System.err.print(DYNAMISM+":");
			for(int j = 0; j<ITERATIONS;j++) {
				System.err.print(".");
				
				while(!initialize()) {
					//System.out.println("initialization failed ");
				}
		
				for(int i = 0 ; i<NUMGUESTS;i++) 
					System.out.println("MaxRating for guest " + i + " is " + guests.guests[i].prefVector.elementAt(0).getRating());
				//System.out.println(NUMGUESTS + ","+DYNAMISM+","+j);
				for(int i = 0; i<PARTYLENGTH; i++) {
					boolean playedSong = false;
					guests.runOneIter(); //update preferences, dynamics
					 //select proxies
					//voting should be handled here?
					
					while(!playedSong) {

						MediaMetaData song = guests.pickSong();
						//System.err.print("/");
						//if(guests.isMediaAvailable(song)) {
							System.out.println("Playing song " + song);
							//Media available
							guests.playSong(song);
							playedSong = true;
							//System.err.println("\\");
						/*} else {
							System.out.println("Skipping song " + song);
							//Media unavailable
							guests.skipSong(song);
							
						}*/
					}
				}
				try {
					powerStats.add(guests.getPowerInfo().average());
					Statistics guestRating = guests.getRatingInfo(); 
					ratingStats.add(guestRating.average());
					//System.err.println(guestRating.median());
					//guestRating.dumpSamples();
					medRatingStats.add(guestRating.median());
					minRatingStats.add(guestRating.min());
					maxRatingStats.add(guestRating.max());
					sumRatingStats.add(guestRating.sum());
					availabilityStats.add(guests.getAvailabilityInfo().average()/guests.songCount);
					//System.out.println(numGuests +","+dyn*DYNINCR+","+j+","+guests.getRatingInfo().average());
					
					msgStats.add(guests.getMaxMessageCount());
					lmsgStats.add(guests.getLocMessageCount());
					
					//Record the GiniCoefficient
					GiniCoefficient gc = new GiniCoefficient();
					for(int i = 0; i<numGuests;i++) {
						//System.out.println("Guest " + i + " total sat: " + guests.getRatingInfo(i));
						gc.add(guests.getRatingInfo(i));
						
					}
					
					gcStats.add(gc.getCoef());
					vcsstats.add(guests.vcs.size());
					System.out.println("This GC: " + gc.getCoef() + ", rating: " + guestRating.average() + ", # of VCS  " + guests.vcs.size() +", # of msgs: " + guests.getMaxMessageCount());
					System.out.println("Average GC: " + gcStats.average() + ", avg rating: " + ratingStats.average() + ", # of VCS  " + vcsstats.average() +", median # of msgs: " + msgStats.median());
				} catch (StatisticsException se ) {
					se.printStackTrace();
				}
				
				//guests.printRatingInfo();
				//guests.printPowerInfo();
				}//end of single sim iteration
			System.err.println();
			/*
			 * record statistics
			 */
			try {
				
				rresults[dyn].add(ratingStats.average());
				rresultssd[dyn].add(ratingStats.stdev());
				rmresults[dyn].add(medRatingStats.average());
				rxresults[dyn].add(maxRatingStats.average());
				rnresults[dyn].add(minRatingStats.average());
				rsresults[dyn].add(sumRatingStats.average());
				aresults[dyn].add(availabilityStats.average()/guests.songCount);
				presults[dyn].add(powerStats.average());
				gcresults[dyn].add(gcStats.median());
				msgresults[dyn].add(msgStats.median());
				lmsgresults[dyn].add(lmsgStats.median());
			} catch (StatisticsException se ) {
				se.printStackTrace();
			}
			}//end of dynamic increment
	
		
	}
	try {
	FileWriter aw = new FileWriter(fileprefix+"-avail");
	FileWriter rw = new FileWriter(fileprefix+"-rating-avg");
	FileWriter rxw = new FileWriter(fileprefix+"-rating-max");
	FileWriter rnw = new FileWriter(fileprefix+"-rating-min");
	FileWriter rmw = new FileWriter(fileprefix+"-rating-med");
	FileWriter rsw = new FileWriter(fileprefix+"-rating-sum");
	FileWriter pw = new FileWriter(fileprefix+"-power");
	FileWriter gcw = new FileWriter(fileprefix+"-gc");
	FileWriter msgw = new FileWriter(fileprefix+"-msgs");
	FileWriter lmsgw = new FileWriter(fileprefix+"-lmsgs");
	rw.write("#" + "Iterations: " + ITERATIONS +", DynIncr: " + DYNINCR + ", MinGuests: "+MINGUESTS +", MaxGuests: "+MAXGUESTS+", GuestIncr: "+GUESTINCR+", PartyLength: "+PARTYLENGTH+"\n");
	rw.write("# Proxying on: " + PROXYINGON + " Decay Rate: " + Guest.PREFDECAYRATE + " UseArtistInfo: " + USEARTISTINFO + "\n");
	rw.write("#VCS " + vcsstats.average() +"\n");
	for(int i = (int) (DIBEGIN/DYNINCR) ; i<MAXDI/DYNINCR; i++) {
		aw.write(i*DYNINCR + " ");
		rw.write(i*DYNINCR + " ");
		rxw.write(i*DYNINCR + " ");
		rnw.write(i*DYNINCR + " ");
		rmw.write(i*DYNINCR + " ");
		rsw.write(i*DYNINCR + " ");
		pw.write(i*DYNINCR + " ");
		gcw.write(i*DYNINCR + " ");
		msgw.write(i*DYNINCR + " ");
		lmsgw.write(i*DYNINCR + " ");
		for(int c = 0; c<aresults[i].size();c++) {
			aw.write(aresults[i].elementAt(c) + " ");
			rw.write(rresults[i].elementAt(c) + " " + rresultssd[i].elementAt(c));
			rxw.write(rxresults[i].elementAt(c)/PARTYLENGTH + " ");
			rnw.write(rnresults[i].elementAt(c)/PARTYLENGTH + " ");
			rmw.write(rmresults[i].elementAt(c)+ " ");
			rsw.write(rsresults[i].elementAt(c) + " ");
			pw.write(presults[i].elementAt(c) + " ");
			gcw.write(gcresults[i].elementAt(c) + " ");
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
	msgw.close();
	lmsgw.close();
	} catch (Exception e) {
		e.printStackTrace();
	}
	}
	
	
public static void main(String args[]) {
	
	SmartPartySimulation sps = null;
	sps = new SmartPartySimulation(NUMGUESTS,DYNAMISM);
	if(args.length<1) {
		System.err.println("usage: <program> simoutputprefix");
		System.exit(0);
	
	}
	sps.fileprefix = args[0];
	
	new Thread(sps).start();
	
	}
}
