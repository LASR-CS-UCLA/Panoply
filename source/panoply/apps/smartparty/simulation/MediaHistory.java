package panoply.apps.smartparty.simulation;
import java.util.Vector;

/*
 * MediaHistory class
 * 
 * + each guest has a MediaHistory object to track satisfaction in various rooms
 * 
 * + keeps track of the satisfaction from the last <historyLength> songs played in all rooms
 * 
 * + based on this and the mobility model, the MediaHistory object can tell the guest
 * 	 which room will yield them the most satisfaction.
 */

public class MediaHistory {
	double[][] roomHistory;

	/*
	 * first dimension is a room
	 * second dimension is satisfaction from a song n songs ago
	 * 
	 * examples: 
	 * roomHistory[1][2] is the satisfaction that would 
	 * have been derived from the song played 2 songs ago in
	 * room 1.
	 * 
	 * roomHistory[0][0] is the satisfaction derived from the song
	 * currently playing in room 0.
	 * 
	 * a satisfaction value of -1 indicates that no song was played at that time.
	 */

	double[] heardHistory;
	/*
	 * history of satisfaction gained from songs heard in this room
	 * motivation: a user may have just moved to a new room
	 * 		satisfaction with the room should not be based on
	 * 		songs played in the last room nor songs played in
	 * 		this room before the user arrived.
	 * 
	 * cleared upon entering a new room.
	 * 
	 * -1 means no song heard
	 * satisfaction tracked for SmartPartySimulation.MEDIAHISTORYLENGTH songs.
	 */
	
	Guest guest;	// guest who owns this MediaHistory object
	int numSongsHeardHere = 0; //number of songs heard in this room
	
	MediaHistory(Guest g) {
		 this.roomHistory = new double[SmartPartySimulation.NUMROOMS][SmartPartySimulation.MEDIAHISTORYLENGTH[SmartPartySimulation.MOBILITYMODEL]];
		 // -1 indicates no song played so we initialize roomHistory to -1.
		 for (int i = 0; i < roomHistory.length; i++)
			 for (int j = 0; j < roomHistory[i].length; j++)
				 roomHistory[i][j] = -1;		 
		 
		 this.heardHistory = new double[SmartPartySimulation.MEDIAHISTORYLENGTH[SmartPartySimulation.MOBILITYMODEL]];
		 //-1 indicates no song played so we initialize roomHistory to -1.
		 for (int i=0; i < heardHistory.length; i++)
			 heardHistory[i] = -1;
		 
		 this.guest = g;		 
	}
	
	void recordSatisfaction(Vector<Double> sats, int currentRoom){
		// shift each room's satisfaction up an index to make room for incoming satisfaction at roomHistory[room][0]
		double newRoomHistory[][] = new double[SmartPartySimulation.NUMROOMS][SmartPartySimulation.MEDIAHISTORYLENGTH[SmartPartySimulation.MOBILITYMODEL]];
		
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++)
			for (int i = 0; i < SmartPartySimulation.MEDIAHISTORYLENGTH[SmartPartySimulation.MOBILITYMODEL] - 1; i++)
				newRoomHistory[room][i+1] = roomHistory[room][i];
		
		roomHistory = newRoomHistory;
		
		// record new incoming satisfaction values
		for (int room = 0; room < SmartPartySimulation.NUMROOMS && room < sats.size(); room++)
			roomHistory[room][0] = sats.elementAt(room);
		
		
		// shift heardHistory down to make room for new satisfaction
		double newHeardHistory[] = new double[SmartPartySimulation.MEDIAHISTORYLENGTH[SmartPartySimulation.MOBILITYMODEL]];
		
		// copy heardHistory values to new history
		for (int i = 0; i < SmartPartySimulation.MEDIAHISTORYLENGTH[SmartPartySimulation.MOBILITYMODEL] - 1; i++)
			newHeardHistory[i+1] = heardHistory[i];
		
		newHeardHistory[0] = sats.elementAt(currentRoom);	//record sat of song last played in current room.
		
