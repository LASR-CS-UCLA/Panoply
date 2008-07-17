package panoply.apps.smartparty;

import java.io.File;
import java.io.Serializable;
import java.util.Hashtable;

public class MediaHistory implements Serializable{
	Hashtable<String, Integer> filenameHistory = new Hashtable<String, Integer>();
	Hashtable<String, Integer> metadataHistory = new Hashtable<String, Integer>();
	
	public MediaHistory(){
		
	}
	
	/**
	 * constructor for compatibility with old Smart Party protocol that doesn't send a whole MediaHistory object.
	 * @param filenameHistory List of filenames already played.
	 */
	public MediaHistory(Hashtable<String, Integer> filenameHistory){
		this.filenameHistory = filenameHistory;
	}
	
	/**
	 * Get the filename history for use with old SmartParty protocol
	 * @return Hashtable containing filename history
	 */
	public Hashtable<String, Integer> getOldHistory(){
		return filenameHistory;
	}
	
	/**
	 * Sees if MediaMetaData is in history
	 * @param mmd Metadata to lookup
	 * @return	true if present in history
	 */
	boolean contains(MediaMetaData mmd){
		if (mmd == null) return false;
		return metadataHistory.containsKey(MediaMetaData.generalizeArtistTitle(mmd.artist, mmd.title));
	}
	
	/**
	 * Sees if filename is in history
	 * @param filename filename to lookup
	 * @return true if present in history
	 */
	boolean contains(String filename){
		return filenameHistory.containsKey(filename);
	}
	
	/**
	 * Adds MediaMetaData to history
	 * @param mmd Metadata to add to history
	 */
	void put(MediaMetaData mmd){
		if (mmd == null) return;
		String key = MediaMetaData.generalizeArtistTitle(mmd.artist, mmd.title);
		if (key != null)
			metadataHistory.put(key, 1);
	}
	
	/**
	 * Adds a file to history
	 * @param filename filename to add to history
	 */
	void put(String file){
		String filename = null;
		
		// see if file argument is a path.
		if (file.lastIndexOf(File.separatorChar) == -1)
			filename = file;
		else
			filename = file.substring(file.lastIndexOf(File.separatorChar) + 1);
		
		filenameHistory.put(filename, 1);
		
		MediaMetaData mmd = new MediaMetaData(file, true);
		String key = MediaMetaData.generalizeArtistTitle(mmd.artist, mmd.title);
		if (key != null)
			metadataHistory.put(key, 1);
	}
	
	/**
	 * Write history contents to stdout
	 */
	void print() {
		System.out.print("Filename history: ");
		for (String x : filenameHistory.keySet()){
			System.out.print(x + ' ');
		}
		System.out.print("\nMetadata history: ");
		for (String x : metadataHistory.keySet()){
			System.out.print(x + ' ');
		}
		System.out.print('\n');
	}
	
	/**
	 * Clears the history.
	 */
	void clear() {
		filenameHistory.clear();
		metadataHistory.clear();
	}
}
