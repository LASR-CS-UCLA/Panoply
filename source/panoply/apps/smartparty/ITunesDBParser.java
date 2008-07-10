package panoply.apps.smartparty;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.EOFException;
import java.util.Hashtable;
import java.util.Vector;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;

/**
 * Parses the iTunesDB database on an iPod. 
 * Known to work with 5.5th gen iPod Video, FAT32-formatted. 
 * Suspected to be broken with 6th gen iPod touch, phone.
 * 
 * @author jstoops
 *
 */

public class ITunesDBParser {
	
	// source of SPUDA rating
	int ratingSource = PLAYCOUNTS;
	
	static final int PLAYCOUNTS = 1;	// get SPUDA rating from playcount field
	static final int USERRATINGS = 2;	// get SPUDA rating from user rating field (stars)
	
	boolean parserError = false;	// set to true if things go awry in parsing iTunesDB.
	boolean EOF = false;			// set to true if at end of file.
	
	static String moduleName = "ITunesDBParser";
	
	String mountpoint;	// location that ipod is mounted at in filesystem.
	
	FileInputStream itdb;	// iTunesDB input stream
	long cursor;	// offset from beginning of chunk that cursor is at
	
	
	
	int tracksAdded = 0;	// counter of how many tracks we've parsed so far.
	
	String currentChunkHeader = "";		// of form "mh??"
	long currentChunkHeaderLength;		// length of chunk header in bytes
	long currentChunkTotalLength;		// length of chunk and all children in bytes	
	
	
	ITunesDBParser(String mountpoint) throws IOException{
		
		String IpodRatingSource = SpherePrefs.getProperty("IpodRatingSource", "PlayCounts");
		if (IpodRatingSource.equals("UserRatings"))
			ratingSource = USERRATINGS;
		else if (IpodRatingSource.equals("PlayCounts"))
			ratingSource = PLAYCOUNTS;
		
		// open itunesdb
		// this file contains the metadata, playcounts, ratings,
		// and tons of other info about media on ipod.
		
		this.mountpoint = mountpoint;
		itdb = null;
		try {
			itdb = new FileInputStream(mountpoint + "/iPod_Control/iTunes/iTunesDB");
		} catch (FileNotFoundException fnfe) {
			if(Debug.on) Debug.println(moduleName,Debug.WARNING,"ITunesDBParser: iTunesDB not found. Is the ipod really mounted at " + mountpoint + "?");
			parserError = true;
			return;
		}
		
		if (itdb == null) {
			if(Debug.on) Debug.println(moduleName,Debug.WARNING,"ITunesDBParser: iTunesDB FileInputStream NULL!");
			parserError = true;
			return;
		}
		
		// initialize cursor
		cursor = 0;
		
		//initialize chunk header info
		// read chunk header name (parent of all chunks will be "mhbd"
		currentChunkHeader = getStringOfLength(4);
		
		// read chunk header length
		currentChunkHeaderLength = getNextWordAsLong();
		
		// read chunk total length
		currentChunkTotalLength = getNextWordAsLong();
		
		// verify that we're looking at a mhbd now.
		if (!currentChunkHeader.equals("mhbd")){
			if(Debug.on) Debug.println(moduleName,Debug.WARNING,"ITunesDBParser: Unexpected chunk header, expected mhbd");
			// give up because we got lost in parsing the itunesDB file.
			return;
		}
		
		// children of "mhbd" are "mhsd"
		gotoChildHeader();
		
		// verify that we're looking at a mhsd now.
		if (!currentChunkHeader.equals("mhsd")){
			if(Debug.on) Debug.println(moduleName,Debug.WARNING,"ITunesDBParser: Unexpected chunk header, expected mhsd");
			// give up because we got lost in parsing the itunesDB file.
			return;
		}
		
		// read "mhsd" type, looking for tracklist...
		long mhsdType = getNextWordAsLong();
		
		while (mhsdType != 1){
			gotoSiblingHeader();
			mhsdType = getNextWordAsLong();
		}
		
		// mhsd containing tracklist found.
		// skip down into "mhlt" containing tracklist.
		gotoChildHeader();
		
		// verify that we're looking at a mhlt now.
		if (!currentChunkHeader.equals("mhlt")){
			if(Debug.on) Debug.println(moduleName,Debug.WARNING,"ITunesDBParser: Unexpected chunk header, expected mhlt");
			// give up because we got lost in parsing the itunesDB file.
			return;
		}
		
		gotoChildHeader();
		
		// verify that we're looking at a mhit now.
		if (!currentChunkHeader.equals("mhit")){
			if(Debug.on) Debug.println(moduleName,Debug.WARNING,"ITunesDBParser: Unexpected chunk header, expected mhit");
			// give up because we got lost in parsing the itunesDB file.
			return;
		}
		
	}
	
