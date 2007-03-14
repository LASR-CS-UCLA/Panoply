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
}
