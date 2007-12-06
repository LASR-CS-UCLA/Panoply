package panoply.apps.smartparty;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Hashtable;
import java.util.Vector;
import panoply.sphere.SpherePrefs;
import panoply.utils.SortedVector;
import panoply.utils.debug.Debug;
import panoply.apps.smartparty.RatedContent;

public class MediaPrefs {
	
	static String moduleName = "MediaPrefs"; 
	SortedVector<RatedContent> prefs;
	Vector<RatedField> genres;
	Vector<RatedField> artists;
	
	public MediaPrefs() {
		FileInputStream fis = null;
		BufferedReader br;
		String line;
		RatedContent rc;
		prefs = new SortedVector<RatedContent>();
		genres = new Vector<RatedField>();
		artists = new Vector<RatedField>();
		
		String mediaPrefFile = SpherePrefs.getProperty("MediaPrefs","PanoplyMediaPrefs");
		try {
			fis = new FileInputStream(mediaPrefFile);
		} catch (FileNotFoundException fnfe) {
			System.out.println("Cannot find " + mediaPrefFile);
			return;
		}
		br = new BufferedReader(new InputStreamReader(fis));
		prefs = new SortedVector();
		try {
			while(br.ready()) {
				line = br.readLine();
				int pos = line.lastIndexOf(";");
				if(pos == -1) break;
				rc = new RatedContent(line.substring(0,pos),Integer.valueOf(line.substring(pos+1)));;
				prefs.insert(rc);
				
			}
		} catch (IOException ie) { ie.printStackTrace(); }
	}
	
	/*
	 * Given constraints, return current preferred media.
	 * 
	 */
	
	Vector<String> getSuggestions(Hashtable history, Hashtable heard, int numSuggestions) {
		int ourSuggestions = 0;
		int ctr = 0;
		Vector<String> suggestions = new Vector();
		while(ourSuggestions<numSuggestions && ctr < prefs.size()) {
			if(!history.containsKey(prefs.elementAt(ctr).name) && !heard.containsKey((prefs.elementAt(ctr).name))) {
				suggestions.add(prefs.elementAt(ctr).name);
				System.out.println("Suggesting " + prefs.elementAt(ctr).name);
				ourSuggestions++;
			}
				ctr++;
		}
		
		return suggestions;
	}
	
