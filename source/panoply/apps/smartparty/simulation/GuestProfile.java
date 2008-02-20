package panoply.apps.smartparty.simulation;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Random;
import java.util.StringTokenizer;
import java.util.Vector;
import panoply.apps.smartparty.RatedContent;
import panoply.apps.smartparty.UserPair;
import panoply.utils.SortedVector;

public class GuestProfile {
	SortedVector<SimRatedContent> sortedContentVec;
	Vector<SimRatedContent> contentVec;
	SortedVector<RatedContent> sortedArtistVec;
	Vector<RatedContent> artistVec;
	Hashtable<String,Double> titles;
	String name;
	public boolean inuse = false;
	public static int RATINGBASE = 2;
	public static int fives = 0;
	public static int fours = 0;
	public static int threes = 0;
	public static int twos = 0;
	public static int ones = 0;
	public GuestProfile(String guestName) { 
		FileInputStream fis = null;
		contentVec = new Vector<SimRatedContent>();
		artistVec = new Vector<RatedContent>();
		sortedContentVec = new SortedVector<SimRatedContent>();
		sortedArtistVec = new SortedVector<RatedContent>();
		titles = new Hashtable<String,Double>();
		name = guestName;
		
		int maxPref =0, minPref = 0; 
		try {
			fis = new FileInputStream(guestName+".trackinfo-norm");
		} catch (FileNotFoundException fnfe ) {
			fnfe.printStackTrace();
			return;
		}
		BufferedReader br = new BufferedReader(new InputStreamReader(fis));
		try {
			while(br.ready()) {
				StringTokenizer st = new StringTokenizer(br.readLine(),"^");
				if(st.countTokens()!=3) { 
					//System.err.println("Error! Line has " + st.countTokens() + " tokens");
					continue;
				}
				String artist = st.nextToken();
				String title = st.nextToken();
				String playCount = st.nextToken();
				int count = 0; 
				try {
				if(playCount.trim().equals("once")) count = 1;
				else count = Integer.parseInt(playCount.trim().substring(0,playCount.trim().length()-6));
				} catch (NumberFormatException nfe) { continue; }
				 catch (StringIndexOutOfBoundsException so) {
					 so.printStackTrace();
					 System.err.println(guestName + ","+artist+","+title+","+ playCount);
				 }
				if(count>maxPref) maxPref = count;
				if(count<minPref) minPref = count;
				SimRatedContent rc = new SimRatedContent(artist.trim()+"^"+title.trim(),count);
				RatedContent arc = new RatedContent(artist.trim(),count);
				//RatedContent rc = new RatedContent(artist.trim(),count);
				
				contentVec.add(rc);
				artistVec.add(arc);
			}

			if(maxPref<=10) { 
				//System.out.println("         Skipping user--too few plays");
				return;
			}
			
			
			double bucket = Math.ceil((maxPref-minPref)/6.0);
			//System.out.println("Bucket size is " + bucket);
			//Vector<SimRatedContent> newContentVec = new Vector<SimRatedContent>(contentVec);

			while(contentVec.size()>0) {
				SimRatedContent rc = contentVec.elementAt(0);
				double rate = rc.getRating();
				contentVec.remove(0);
				int num = 1;
				while(contentVec.contains(rc)) {
					int idx = contentVec.indexOf(rc);
					SimRatedContent rc2 = contentVec.get(idx);
					contentVec.remove(idx);
					num++;
					rate += rc2.getRating();
				}	
				
				
				for(int i = 1;i<6;i++) {
					if((Math.round(rate/num))>(maxPref-(i*bucket))) {
						if(5-(i-1) == 5) fives++;
						if(5-(i-1) == 4) fours++;
						if(5-(i-1) == 3) threes++;
						if(5-(i-1) == 2) twos++;
						if(5-(i-1) == 1) ones++;
						
						sortedContentVec.add(new SimRatedContent(rc.getName(),Math.pow(RATINGBASE,5-(i-1))));
						titles.put(rc.getName(),new Double(Math.round(rate/num)));
						//System.err.println(Math.pow(RATINGBASE,5-(i-1)));
						//System.out.println(rc.getName() + "--" + (5-(i-1)));
						break;
					}
						
				}
			}
			
			while(artistVec.size()>0) {
				RatedContent rc = artistVec.elementAt(0);
				double rate = rc.getRating();
				artistVec.remove(0);
				int num = 1;
				while(artistVec.contains(rc)) {
					int idx = artistVec.indexOf(rc);
					RatedContent rc2 = artistVec.get(idx);
					artistVec.remove(idx);
					num++;
					/*if(rate>rc2.getRating())
						rate = rc2.getRating();*/
					rate += rc2.getRating();
				}	
				
				
				for(int i = 1;i<6;i++) {
					//if((Math.round(rate))>(maxPref-(i*bucket))) {
					if((Math.round(rate/num))>(maxPref-(i*bucket))) {
						//System.out.println(rc.getName() + "," + (5-(i-1)));
						sortedArtistVec.add(new RatedContent(rc.getName(),Math.pow(RATINGBASE,5-(i-1))));
						//System.out.println("rating for " + rc.getName() + " is " + Math.pow(RATINGBASE,5-(i-1)));
						//titles.put(rc.getName(),new Double(Math.round(rate/num)));
						//System.out.println(rc.getName() + "--" + (5-(i-1)));
						break;
					}
						
				}
			}
			
			//System.out.println("Guest artist range is " + sortedArtistVec.elementAt(0).getRating() + " to " + sortedArtistVec.elementAt(sortedArtistVec.size()-1).getRating());
			
			if(sortedContentVec.size()<25) {
				titles.clear();
				sortedContentVec.clear();
				//System.out.print("--skipping, too few rated songs");
			}
			//System.out.print("--" + sortedContentVec.size());
			
			//System.out.println("   User has " + sortedContentVec.size() + " songs in pref vector");
		} catch (IOException ie) {ie.printStackTrace();}
		
	}
	
