package panoply.apps.smartparty.simulation;

import java.util.Hashtable;
import java.util.Vector;

import panoply.apps.smartparty.MediaMetaData;
import panoply.utils.GiniCoefficient;
import panoply.utils.Statistics;
import panoply.utils.StatisticsException;

/**
 * Class that encapsulates all the tasks needed to execute an iteration of the Smart Party Simulation.
 * Provides access to necessary statistics.
 * @author jstoops
 *
 */
public class PartyIteration implements Runnable {
	/**
	 * Number of the iteration that this instance is running. Also used to seed the random number generator.
	 */
	int iterationNumber;
	
	/**
	 * The {@link GuestPool} for this iteration.
	 */
	GuestPool guestpool = null;

	/**
	 * Stores the mean rating for each round.
	 */
	double[] ratingPerRoundStats = new double[SmartPartySimulation.PARTYLENGTH];

	/**
	 * Stores the instantaneous fairness for each round.
	 */
	double[] gcPerRoundStats = new double[SmartPartySimulation.PARTYLENGTH];

	/**
	 * Stores the number of room changes in each round.
	 */
	double[] roomChangePerRoundStats = new double[SmartPartySimulation.PARTYLENGTH];

	/**
	 * Stores the standard deviation of room populations for each round.
	 */
	double[] roomPopStDevStats = new double[SmartPartySimulation.PARTYLENGTH];

	/**
	 * Stores the satisfaction per user per round gained from song preference hits each round.
	 */
	Vector<Vector<Double>> songhitsatStats = new Vector<Vector<Double>>();

	/**
	 * Stores the satisfaction per user per round gained from artist preference hits each round.
	 */
	Vector<Vector<Double>> artisthitsatStats = new Vector<Vector<Double>>();

	/**
	 * Stores the satisfaction per user per round gained from precalculated rating prediction hits each round.
	 */
	Vector<Vector<Double>> cfsonghitsatStats = new Vector<Vector<Double>>();
	
	/**
	 * Stores the satisfaction per user per round gained from per-party rating prediction hits each round.
	 */
	Vector<Vector<Double>> partycfsonghitsatStats = new Vector<Vector<Double>>();
	
	/**
	 * Stores songs that are playing for the first time in this simulation.
	 * At the end of the iteration, these songs are merged with {@link SmartPartySimulation#uniqueSongs}.
	 */
	Hashtable<String, Integer> uniqueSongs = new Hashtable<String, Integer>();
	
	/**
	 * Reference to Smart Party Simulation so we can store statistics after running the iteration.
	 */
	SmartPartySimulation spsParent;

	/**
	 * Create a new PartyIteration object to compute statistics for one iteration.
	 * @param iterationNumber Number of the iteration.
	 * @param spsParent Reference to the {@link SmartPartySimulation} object creating this PartyIteration.
	 */
	public PartyIteration (int iterationNumber, SmartPartySimulation spsParent){
		this.iterationNumber = iterationNumber;
		this.spsParent = spsParent;
		
		while (guestpool == null)
			attemptCreateGuestPool();
		
		//regenerate guestpool if necessary.
		guestpool.regenerate();
	}
	
	/**
	 * Create the {@link GuestPool} object. May not succeed, since guests may not have enough unique media.
	 * @return True if creation succeeded.
	 */
	public boolean attemptCreateGuestPool(){
		try {
			guestpool = new GuestPool(SmartPartySimulation.NUMGUESTS, new MediaPool(), iterationNumber);
		} catch (GuestException ge) {
			guestpool = null;
			return false;
		}
		return true;
	}

	@Override
	public void run() {
		for (int i = 0; i < SmartPartySimulation.NUMGUESTS; i++)
			System.out.println("MaxRating for guest "
					+ i
					+ " is "
					+ guestpool.guests[i].prefVector.elementAt(0).getRating());

		for (int i = 0; i < SmartPartySimulation.PARTYLENGTH; i++) {
			boolean playedSong = false;

			if (i == 0)
				guestpool.runOneIter(false);	// guests dont move in first round.
			else
				guestpool.runOneIter(true);
			// update preferences, dynamics
			// select proxies
			// voting should be handled here?
			// guests move around.

			// song is selected and played.
			while (!playedSong) {
				Vector<MediaMetaData> songs = guestpool.pickSong();

				for (int ithRoom = 0; ithRoom < SmartPartySimulation.NUMROOMS; ithRoom++)
					System.out.println("Playing song " + songs.elementAt(ithRoom) + " in room " + ithRoom);
				
				for (MediaMetaData song : songs){
					if (song == null) continue;
					String songname = song.getFilename();
					if (!spsParent.uniqueSongs.containsKey(songname) && !uniqueSongs.containsKey(songname))
						uniqueSongs.put(songname,1);
				}
				// Media available
				guestpool.playSong(songs);

				// print instantaneous fairness for this round
				System.out.println("GC: "  + guestpool.getInstantRatingGC());

				guestpool.printRoomPopulations();
				guestpool.printInstantRatingGCPerRoom();
				playedSong = true;

			}
			
			ratingPerRoundStats[i] = guestpool.getLastRoundMeanRating();
			gcPerRoundStats[i] = guestpool.getInstantRatingGC();
			roomChangePerRoundStats[i] = guestpool.getLastRoundRoomChangesPerGuest();
			roomPopStDevStats[i] = guestpool.getRoomPopulationStDev();
			
			songhitsatStats.add(guestpool.getLastRoundHitTypeRatings(Guest.SONG));
			artisthitsatStats.add(guestpool.getLastRoundHitTypeRatings(Guest.ARTIST));						
			cfsonghitsatStats.add(guestpool.getLastRoundHitTypeRatings(Guest.CFSONG));
			partycfsonghitsatStats.add(guestpool.getLastRoundHitTypeRatings(Guest.PARTYCF));
		}
		
		submitStatsToSPS();
	}