	public boolean trackReadyToParse(){
		return currentChunkHeader.equals("mhit") && !parserError;
	}
	
	/**
	 * parses a track item in the iTunesDB on the iPod
	 * @return RatedContent contianing track info. Use RatedContent.MediaMetaData.getAbsolutePath() to add to mediaMap.
	 */
	public RatedContent parseTrack() throws IOException {
		
		// if we're not looking at an mhit, we cant parse it.
		if (!trackReadyToParse())
			return null;
		
		// if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"parseTrack: FOUND TRACK ITEM");
		
		// we dont care about the next three fields.
		skipBytes(12);
		if (parserError) return null;
		
		long fileType = getNextWordAsLong();
		if (parserError) return null;
		
		// check that filetype is mp3 (only works on >=5th gen ipods)
		// pretty sure we cant playback aac
		if (fileType != 1297101600 && fileType != 0){
			gotoSiblingHeader();
			if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"parseTrack: SKIPPING TRACK DUE TO FILETYPE MISMATCH");
			return null; // skip this track.
		}
		
		long rating = 0;
		if (ratingSource == USERRATINGS){
			skipBytes(3);
			// get a user-rating for this track on a scale of 0-5
			rating = getNextChar()/20;
			
			// skip 13 other fields that dont matter to us.
			skipBytes(13 * 4);
			
			// skip playcount2 field
			skipBytes(4);
			
		} else if (ratingSource == PLAYCOUNTS){
			// ignore the user rating field
			skipBytes(4);
			
			// skip 13 fields that dont matter to us.
			skipBytes(13 * 4);
			
			// here we are using the playcount2 field as the rating
			rating = getNextWordAsLong();
		}

		// done with mhit header
		gotoChildHeader();
		
		// look at data objects associated with this track 
		
		String title="", location="", album="", artist="", genre="";
		
		while (currentChunkHeader.equals("mhod")){
			
			int mhodType = (int) getNextWordAsLong();
		
			// skip up to the beginning of the mhod string.
			skipBytes(24);
			
			switch(mhodType){
			case 1:
				// title
				title = parseIpodString(bytesLeftInChunk());
				//if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"parseTrack: IPOD TITLE:" + title );
				break;
			case 2:
				// location
				location = parseIpodFileLocation(bytesLeftInChunk());
				//if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"parseTrack: IPOD LOCATION:" + location);
				break;
			case 3:
				// album
				album = parseIpodString(bytesLeftInChunk());
				//if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"parseTrack: IPOD ALBUM:" + album );
				break;
			case 4:
				// artist
				artist = parseIpodString(bytesLeftInChunk());
				//if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"parseTrack: IPOD ARTIST:" + artist );
				break;
			case 5:
				// genre
				genre = parseIpodString(bytesLeftInChunk());
				//if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"parseTrack: IPOD GENRE:" + genre);
				break;
			default:
				// not interested, skip rest of mhod
				gotoSiblingHeader();
			}
		}
		
		// done iterating through all mhods associated with this track
		
		String filename = getFileName(location);
		if (parserError) return null;
		
		MediaMetaData mmd = new MediaMetaData(filename, title, artist, genre, "", "");
		mmd.setAbsolutePath(mountpoint + location);
		
		RatedContent rc = new RatedContent(mmd, rating);
		