	void addMedia(Hashtable<String,String> songs) {
		/*
		 * used at end to calculate average preference for a genre or album
		 * running totals of preference for genres and artists
		 * 		 stored in MediaPrefs.genre and MediaPrefs.artist
		 * At end, averages are stored in MediaPrefs.genre and MediaPrefs.artist
		 * 
		 */
		
		// stores temporary information about number of times an artist is seen
		// global artists vector stores sum of ratings
		// these values are used to find averages over a genre and artist.
		Vector<RatedField> artistCounts = new Vector<RatedField>();
		Vector<RatedField> genreCounts = new Vector<RatedField>();
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: Begin");
		for(String song : songs.keySet()) {
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: " + song);
			RatedContent rc = new RatedContent(song,0);
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: creating MediaMetaData for " + song);
			rc.content = new MediaMetaData(songs.get(song), true);
			rc.content.filename = song; // we want rc.content.filename to be filename, not relative path
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: MediaMetaData: " + rc.content.toString());
			int i;
			if(prefs.contains(rc)){
				i = prefs.indexOf(rc);
				
				// set metadata
				prefs.elementAt(i).content = rc.content;					
			}
			else {
				prefs.insert(rc);
				i = prefs.indexOf(rc);
				if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: added RatedContent: " + rc);
			}
			
			//Compute artist and genre running totals:
			
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: pulling artist, genre, rating fields for " + song);
			// copy pertinent info.
			String a = prefs.elementAt(i).content.artist;
			String g = prefs.elementAt(i).content.genre;
			double r = prefs.elementAt(i).rating;
			
			// if no artist in tag, skip.
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: comparing " + a + " to known artists");
			if (a != ""){
				RatedField art = new RatedField(a, r);
				if (artists.contains(art)){
					// we've heard of this artist before
					int j = artists.indexOf(art);
					artistCounts.elementAt(j).value++;
					artists.elementAt(j).value += r;
				}
				else {
					// we've never heard of this artist before now.
					artists.add(art);
					artistCounts.add(new RatedField(a,1));
				}
			}
			
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: comparing " + g + " to known genres");
			// if no genre in tag, skip.
			if (g != "" && g != "Unknown"){
				RatedField gen = new RatedField(g, r);
				if (genres.contains(gen)) {
					//we've heard of this genre before
					int j = genres.indexOf(gen);
					genreCounts.elementAt(j).value++;
					genres.elementAt(j).value += r;
				}
				else{
					// we've never heard of this genre before now.
					genres.add(gen);
					genreCounts.add(new RatedField(g, 1));
				}
			}
			if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: Done with " + song);
		}
		
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: computing artist averages...");
		// compute averages after adding all media present
		for (RatedField r : artists){
			int i = artists.indexOf(r);
			r.value /= artistCounts.elementAt(i).value;
			//if(Debug.on) Debug.println(moduleName,Debug.INFO,r);
		}
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: computed artist averages!");
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: computing genre averages...");
		for (RatedField r : genres){
			int i = genres.indexOf(r);
			r.value /= genreCounts.elementAt(i).value;
			//if(Debug.on) Debug.println(moduleName,Debug.INFO,r);
		}
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: computed genre averages!");
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: Known artists: " + artists.toString());

		if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: Known genres: " + genres.toString());
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"addMedia: Done!");
	}
	
	/*
	 * returns metadata for top unheard song in prefs
	 * this is used to send a MediaNomination object to be included in ballot.
	 */
	
	MediaMetaData getNomination(Hashtable history, Hashtable heard) {
		for (RatedContent song : prefs) {
			if (!history.containsKey(song.name) && !heard.containsKey(song.name))
				return song.content;
		}
		return null;
	}
	
	/*
	 * Takes a vector of song titles and amount of points available
	 * we return a vector of integers, where values are points assigned.
	 * ratings in vector returned are same order as vector passed
	 * 
	 * points for each item in ballot
	 * 		= floor(rating * points / sumOfRatings)
	 * 
	 */
	
	Vector<Integer> fillOutBallot(Vector<MediaMetaData> ballot, int pointsAllowed){
		Vector<Integer> filledBallot = new Vector<Integer>(ballot.size());
		double sumOfRatings = 0.0;
		
		// first phase in assigning points is to find sum of ratings for matching items
		for (MediaMetaData media : ballot){
			RatedContent rc = new RatedContent(media,0);
			
			if (prefs.contains(rc)){
				// match filename
				RatedContent ourRating = prefs.elementAt(prefs.indexOf(rc));
				sumOfRatings += ourRating.getRating();
				continue;
			}
			
			Integer i = artistTitleMatchIndex(rc);
			if (i != null){
				// add rating to sum
				sumOfRatings += prefs.elementAt(i).getRating();
				continue;
			}
			
			RatedField art = new RatedField(media.artist,0);
			if (artists.contains(art)){
				// match artist only
				sumOfRatings += artists.elementAt(artists.indexOf(art)).value;
				continue;
			}
			
			RatedField gen = new RatedField(media.genre,0);
			if (genres.contains(gen)){
				// match genre
				sumOfRatings += genres.elementAt(genres.indexOf(gen)).value;
				continue;
			}
		}
		
		// second phase in assigning points
		// we compute floor(rating * pointsAllowed / sumOfRatings) for each song
		// in this way we assign a linear proportion of points to songs in ballot.
		for (int i=0; i < ballot.size(); i++){
			RatedContent rc = new RatedContent(ballot.elementAt(i),0);
			
			if (prefs.contains(rc)){
				//filename match
				//pull RatedContent out of prefs.
				RatedContent ourRating = prefs.elementAt(prefs.indexOf(rc));
				
				//get rating and add to sum
				double rating = ourRating.getRating();
				int points = (int) (rating * pointsAllowed / sumOfRatings);
				filledBallot.add(points);
				continue;
			}
			
			Integer j = artistTitleMatchIndex(rc);
			if (j != null){
				// artist title match
				double rating = prefs.elementAt(j).getRating();
				int points = (int) (rating * pointsAllowed / sumOfRatings);
				filledBallot.add(points);
				continue;
			}
			
			RatedField art = new RatedField(ballot.elementAt(i).artist,0);
			if (artists.contains(art)) {
				// artist only match
				// get average rating for this artist
				double rating = artists.elementAt(artists.indexOf(art)).value;
				int points = (int) (rating * pointsAllowed / sumOfRatings);
				filledBallot.add(points);
				continue;				
			}
			
			RatedField gen = new RatedField(ballot.elementAt(i).genre,0);
			if (genres.contains(gen)) {
				// genre only match
				// get average rating for this genre
				double rating = genres.elementAt(genres.indexOf(gen)).value;
				int points = (int) (rating * pointsAllowed / sumOfRatings);
				filledBallot.add(points);
				continue;
			}
			
			// this entry in ballot doesn't match anything at all
			// assign it zero points.
			filledBallot.add(0);
		}
		return filledBallot;
	}

	/*
	 * Takes RatedContent object with metadata attached.
	 * searches prefs for artist and title match
	 * finds songs that may be different recordings or filenames but are the same basic song.
	 */
	
	Integer artistTitleMatchIndex(RatedContent rc){
		if (rc == null)
			return null;
		
		for (int i = 0; i < prefs.size(); i++) {
			if (prefs.elementAt(i).content == null
				|| prefs.elementAt(i).content.artist.equals("")
				|| prefs.elementAt(i).content.title.equals("") )
				continue;
			if (prefs.elementAt(i).content.artist.equals(rc.content.artist)
				&& prefs.elementAt(i).content.title.equals(rc.content.title))
				return i;
		}
		return null;
	}
}
