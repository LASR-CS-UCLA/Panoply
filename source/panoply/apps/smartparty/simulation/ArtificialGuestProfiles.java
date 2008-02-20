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
import java.util.Stack;
import java.util.StringTokenizer;
import java.util.Vector;
import panoply.apps.smartparty.RatedContent;
import panoply.apps.smartparty.UserPair;
import panoply.utils.GiniCoefficient;
import panoply.utils.SortedVector;

public class ArtificialGuestProfiles {
	static int RATING = 8;
	
	//Vector<GuestProfile> guests;
	Vector<Vector<GuestProfile>> groups;
	Random rng;
	Hashtable<String,Integer> overlapTable = new Hashtable<String,Integer>();
	Hashtable<GuestProfile,Double> inGroupOverlap = new Hashtable<GuestProfile,Double>();
	Hashtable<GuestProfile,Double> interGroupOverlap = new Hashtable<GuestProfile,Double>();
	Hashtable<GuestProfile,Vector<GuestLink>> guestLinkVecs = new Hashtable<GuestProfile,Vector<GuestLink>>();
	
	double currGroupOverlap = 0.0;
	double currInterGroupOverlap = 0.0;
	
	public ArtificialGuestProfiles() { 
		//guests = new Vector<GuestProfile>(); 
		groups = new Vector<Vector<GuestProfile>>();
		rng = new Random();
		
		createGroups();
		createLinks();
		generateArtists();
		generateContent();
		calculateOverlap();
		generatePreferences();
	
	}
	
	public void regenerate() {
		groups = new Vector<Vector<GuestProfile>>();
		guestLinkVecs = new Hashtable<GuestProfile,Vector<GuestLink>>();
		overlapTable = new Hashtable<String,Integer>();
		inGroupOverlap = new Hashtable<GuestProfile,Double>();
		interGroupOverlap = new Hashtable<GuestProfile,Double>();
		createGroups();
		createLinks();
		generateArtists();
		generateContent();
		calculateOverlap();
		generatePreferences();
	}
	
	
	
	void generateContent() {	
		while(minLibrarySize() < SmartPartySimulation.MINLIBRARYSIZE) {
			addContent(getArtist());
		}
	}
	
