package panoply.apps.smartparty.simulation;

import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Random;
import java.util.Vector;
import panoply.apps.smartparty.MediaMetaData;

public class MediaPool {
	
	Vector<MediaMetaData> mediaMetaData;
	Vector<String> genres;
	Vector<String> artists;
	Vector<int []> mediaStats;
	Hashtable<MediaMetaData,Integer> mediaCount;
	Random rng = new Random();
	
	public MediaPool() {
		mediaMetaData = new Vector<MediaMetaData>();
		mediaStats = new Vector<int []>();
		genres = new Vector<String>();
		artists = new Vector<String>();
		mediaCount = new Hashtable<MediaMetaData,Integer>();
		initialize();
	}
	
	void initialize() {
	/*
		for(int i = 0 ; i<SmartPartySimulation.MEDIAPOOLSIZE; i++) {
			MediaMetaData mmd = new MediaMetaData("Song title " + i,"Song title " + i, "Artist","Genre","Period","Tone");
			if(!genres.contains(mmd.getGenre())) genres.add(mmd.getGenre());
			if(!artists.contains(mmd.getArtist())) artists.add(mmd.getArtist());
			int [] stats = new int[] { 0, 0 } ; //total copies, currently available
	//		System.out.println("Adding " + mmd + " to database.");
			mediaMetaData.add(mmd);
			mediaStats.add(stats);
		}*/
		rng.setSeed(System.currentTimeMillis());
	}
	
	//generate a media profile for a guest
	Vector<MediaMetaData> generateProfile() {
		Vector<MediaMetaData> profile = new Vector<MediaMetaData>();
		//add entries to profile
		return profile;
	}
	/*
	Vector<MediaMetaData> getContent(int numSongs) {
		Vector<MediaMetaData> contentVec = new Vector<MediaMetaData>(numSongs);
		MediaMetaData entry = mediaMetaData.elementAt(rng.nextInt(SmartPartySimulation.MEDIAPOOLSIZE));
		while(contentVec.size()<numSongs) {
			while(contentVec.contains(entry)) {
				entry = mediaMetaData.elementAt(rng.nextInt(SmartPartySimulation.MEDIAPOOLSIZE));
			}
			contentVec.add(entry);
		}
		return contentVec;
	}*/
	
	public MediaMetaData getContentDescriptor(String filename) {
		for(MediaMetaData mmd : mediaMetaData) {
			if(mmd.getFilename().equals(filename)) return mmd;
		}
		return null;
	}
	
	Enumeration<MediaMetaData> getSongs() {
		return mediaMetaData.elements();
	}
	
	public void cleanup(int threshold) {
		Hashtable<MediaMetaData,Integer> newMediaCount = new Hashtable<MediaMetaData,Integer>();
		for(MediaMetaData title : mediaCount.keySet()) {
			Integer count = mediaCount.get(title);
			
			if(count<(threshold+1)) {
				
				//mediaCount.remove(title);
				mediaMetaData.remove(title);
			} else {
				//System.out.println(title+","+count);
				newMediaCount.put(title,count);
			}
		}
		mediaCount = newMediaCount;
	}
}
