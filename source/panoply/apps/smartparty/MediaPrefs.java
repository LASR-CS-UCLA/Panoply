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
import panoply.apps.smartparty.RatedContent;

public class MediaPrefs {
	
	SortedVector<RatedContent> prefs;
	
	public MediaPrefs() {
		FileInputStream fis = null;
		BufferedReader br;
		String line;
		RatedContent rc;
		prefs = new SortedVector<RatedContent>();
		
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
		for(String song : songs.keySet()) {
			RatedContent rc = new RatedContent(song,0);
			if(prefs.contains(rc)) continue;
			else {
				prefs.insert(rc);
				System.out.println("Added " + rc);
			}
		}
	}
	
	/*
	 * Takes a vector of song titles and amount of points available
	 * we return a hash table keyed by song title, where values are points assigned.
	 * 
	 * points for each item in ballot
	 * 		= floor(rating * points / sumOfRatings)
	 * 
	 */
	
	Hashtable<String, Integer> fillOutBallot(Vector<String> ballot, int pointsAllowed){
		Hashtable<String, Integer> filledBallot = new Hashtable<String, Integer>();
		double sumOfRatings = 0.0;
		
		for (String title : ballot){
			RatedContent rc = new RatedContent(title,0);
			if (prefs.contains(rc)){
				RatedContent ourRating = prefs.elementAt(prefs.indexOf(rc));
				sumOfRatings += ourRating.getRating();
			}
		}
		
		for (String title : ballot){
			RatedContent rc = new RatedContent(title,0);
			if (prefs.contains(rc)){
				//pull RatedContent out of prefs.
				RatedContent ourRating = prefs.elementAt(prefs.indexOf(rc));
				
				//get rating and add to sum
				double rating = ourRating.getRating();
				int points = (int) (rating * pointsAllowed / sumOfRatings);
				
				//put item in filledballot.
				filledBallot.put(rc.getName(), points);
			}
			else
				filledBallot.put(title, new Integer(0));
		}
		
		return filledBallot;
	}
	
}