	void addContent(String artist) {
		Hashtable<GuestProfile,Boolean> completed = new Hashtable<GuestProfile,Boolean>();
		
		//add content to a random guest
		
		Object[] gparray = (Object[]) guestLinkVecs.keySet().toArray();
		GuestProfile gp = (GuestProfile) gparray[Math.abs(rng.nextInt()%gparray.length)];

		addContentToGuest(gp, artist, gp, completed); //add content to guest and walk the graph
		
		}
	
	
	void addContentToGuest(GuestProfile orig, String artist, GuestProfile g, 
			Hashtable<GuestProfile,Boolean> completed) {
			boolean localCxn = false;
			Vector<GuestProfile> localCxns = new Vector<GuestProfile>();
			Vector<GuestProfile> externalCxns = new Vector<GuestProfile>();
			boolean externalCxn = false;
			boolean multipleExtCxn = false;
			
			g.sortedContentVec.add(new SimRatedContent(artist+"^",RATING));
			g.sortedArtistVec.add(new RatedContent(artist,RATING));
			completed.put(g,true);
			//System.out.println(g + " has connections to " + guestLinkVecs.get(g).size() + " other guests");
			
			Vector<GuestLink> glVec = (Vector<GuestLink>) guestLinkVecs.get(g);
			
			glVec = randomize(glVec);
			
			
			for(GuestLink gl : glVec) {
				if(rng.nextDouble()<gl.linkVal) {
					//System.out.println("Disseminating to connected peer with weight " + gl.linkVal);
					Double foo, ifoo;
					boolean proceed = false;
					if(isInGroup(orig,gl.g)) {
						if(inGroupOverlap.get(orig)/orig.sortedContentVec.size()<gl.linkVal && inGroupOverlap.get(gl.g)/gl.g.sortedContentVec.size()<gl.linkVal) {
							proceed = true; 
							localCxn = true;
							localCxns.add(gl.g);
						}
					} else {
						if(interGroupOverlap.get(orig)/orig.sortedContentVec.size()<gl.linkVal && interGroupOverlap.get(gl.g)/gl.g.sortedContentVec.size()<gl.linkVal) {
							//System.out.println(gl.linkVal);
							//System.out.println(interGroupOverlap.get(orig)/orig.sortedContentVec.size());
							//System.out.println(interGroupOverlap.get(gl.g)/gl.g.sortedContentVec.size());
							proceed = true;
						
							if(!externalCxn) externalCxn = true;
							else multipleExtCxn = true;
							externalCxns.add(gl.g);
						}
					}
					if(proceed) {
						gl.g.sortedContentVec.add(new SimRatedContent(artist+"^",RATING));
						gl.g.sortedArtistVec.add(new RatedContent(artist,RATING));
					}
					completed.put(gl.g,true);
				} else {
					completed.put(gl.g,true);
				}
			}

	
			//update overlap data 		
			for(int i = 0; i<SmartPartySimulation.GGROUPS;i++) {
						Vector<GuestProfile>currGroup = groups.elementAt(i);
						//walk through group members
						boolean inGroup = false;
						Stack<GuestProfile> guestStack = new Stack<GuestProfile>();
						for(int j = 0; j<SmartPartySimulation.GSIZE;j++) { 
							GuestProfile gp = currGroup.elementAt(j);
							if(gp==orig) continue; //don't count original member
							if(gp.sortedContentVec.contains(new RatedContent(artist+"^",0))) {
								if(isInGroup(orig,gp)) {
									Double foo = inGroupOverlap.get(gp);
									inGroupOverlap.put(gp,++foo);
									if(externalCxn) {
										Double foo2 = interGroupOverlap.get(gp);
										interGroupOverlap.put(gp,++foo2);
									}
								} else if(inGroup) {
									//it's present else where in our group
									Double foo = inGroupOverlap.get(gp); 
									inGroupOverlap.put(gp,++foo);
									//deal with our stack now
									while(!guestStack.empty()) {
										GuestProfile p = guestStack.pop();
										Double foo2 = inGroupOverlap.get(p); 
										inGroupOverlap.put(p,++foo2);
									}
									//we know it's an external cxn since it's not in the same group as the original
									Double foo2 = interGroupOverlap.get(gp);
									interGroupOverlap.put(gp,++foo2);
									}
								else {
									inGroup = true;
									guestStack.push(gp); //stick it on the stack so we can deal with in group stuff later
									//we know it's an external cxn since it's not in the same group as the original
									Double foo2 = interGroupOverlap.get(gp);
									interGroupOverlap.put(gp,++foo2);
								}
								
								
							}
						}
				
					}
		}
	
	
	String getArtist() {
		return new String("Artist"+rng.nextInt());
	}
	
	Vector randomize(Vector src) {
		Vector dest = new Vector();
		int size = src.size();
		dest.setSize(size);
		int done = 0;
		boolean completed[] = new boolean[size];
		int i = Math.abs(rng.nextInt() % size);
		while(done!=size) {
			while(completed[i]==true) {
				i = Math.abs(rng.nextInt() % size);
			}
			dest.set(i, src.elementAt(done));
			completed[i] = true;
			done++;
		}
		return dest;
	}
	
