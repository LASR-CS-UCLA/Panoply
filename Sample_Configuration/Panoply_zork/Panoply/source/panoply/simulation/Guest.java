package panoply.simulation;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Hashtable;
import java.util.Random;
import java.util.Vector;

public class Guest  {
	Vector songs;
	Vector songValues;
	Hashtable overlap = new Hashtable();
	static Random rng = new Random();
	static String[] allSongs;
	Vector<Guest> peers;
	Guest   leader;
	boolean isConnected = false;
	int id;
	
	static {
		try {
			rng.setSeed(System.currentTimeMillis());
			Vector songVector = new Vector();
			FileInputStream fis = new FileInputStream("lastfm-top100");
			BufferedReader br = new BufferedReader(new InputStreamReader(fis));
			while(br.ready())
				songVector.add(br.readLine());
			allSongs = new String[songVector.size()];
			for(int i = 0;i<songVector.size();i++)
				allSongs[i] = (String) songVector.elementAt(i);
		} catch (FileNotFoundException fnfe) {System.out.println("Can't find lastfm-top100"); allSongs = null;}
		  catch(IOException ie) { ie.printStackTrace(); allSongs = null;}
	}
	
	public Guest(int id, int numSongs) {
		this.id = id;
		rng.setSeed(System.currentTimeMillis()+id);
		if(numSongs == 0) numSongs++;
		songs = new Vector();
		peers = new Vector<Guest>();
		for(int i = 0; i < numSongs; i++) {
			String aSong = allSongs[Math.abs(rng.nextInt()) % 100];
			while(songs.contains(aSong)) 
				aSong = allSongs[Math.abs(rng.nextInt()) % 100];
			songs.add(aSong);
			
		}
		
	}

	public void timeStep() {
		
	}
	
	public void updateOverlap(Guest[] guests) {
		overlap = new Hashtable();
		for(int i = 0;i< songs.size();i++)
			overlap.put(songs.elementAt(i),new Integer(1));
		
		if(peers.size()>0)
			for(int i = 0;i<peers.size();i++) {
				Vector peerSongs = peers.elementAt(i).songs;
				for(int j = 0;j< peerSongs.size();j++) {
					Integer songVal = (Integer) overlap.get(peerSongs.elementAt(j));
					if(songVal==null)
						overlap.put(peerSongs.elementAt(j),new Integer(1));
					else
						overlap.put(peerSongs.elementAt(j),++songVal);
				}
			}
		
		for(int i = 0;i<guests.length;i++) {
			Guest tGuest = guests[i];
			Vector guestSongs = tGuest.songs;
			for(int j = 0;j<guestSongs.size();j++) {
				Integer songVal = (Integer) overlap.get(guestSongs.elementAt(j));
				if(songVal == null) {
					overlap.put(guestSongs.elementAt(j),new Integer(1));
				}
				else {
					//
					overlap.put(guestSongs.elementAt(j),++songVal);
				}
			}
			if(tGuest.peers.size()>0) {
				for(int k=0;k<tGuest.peers.size();k++) {
					Vector peerSongs = tGuest.peers.elementAt(k).songs;
					for(int j = 0;j< peerSongs.size();j++) {
						Integer songVal = (Integer) overlap.get(peerSongs.elementAt(j));
						if(songVal==null)
							overlap.put(peerSongs.elementAt(j),new Integer(1));
						else
							overlap.put(peerSongs.elementAt(j),++songVal);
					}
				}
					 
			}
			
		}
			
	}
	
	public float calculateOverlap() {
		Integer runningTotal = 0;
		for(int i = 0;i<songs.size();i++)
			runningTotal += (Integer) overlap.get(songs.elementAt(i));
		
		//System.out.println("RunningTotal: " + runningTotal);
		//System.out.println("Num of Songs: " + songs.size());
		float overlapVal = runningTotal/(float)songs.size();
		return overlapVal;
	}
	
	public float songFraction() {
		return ((float) overlap.size()) / ((float) songs.size());
	}
	
	public String toString() {
		return new String("Guest ("+id+","+songs.size()+")");
	}
}
