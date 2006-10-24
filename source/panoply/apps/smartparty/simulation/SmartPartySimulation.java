package panoply.apps.smartparty.simulation;

import java.util.Random;
import java.util.Vector;
import panoply.apps.smartparty.MediaMetaData;
import panoply.utils.SortedVector;
import panoply.utils.Statistics;
import panoply.utils.StatisticsException;

public class SmartPartySimulation implements Runnable {
	
	//static int MEDIAPOOLSIZE = 50; //number of songs at party
	static int NUMGUESTS = 10;
	static int NUMGUESTSONGS = 20;
	static int SONGLENGTH = 3;
	static int PARTYLENGTH = 4; //number of songs in a party
	static double DYNAMISM = 0;
	static int ITERATIONS = 100;
	static double DYNINCR = 0.05;
	static int MAXGUESTS = 25;
	static int MINGUESTS = 5;
	static int GUESTINCR = 5;
	static boolean isRunning = true;
	
	int numRooms;
	int numGroups;
	int occupiedGroupSlots = 0;
	GuestPool guests;
	Vector groups;
	MediaPool pool; // the pool of all media available at the party
	
	Number num;
	
	Random rng = new Random();
	Vector<Double>[] results;
	
	public SmartPartySimulation(int numberOfGuests, double dynamism) {
		//initialize();
		
		results = new Vector[(int) (1/DYNINCR)];
		for(int i = 0; i<1/DYNINCR; i++) {
			results[i] = new Vector<Double>();
		}
	}
	
	public boolean initialize() {
		numRooms = 1;
		pool = new MediaPool();
		rng.setSeed(System.currentTimeMillis());
		try {
			guests = new GuestPool(NUMGUESTS,pool);
		} catch(GuestException ge ) {
			return false;	
		}
		return true;
	}
	
	public void run() {
	for(int numGuests = MINGUESTS; numGuests<=MAXGUESTS; numGuests+=GUESTINCR) {
		System.err.print(numGuests+ " ");
		for(int dyn = 0; dyn<1/DYNINCR;dyn++) {
			NUMGUESTS = numGuests;
			DYNAMISM = dyn*DYNINCR;
			
			Statistics powerStats = new Statistics();
			Statistics ratingStats = new Statistics();
			Statistics availabilityStats = new Statistics();
			
			for(int j = 0; j<ITERATIONS;j++) {
				System.err.print(".");
				
				while(!initialize()) {
					//System.out.println("initialization failed ");
				}
		
				//System.out.println(NUMGUESTS + ","+DYNAMISM+","+j);
				for(int i = 0; i<PARTYLENGTH; i++) {
					boolean playedSong = false;
			
					while(!playedSong) {
						guests.runOneIter();
						MediaMetaData song = guests.pickSong();
						//System.err.print("/");
						if(guests.isMediaAvailable(song)) {
							
							//Media available
							guests.playSong(song);
							playedSong = true;
							//System.err.println("\\");
						} else {
							//Media unavailable
							guests.skipSong(song);
							
						}
					}
				}
				try {
					powerStats.add(guests.getPowerInfo().average());
					ratingStats.add(guests.getRatingInfo().average());
					availabilityStats.add(guests.getAvailabilityInfo().average()/guests.songCount);
					//System.out.println(numGuests +","+dyn*DYNINCR+","+j+","+guests.getRatingInfo().average());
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
				//results[dyn].add(ratingStats.average());
				results[dyn].add(availabilityStats.average());
			} catch (StatisticsException se ) {
				se.printStackTrace();
			}
			}//end of dynamic increment
	
		
	}
	for(int i = 0 ; i<1/DYNINCR; i++) {
		System.out.print(i*DYNINCR + " ");
		for(int c = 0; c<results[i].size();c++) {
			System.out.print(results[i].elementAt(c)/PARTYLENGTH + " ");
		}
		System.out.println();
	}
	}
	
	
public static void main(String args[]) {
	SmartPartySimulation sps = null;
	sps = new SmartPartySimulation(NUMGUESTS,DYNAMISM);
	new Thread(sps).start();
	
	}
}