	int minLibrarySize() {
		int minSize = 1000000;
		for(int i = 0; i<SmartPartySimulation.GGROUPS;i++) {
			Vector<GuestProfile>currGroup = groups.elementAt(i);
			//walk through group members
			for(int j = 0; j<SmartPartySimulation.GSIZE;j++) { 
				GuestProfile g = currGroup.elementAt(j);
				if(g.sortedContentVec.size()<minSize)
					minSize = g.sortedContentVec.size();
			}
		}
		//System.out.println("Min library size is " + minSize);
		return minSize;
	}
	boolean isInGroup(GuestProfile g1, GuestProfile g2) {
		
		
		for(int i = 0; i<SmartPartySimulation.GGROUPS;i++) {
			Vector<GuestProfile>currGroup = groups.elementAt(i);
			//walk through group members
			boolean inGroup = false;
			for(int j = 0; j<SmartPartySimulation.GSIZE;j++) { 
				GuestProfile g = currGroup.elementAt(j);
				if(g==g1 || g==g2) {
					if(inGroup) return true;
					else inGroup = true;
				}
			}
			//one of them was in this group, but not the other
			if(inGroup) return false;
		}
		//shouldn't ever return down here
		return false;
	}
	
	void calculateOverlap() {
		for(int i = 0; i<SmartPartySimulation.GGROUPS;i++) {
			Vector<GuestProfile>currGroup = groups.elementAt(i);
			for(int j = 0; j<SmartPartySimulation.GSIZE;j++) { 
				GuestProfile g = currGroup.elementAt(j);
				for(RatedContent rc: g.sortedArtistVec) {
					Integer val = overlapTable.get(rc.getName());
					if(val==null) overlapTable.put(rc.getName(),1);
					else overlapTable.put(rc.getName(),++val);
				}
			}
		}
	}
	
	void printOverlap() {
		for(int i = 0; i<SmartPartySimulation.GGROUPS;i++) {
			Vector<GuestProfile>currGroup = groups.elementAt(i);
			for(int j = 0; j<SmartPartySimulation.GSIZE;j++) { 
				GuestProfile g = currGroup.elementAt(j);
				Double foo = inGroupOverlap.get(g);
				Double ifoo = interGroupOverlap.get(g);
				System.out.println(foo +","+ifoo+","+g.sortedContentVec.size());
				System.out.println(g + " : " + foo/g.sortedContentVec.size());
				System.out.println(g + " : " + ifoo/g.sortedContentVec.size());
				System.out.println();
				
			}
		}
	}
	
	void printGC() {
		GiniCoefficient gc = new GiniCoefficient();
		for(int i = 0; i<SmartPartySimulation.GGROUPS;i++) {
			Vector<GuestProfile>currGroup = groups.elementAt(i);
			for(int j = 0; j<SmartPartySimulation.GSIZE;j++) { 
				GuestProfile g = currGroup.elementAt(j);
				Double foo = 0.0;
				for(SimRatedContent r  : g.sortedContentVec) {
					if(r.getRating()>=6)
						foo+=r.getRating();
				}
				gc.add(foo);
			}
			
		}
		try {
		System.out.println("GC of content for this party is " + gc.getCoef());
		} catch (Exception e) {}
	}

	
	