	public GuestProfile() {
		Random rng = new Random();
		name = "GuestProfile" + rng.nextDouble();
	}
	
	@Override
	public int hashCode() {
		return name.hashCode();
	}
	public void setArtistVec(SortedVector<RatedContent> rc) {
		sortedArtistVec = rc;
	}
	
	public void setContentVec(SortedVector<SimRatedContent> rc) {
		sortedContentVec = rc;
	}
	
	int calculateOverlap(GuestProfile target) {
		int overlap = 0;
		for(String title : titles.keySet()) {
			if(target.titles.containsKey(title)) 
				overlap++;
		}
		return overlap;
	}
		public static void main(String args[]) throws Exception {
			FileInputStream fis = new FileInputStream(args[0]);
			BufferedReader br = new BufferedReader(new InputStreamReader(fis));
			ArrayList guestList = new ArrayList();
			SortedVector<UserPair> upVec = new SortedVector<UserPair>();
			
			while(br.ready()) {
				String user = br.readLine().trim();
				//System.out.print("\nProcessing " + user);
				GuestProfile gn = new GuestProfile(user);
				if(gn.sortedContentVec.size()>200)
					guestList.add(gn);
			}
			for(int i = 0; i<guestList.size();i++) {
				GuestProfile g = (GuestProfile) guestList.get(i);
				for(int j = 0 ; j<guestList.size();j++) {
					if(i==j) continue;
					GuestProfile g2 =(GuestProfile) guestList.get(j);
					UserPair up = new UserPair(g.name,g2.name,0);
					if(!upVec.contains(up)) {
						int overlap = g.calculateOverlap(g2);
						if(overlap>0) {
							//System.out.println(g.name + " overlap with " + g2.name + " is " + overlap);
							up.setOverlap(overlap);
						}
						upVec.add(up);
					}
				
				}
			}
			
			//System.out.println();
			//Calculate total connectedness of each guest to rest of guests
			
			Hashtable<String,Integer> userTable = new Hashtable<String,Integer>();
			SortedVector<SimRatedContent> userVec = new SortedVector<SimRatedContent>(); 
			for(UserPair up : upVec) {
				//System.out.println(up.getUserName1()+","+up.getUserName2());
				Integer userScore = userTable.get(up.getUserName1());
				if(userScore==null) {
					userTable.put(up.getUserName1(),new Integer(up.getUserScore()));
				} else userTable.put(up.getUserName1(),userScore+up.getUserScore());
				
				userScore = userTable.get(up.getUserName2());
				if(userScore==null) {
					userTable.put(up.getUserName2(),new Integer(up.getUserScore()));
				} else userTable.put(up.getUserName2(),userScore+up.getUserScore());
				//System.out.println(up.getUserName1() +","+up.getUserName2()+","+up.getUserScore());
			}
			
			for(String user : userTable.keySet()) {
				userVec.add(new SimRatedContent(user,userTable.get(user)));
			}
			
			for(SimRatedContent rc : userVec) {
				System.out.println(rc);
			}
		
		}
}