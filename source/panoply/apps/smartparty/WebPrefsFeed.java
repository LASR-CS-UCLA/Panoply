package panoply.apps.smartparty;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Date;
import java.util.Hashtable;
import java.util.Vector;
import panoply.utils.debug.Debug;

/**
 * 
 * @author jstoops
 *
 */
public class WebPrefsFeed {
	static final String ModuleName = "WebPrefsFeed";
	
	// begin feed type constants
	static final int TOP50TRACKS = 0;
	static final int TOP50ARTISTS = 1;
	// end feed type constants
	
	// names of users for whom we have already looked up toptracks.txt
	static Vector<String> trackDownloads = new Vector<String>();
	
	// names of users for whom we have already looked up topartists.txt
	static Vector<String> artistDownloads = new Vector<String>();
	
	// location to cache last.FM feeds
	static String webPrefsCacheDir = "webprefs-cache" + File.separatorChar;
	
	// how long to trust feeds we have cached before refetching (in miliseconds)
	static long milisecondsBeforeFeedGoesStale = 24 * 3600 * 1000;	// 24 hours
	
	// whether or not this instance is the first instance
	// used to determine if we need to check for the presence of the cache directory
	static boolean firstInstance = true;
	
	// name of the user for whom this object will get feeds
	String sphereName;
	
	// location of the feed. 
	String url;
	
	// type of feed, see constants above.
	int feedType;
	
	/**
	 * Access a new feed from last.FM
	 * @param sphereName name of the user for whom to get preference data
	 * @param url URL of feed to retrieve
	 * @param feedType Type of feed. Determines filename and keeps track of download attempts.
	 */
	public WebPrefsFeed(String sphereName, String url, int feedType){
		this.sphereName = sphereName;
		this.url = url;
		this.feedType = feedType;
		
		if (firstInstance){
			// check that cache directory exists.
			firstInstance = false;
			
			File cachedir = new File(webPrefsCacheDir);
			
			if (cachedir.exists() && !cachedir.isDirectory()){
				Debug.println(ModuleName, Debug.INFO, "Expected " + cachedir + "to be a directory, not a file. Using working directory...");
				setCacheDir(".");
			}
			
			if (!cachedir.exists()){
				boolean success = cachedir.mkdir();
				if (success) {
			    	Debug.println(ModuleName, Debug.INFO, "Directory: " + webPrefsCacheDir + " created");
				}
		    }
		}
	}
	
	/**
	 * Look up the track preference data for a user on Last.FM
	 * 
	 * @return	(String item, Integer playcount) pairs, null if unavailable.
	 */
	
	public Hashtable<String, Integer> lookupFeed(){
		Debug.println(ModuleName, Debug.INFO, "Querying web track preference data for user " + sphereName);
		
		if (feedIsCached() && !cachedCopyIsStale())
			Debug.println(ModuleName, Debug.INFO, "Using cached track feed data for " + sphereName);
		else {
			if (!alreadyDownloaded()){
				boolean downloaded = downloadFeed();
				
				if (!downloaded) return null;
			}
		}
		
		return parseWebFeed();		
	}
	
	/**
	 * Parse a feed downloaded from last.fm
	 * 
	 * @return	(String description, Integer playcount) pairs, null if unavailable.
	 */
	private Hashtable<String, Integer> parseWebFeed() {
		Hashtable<String,Integer> lastFMData = new Hashtable<String,Integer>();
		
		String filename = getFeedFilename();
		
		try {
		    // open the lastfm file
		    FileInputStream fis = null;
			try {
				fis = new FileInputStream(filename);
			} catch (FileNotFoundException fnfe) {
				System.out.println("Cannot open " + filename);
				return null;
			}
			
			BufferedReader br = new BufferedReader(new InputStreamReader(fis));

			while(br.ready()) {
				// each line is of the format ",[playcount],[artist] - [title]"
				String line = br.readLine();
				// locate commas
				int pos1 = line.indexOf(",");
				int pos2 = line.indexOf(",", pos1 + 1);
				if(pos1 == -1 || pos2 == -1) break;
				lastFMData.put(line.substring(pos2+1), Integer.valueOf(line.substring(pos1+1, pos2)));
			}
		    
		} catch (IOException e) {
			e.printStackTrace();
		}
		
		return lastFMData;
	}
	
	/**
	 * Get data from Last.FM
	 * @return true if successful, false if failed.
	 */
	
	private boolean downloadFeed(){
		String filename = getFeedFilename();
		
		// save user's toptracks.txt to [username]-toptracks.txt
	    String[] wgetCommand = new String[]{"wget", "-O", filename, url};
	    
	    Process child = null;
	    
	    try{
	    	child = Runtime.getRuntime().exec(wgetCommand);
	    } catch (IOException ioe){ ioe.printStackTrace(); } 
	    
	    try {
	    	// wait for wget to exit before continuing.
	    	if (child != null) child.waitFor();
		} catch (InterruptedException ie){
			ie.printStackTrace();
		}
		
	    // add user to list of users we've already attempted to get preference data for.
		if (feedType == TOP50ARTISTS)
			artistDownloads.add(sphereName);
		else if (feedType == TOP50TRACKS)
			trackDownloads.add(sphereName);
	    
	    // if wget failed return false
	    if (child.exitValue() != 0) return false;
	    
	    return true;
	}
	/**
	 * 
	 * @param feedType type of last.fm feed (see LastFMFeed constants)
	 * @return name of the file the feed is stored in
	 */
	String getFeedFilename(){
		String suffix = null;
		if (feedType == TOP50TRACKS)
			suffix = "-toptracks.txt";
		else if (feedType == TOP50ARTISTS)
			suffix = "-topartists.txt"; 
		
		return webPrefsCacheDir + sphereName + suffix;
	}
	
	/**
	 * Checks to see if we have a copy of the feed locally
	 * @return true if feed is cached locally in lastFMCacheDir, false otherwise
	 */
	boolean feedIsCached(){
		return new File(getFeedFilename()).exists();
	}
	
	/**
	 * see if we have already attempted to download this feed during this party.
	 * @return true if downloading feed was already attempted.
	 */
	boolean alreadyDownloaded(){
		if (feedType == TOP50TRACKS)
			return trackDownloads.contains(sphereName);
		else if (feedType == TOP50ARTISTS)
			return artistDownloads.contains(sphereName);
		
		return false;
	}
	
	/**
	 * Sets location to cache web feed data
	 * @param d directory to cache web feeds
	 */
	static void setCacheDir(String d){
		
		if (d.length() > 0 && d.charAt(d.length() - 1) != File.separatorChar)
			webPrefsCacheDir = d + File.separatorChar;
		else 
			webPrefsCacheDir = d;
	}
	
	/**
	 * Set the amount of time to use a feed before refetching it.
	 * @param hours Number of hours to keep using a downloaded feed.
	 */
	static void setTimeUntilCacheIsStale(long hours){
		milisecondsBeforeFeedGoesStale = hours * 3600 * 1000;
	}
	
	boolean cachedCopyIsStale(){
		String filename = getFeedFilename();
		Date currentDate = new Date();
		File f = new File(filename);
		
		// if we dont have a copy cached, we consider it stale.
		if (!feedIsCached())
			return true;
		
		long dateModified = f.lastModified();
		long timeSinceModified = currentDate.getTime() - dateModified;
		
		if (timeSinceModified > milisecondsBeforeFeedGoesStale)
			return true;
		else
			return false;
	}
}