	void generatePreferences() {
		for(int i = 0; i<SmartPartySimulation.GGROUPS;i++) {
			Vector<GuestProfile>currGroup = groups.elementAt(i);
			for(int j = 0; j<SmartPartySimulation.GSIZE;j++) { 
				GuestProfile g = currGroup.elementAt(j);
				SortedVector<SimRatedContent> newContentVec = new SortedVector<SimRatedContent>();
				SortedVector<RatedContent> newArtistVec = new SortedVector<RatedContent>();
				for(SimRatedContent rc: g.sortedContentVec) {
					String name = rc.getName();
					String artistName = name.substring(0,name.indexOf('^'));
					//System.err.println("Artist name is " + artistName);
					Integer val = overlapTable.get(artistName);
					//transform val
					if(SmartPartySimulation.PREFERENCESHAPE == 0) val = RATING; //constant
					else if(SmartPartySimulation.PREFERENCESHAPE == 1) val = val*2; //linear
					else if(SmartPartySimulation.PREFERENCESHAPE == 2) val = val*val*2; //polynomial and increasing 
					else if(SmartPartySimulation.PREFERENCESHAPE == 3) val = (val-2)*(val-3)*4; // U shaped
					else if(SmartPartySimulation.PREFERENCESHAPE == 4) val = (int) (10*Math.log((double) val))+1; //logarithmic
					else if(SmartPartySimulation.PREFERENCESHAPE == 5) val = Math.abs(rng.nextInt()%8);//random
					else if(SmartPartySimulation.PREFERENCESHAPE == 6) val = (int) (24.0 / ((double) val));
					else if(SmartPartySimulation.PREFERENCESHAPE == 7) { 
						if(val==1) val = RATING+1;
						else if(val==2) val = RATING-1;
						else if(val==3) val = RATING-1;
						else if(val==4) val = RATING+1;
					}
					//else if
					
					//System.err.println("Overlap val is " + val);
					//if(val==null) overlapTable.put(rc.getName(),1);
					newContentVec.add(new SimRatedContent(rc.getName(),val));
					newArtistVec.add(new RatedContent(artistName,val));
					
				}
				g.sortedContentVec=newContentVec;
				g.sortedArtistVec=newArtistVec;
			}
		}

		
	}
	
	void generateArtists() {
		
	}
	
	void createGroups() {
		//create a number of groups of appropriate size
		for(int i = 0; i<SmartPartySimulation.GGROUPS;i++) {
			Vector<GuestProfile> group = new Vector<GuestProfile>();
			for(int j = 0; j<SmartPartySimulation.GSIZE;j++) { 
				GuestProfile g = new GuestProfile();
				g.setContentVec(new SortedVector<SimRatedContent>());
				g.setArtistVec(new SortedVector<RatedContent>());
				group.add(g);
				inGroupOverlap.put(g,0.0);
				interGroupOverlap.put(g,0.0);
			}
			groups.add(group);
		}

	}
	void createLinks() {
		//	walk through groups, creating content links
		for(int i = 0; i<SmartPartySimulation.GGROUPS;i++) {
			Vector<GuestProfile>currGroup = groups.elementAt(i);
			//walk through group members
			for(int j = 0; j<SmartPartySimulation.GSIZE;j++) { 
				GuestProfile g = currGroup.elementAt(j);
				//System.out.println("Working on group " + i + ", member " + j);
				Vector<GuestLink> glVec = guestLinkVecs.get(g);
				if(glVec==null) {
					glVec = new Vector<GuestLink>();
					guestLinkVecs.put(g,glVec);
				}
				//for each same group member, create a content link with probability
				for(int k = 0; k<SmartPartySimulation.GSIZE;k++) {
					if(j==k) continue;
					GuestProfile g2 = currGroup.elementAt(k);
					if(hasLink(glVec,g2)) continue;
					
				if(rng.nextDouble()<SmartPartySimulation.GLINKCHANCE) { //we have a link to this group member
					glVec.add(new GuestLink(g2,SmartPartySimulation.GOVERLAP));
					addBackLink(g2,g,SmartPartySimulation.GOVERLAP);
					}
				
				}
				//walk through the other groups
				for(int l = 0; l<SmartPartySimulation.GGROUPS; l++) {
					if(i==l) continue; //skip my own group
					Vector<GuestProfile> otherGroup = groups.elementAt(l);
					//iterate through other group members
					for(int m=0; m<SmartPartySimulation.GSIZE; m++) {
						GuestProfile g2 = otherGroup.elementAt(m);
						if(hasLink(glVec,g2)) continue;
						if(rng.nextDouble()<SmartPartySimulation.IGLINKCHANCE) {
							//we have a link to this inter-group member
							glVec.add(new GuestLink(g2,SmartPartySimulation.IGOVERLAP));
							addBackLink(g2,g,SmartPartySimulation.IGOVERLAP);
						}	
					}
				}
					
			}

		}
	}
	