	/**
	 * @return Return the iteration number that we are running.
	 */
	public int getIterationNumber() {
		return iterationNumber;
	}

	/**
	 * Send our statistics back to the {@link SmartPartySimulation}.
	 */
	void submitStatsToSPS(){
		// gather end of iteration statistics.
		try {
			// make sure we have unique access to the SmartPartySimulation.
			synchronized (spsParent.lock) {
				
				for (int round = 0; round < spsParent.PARTYLENGTH; round++){
					spsParent.gciStats.add(gcPerRoundStats[round]);
					spsParent.roomChangePerRoundStats[round].add(roomChangePerRoundStats[round]);
					spsParent.ratingPerRoundStats[round].add(ratingPerRoundStats[round]);
					spsParent.gcPerRoundStats[round].add(gcPerRoundStats[round]);
					spsParent.roomPopStDevStats[round].add(roomPopStDevStats[round]);
					spsParent.songhitsatStats[round].add(songhitsatStats.elementAt(round));
					spsParent.artisthitsatStats[round].add(artisthitsatStats.elementAt(round));
					spsParent.cfsonghitsatStats[round].add(cfsonghitsatStats.elementAt(round));
				}
				
				spsParent.powerStats.add(guestpool.getPowerInfo().average());
				Statistics guestRating = guestpool.getRatingInfo();
				spsParent.ratingStats.add(guestRating.average());
				// System.err.println(guestRating.median());
				// guestRating.dumpSamples();
				spsParent.medRatingStats.add(guestRating.getData());
				//medIQURatingStats.add(guestRating.seventyFifthQuartile());
				//medIQDRatingStats.add(guestRating.twentyFifthQuartile());
				spsParent.minRatingStats.add(guestRating.min());
				spsParent.maxRatingStats.add(guestRating.max());
				spsParent.sumRatingStats.add(guestRating.sum());
				spsParent.availabilityStats.add(guestpool.getAvailabilityInfo().average()
						/ guestpool.songCount);
				// System.out.println(numguests
				// +","+dyn*DYNINCR+","+j+","+guestpool.getRatingInfo().average());
				spsParent.msgStats.add(guestpool.getMaxMessageCount());
				spsParent.lmsgStats.add(guestpool.getLocMessageCount());

				int roomChangeSum = 0;
				for (int i = 0; i < spsParent.NUMGUESTS; i++)
					roomChangeSum += guestpool.guests[i].numRoomChanges;
				spsParent.roomchangeStats.add(roomChangeSum / spsParent.NUMGUESTS);

				// Record the GiniCoefficient
				GiniCoefficient gc = new GiniCoefficient();
				for (int i = 0; i < guestpool.numGuests; i++) {
					// System.out.println("Guest " + i + " total sat: "
					// + guestpool.getRatingInfo(i));
					gc.add(guestpool.getRatingInfo(i));
				}
				spsParent.gcStats.add(gc.getCoef());

				for (int room = 0; room < spsParent.NUMROOMS; room++){
					spsParent.roomPopStats[room].add(guestpool.roomPopStats[room].average());
				}

				spsParent.songhitStats.add(guestpool.getSongHits());
				spsParent.artisthitStats.add(guestpool.getArtistHits());
				spsParent.cfsonghitStats.add(guestpool.getCFSongHits());
				spsParent.partycfsonghitStats.add(guestpool.getPartyCFSongHits());
				spsParent.songmissStats.add(guestpool.getSongMisses());
				
				for (String songname : uniqueSongs.keySet()){
					spsParent.uniqueSongs.put(songname, 1);
				}

				spsParent.vcsstats.add(guestpool.vcs.size());
				System.out.println("This GC: " + gc.getCoef()
						+ ", rating: " + guestRating.average()
						+ ", # of VCS  " + guestpool.vcs.size()
						+ ", # of lmsgs: " + guestpool.getLocMessageCount());
				System.out.println("Average GC: " + spsParent.gcStats.average()
						+ ", avg rating: " + spsParent.ratingStats.average()
						+ ", # of VCS  " + spsParent.vcsstats.average()
						+ ", median # of lmsgs: " + spsParent.lmsgStats.median());
				System.out.println("GC (instant): " + spsParent.gciStats.median());
				
				spsParent.iterationsComplete++;
				spsParent.numIterationThreadsRunning--;
				spsParent.lock.notify();
			}
		} catch (StatisticsException se) {
			se.printStackTrace();
		}
	}
	
}