		heardHistory = newHeardHistory;
		
		// update number of songs heard in this room
		if (numSongsHeardHere < SmartPartySimulation.MEDIAHISTORYLENGTH[SmartPartySimulation.MOBILITYMODEL])
			numSongsHeardHere++;
	}
	
	void guestChangedRooms(){
		this.heardHistory = new double[SmartPartySimulation.MEDIAHISTORYLENGTH[SmartPartySimulation.MOBILITYMODEL]];
		//-1 indicates no song played so we initialize roomHistory to -1.
		 for (int i=0; i < heardHistory.length; i++)
			 heardHistory[i] = -1;
		 
		 numSongsHeardHere = 0;
	}
	
	int highestAvgSatRoom(){
		/*
		 * this function finds the room with highest avg satisfaction 
		 * over the history kept in MediaHistory
		 */
		
		double avgsat[] = new double[SmartPartySimulation.NUMROOMS];
		
		// calculate average satisfaction for each room
		for (int i=0; i < SmartPartySimulation.NUMROOMS; i++)
			avgsat[i] = averageSatisfactionInRoom(i);
		
		double maxsat = -1;
		
		for (int i=0; i < SmartPartySimulation.NUMROOMS; i++)
			if (avgsat[i] > maxsat)
				maxsat = avgsat[i];
		
		//pick at random if rooms have equivalent maximum satisfactions
		Vector<Integer> rooms = new Vector<Integer>();
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++)
			if (avgsat[room] == maxsat)
				rooms.add(room);
		
		return rooms.elementAt(guest.rng.nextInt(rooms.size()));
	}
	
	int highestAvgSatRoom(int excludeRoom){
		/*
		 * this function finds the room with highest avg satisfaction 
		 * over the history kept in MediaHistory
		 * 
		 * same as above but excludes excludeRoom argument from consideration
		 */
		
		double avgsat[] = new double[SmartPartySimulation.NUMROOMS];
		
		// calculate average satisfaction for each room
		for (int i=0; i < SmartPartySimulation.NUMROOMS; i++)
			avgsat[i] = averageSatisfactionInRoom(i);
		
		double maxsat = -1;
		
		for (int i=0; i < SmartPartySimulation.NUMROOMS; i++)
			if (avgsat[i] > maxsat && i != excludeRoom)
				maxsat = avgsat[i];
		
		//pick at random if rooms have equivalent maximum satisfactions
		Vector<Integer> rooms = new Vector<Integer>();
		for (int room = 0; room < SmartPartySimulation.NUMROOMS; room++)
			if (avgsat[room] == maxsat && room != excludeRoom)
				rooms.add(room);
		
		return rooms.elementAt(guest.rng.nextInt(rooms.size()));
	}
	
	double averageSatisfactionInRoom(int room){
		/*
		 * returns the average satisfaction in room <room>
		 * across historyLength songs.
		 * 
		 * guaranteed to return >= 0 as long as sats are positive
		 */
		
		double sum = 0;
		int numSongs = 0;
		for (int i = 0; i < roomHistory[room].length; i++)
			if (roomHistory[room][i] >= 0){
				//we only average values in which songs were played.
				//-1 indicates no song played at that time.
				sum += roomHistory[room][i];
				numSongs++;
			}
		
		return sum/roomHistory[room].length;
	}
	
	int numSongsHeardHere() {
		// returns the number of songs heard since we've been in this room
		// up to MEDIAHISTORYLENGTH

		return numSongsHeardHere;
	}
	
	 double avgSatWhilePresent() {
		 // returns the average satisfaction gained since we arrived to this room.
		 
		 // if we've heard no songs yet, we return 0.0
		 if (numSongsHeardHere == 0.0) return 0.0;
		 
		 double sum = 0;
		 
		 for (int i = 0; i < heardHistory.length; i++)
			 if (heardHistory[i] >= 0)
				 sum += heardHistory[i];
		 
		 return sum / numSongsHeardHere; 
	 }
}