	public boolean hasLink(Vector<GuestLink> gv, GuestProfile g) {
		for(GuestLink gl : gv) {
			if(gl.guestProfile() == g) return true;
		}
		return false;
	}
	
	public void addBackLink(GuestProfile g, GuestProfile target, double overlap) {
		Vector<GuestLink> glinkvec = guestLinkVecs.get(g);
		if(glinkvec==null) {
			glinkvec = new Vector<GuestLink>();
			guestLinkVecs.put(g,glinkvec);
		}
		glinkvec.add(new GuestLink(target,overlap));
	}
	
	SortedVector<RatedContent> mediaFrequency() {
		Hashtable<String,Integer> freqs = new Hashtable<String,Integer>();
		
		SortedVector<RatedContent> retval = new SortedVector<RatedContent>();
		for(int i = 0; i<SmartPartySimulation.GGROUPS;i++) {
			Vector<GuestProfile>currGroup = groups.elementAt(i);
			Hashtable<String,Integer> gfreqs = new Hashtable<String,Integer>();
			//walk through group members
			for(int j = 0; j<SmartPartySimulation.GSIZE;j++) { 
				GuestProfile g = currGroup.elementAt(j);
				for(SimRatedContent rc : g.sortedContentVec) {
					Integer foo = freqs.get(rc.getName());
					if(foo == null) {
						freqs.put(rc.getName(),1);
					} else {
						freqs.put(rc.getName(),foo+1);
					}
					foo = gfreqs.get(rc.getName());
					if(foo == null) {
						gfreqs.put(rc.getName(),1);
					} else {
						gfreqs.put(rc.getName(),foo+1);
					}
				}
			}
			
			
			double total=0;
			double num=0;
			for(String song: gfreqs.keySet()) {	
				total+=gfreqs.get(song);
				num++;
			}
			
			double freq = (total-num)/num;
			freq/=(SmartPartySimulation.GSIZE-1);
			//freq-=1.0/SmartPartySimulation.GSIZE;
			//System.out.println("Group overlap: " + freq);
		}
		
		for(String song : freqs.keySet()) {
			retval.add(new RatedContent(song,freqs.get(song)));
		}
		return retval;
	}
	
	public static void main(String args[]) {
		if (args.length>=1) {
			SmartPartySimulation.GOVERLAP = Double.parseDouble(args[0]);
		}
		if (args.length>=2) {
			SmartPartySimulation.IGOVERLAP = Double.parseDouble(args[1]);
		}
		
		
		for(double i = 0.0 ; i<1.0;i+=0.01) {
		SmartPartySimulation.GOVERLAP = i;
		SmartPartySimulation.IGOVERLAP = 0.0;
		
		Hashtable<Integer,Integer> buckets = new Hashtable<Integer,Integer>();
		for(int  iter = 0; iter<50; iter++) {
		ArtificialGuestProfiles agp = new ArtificialGuestProfiles();
		//	agp.printOverlap();
		//	agp.printGC();
		SortedVector<RatedContent> content = agp.mediaFrequency();
		for(RatedContent rc : content) {
			Integer count = buckets.get((int) rc.getRating());
			if(count == null) count = 1;
			else count ++;
			buckets.put((int) rc.getRating(),count);
			}

		}
		System.out.print(i);
			for(Integer key : buckets.keySet()) {
			System.out.print(" " + buckets.get(key)/50);
			System.err.print(" " + buckets.get(key)/50);
			}
			System.out.println();
			System.err.println();
		}
		
	}

	
	
	public ArrayList<GuestProfile> getGuests() {
		ArrayList<GuestProfile> guestArray = new ArrayList<GuestProfile>();
		for(int i = 0;i<groups.size();i++) {
			Vector<GuestProfile> group = groups.elementAt(i);
			for(GuestProfile gp : group) {
				guestArray.add(gp);
			}
		}
		
		return guestArray;
	}
}	
	