		// call out every 200 tracks we've added
		tracksAdded++;
		if (tracksAdded % 200 == 0){
			if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"parseTrack: ADDED TRACK " + tracksAdded);
		}
		
		return rc;
	}
	
	/**
	 * Makes a filename out of the song's parent directory and file name
	 * This is done to ensure that the ipod's short filenames don't collide.
	 * A song and it's parent folder are a unique identifier for a file.
	 * 
	 * @param ipodPath Path to a song of form "/foo/ipod/bar/F14/Au01.mp3". Number of parents doesn't matter.
	 * @return Name to store as filename, i.e. "F14_Au01.mp3"
	 */
	
	private String getFileName(String ipodPath) {
		// get file name from a string containing the path to a file
		// example: getFileName("/foo/foobar/bar.mp3") returns "bar.mp3"
		
		String parentdir = "";
		String filename = "";
		
		for (int i = 0; i < ipodPath.length(); i++){
			if (ipodPath.charAt(i) == '/'){
				parentdir = filename;
				filename = "";
			} else
				filename += ipodPath.charAt(i);
		}
		
		return parentdir + "_" + filename;
		
	}
	
	/**
	 * Converts colons to slashes in the iPod file location
	 * @param stringLength Length of the string to read from iTunesDB
	 * 
	 * @return Song location, directories delimited by '/', relative to iPod mountpoint.
	 */
	
	private String parseIpodFileLocation(long stringLength) throws IOException {
		// read string from itunesdb
		String ipodFormattedLocation = parseIpodString(stringLength);
		if (parserError) return null;
		
		String ret = "";
		
		// convert ':' to '/'
		for (int i = 0; i < ipodFormattedLocation.length(); i++){
			if (ipodFormattedLocation.charAt(i) == ':')
				ret += '/';
			else
				ret += ipodFormattedLocation.charAt(i); 
		}
		
		return ret;
	}
	
	/**
	 * Reads a string from iTunesDB. 
	 * @param stringLength Length of the string to read from iTunesDB
	 * 
	 * @return String read from iTunesDB
	 */
	
	private String parseIpodString(long stringLength) throws IOException {
		String ret = "";
		int i = 0;
		while (i < stringLength){
			Character c = getNextChar();
			if (parserError) return null;
			
			ret += c;
			
			skipBytes(1);
			if (parserError) return null;
			i+=2;
		}
		
		return ret;
	}
	
	/**
	 * skips the rest of this header and goes to the next one
	 * updates:
	 * 		cursor
	 * 		currentChunkHeader
	 * 		currentChunkHeaderLength
	 * 		currentChunkTotalLength
	 *
	 */
	private void gotoSiblingHeader() throws IOException {
		
		// skip to end of current chunk
		skipBytes(currentChunkTotalLength - cursor);
		if (parserError) return;
		
		// reset cursor since we're at the start of a new chunk
		cursor = 0;
		
		// read chunk header name
		currentChunkHeader = getStringOfLength(4);
		if (parserError) return;
		
		// read chunk header length
		currentChunkHeaderLength = getNextWordAsLong();
		if (parserError) return;
		
		// read chunk total length
		currentChunkTotalLength = getNextWordAsLong();
		if (parserError) return;
		
		return;
	}
	
	/**
	 * skips the rest of this header and goes to a child of this chunk
	 * 
	 * updates:
	 * 		cursor
	 * 		currentChunkHeader
	 * 		currentChunkHeaderLength
	 * 		currentChunkTotalLength
	 *
	 */
	private void gotoChildHeader() throws IOException {
		
		// skip to end of current chunk
		skipBytes(currentChunkHeaderLength - cursor);
		if (parserError) return;
		
		// reset cursor since we're at the start of a new chunk
		cursor = 0;
		
		// read chunk header name
		currentChunkHeader = getStringOfLength(4);
		if (parserError) return;
		
		// read chunk header length
		currentChunkHeaderLength = getNextWordAsLong();
		if (parserError) return;
		
		// read chunk total length
		currentChunkTotalLength = getNextWordAsLong();
		if (parserError) return;
		
		return;
	}
	
	/**
	 * @return number of bytes left in the current chunk
	 */
	private long bytesLeftInChunk(){
		return currentChunkTotalLength - cursor;
	}
	
	/**
	 * @return number of bytes left in the current chunk's header
	 */
	private long bytesLeftInChunkHeader() {
		return currentChunkHeaderLength - cursor;
	}
	
	/**
	 * @param n	Number of bytes to skip
	 * 
	 */

	private void skipBytes(long n) throws IOException {
		
		itdb.skip(n);
		 
		// update cursor
		cursor += n;
	}
	
	/**
	 * Returns true if next bytes in stream fis match up with characters in string s.
	 * Advances cursor s.length bytes regardless of return value.
	 * @param s String to match characters against
	 * 
	 * @return true if characters match string s, false otherwise.
	 */
	
	private boolean nextCharsAre(String s) throws IOException {
		boolean r = true;
		for (int i = 0; i < s.length(); i++){
			Character c = getNextChar();
			if (s.charAt(i) != c)
				r = false;
		}
		
		return r;
	}
	
	/**
	 * 
	 * @param length Length of string to read
	 * @return String read from FileInputStream.
	 */
	
	private String getStringOfLength(int length) throws IOException {
		String ret = "";
		for (int i = 0; i < length; i ++){
			Character c = getNextChar();
			
			ret += c;
		}
		
		return ret;
	}
	
	/**
	 * Reads a character and updates the cursor position
	 * @return next character in that input stream
	 */
	
	private Character getNextChar() throws IOException {
		Character r = null;

		r = (char) itdb.read();

		
		// update cursor position
		cursor++;
		
		return r;
	}
	
	/**
	 * 
	 * @return		value of word as unsigned int (stored in a long to maintain magnitude.)
	 */
	
	private long getNextWordAsLong() throws IOException {
		short nextWord[] = new short[4];
		
		for (int i = 0; i < 4 ; i++ ) {
			nextWord[i] = (short) itdb.read();
		}
				
		long r = 0;
		r += nextWord[0];
		r += nextWord[1] * 256;
		r += nextWord[2] * 256 * 256;
		r += nextWord[3] * 256 * 256 * 256;
		cursor += 4;
		return r;
	}
	
}
