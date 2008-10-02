package panoply.simulation;

import java.util.Random;
import java.util.Vector;
import panoply.utils.SortedVector;

public class SmartPartySimulation implements Runnable {
	static double OVERHEAD = 0.10;
	int numRooms;
	int numGuests;
	int numGroups;
	int occupiedGroupSlots = 0;
	Guest guests[];
	Vector groups;
	
	Number num;

	SortedVector[] guestPrefCxn;
	
	Random rng = new Random();
	public SmartPartySimulation(int numberOfRooms, int numberOfGuests, int numberOfGroups) {
		numRooms = numberOfRooms;
		numGuests = numberOfGuests;
		numGroups = numberOfGroups;
		guests = new Guest[numGuests];
		groups = new Vector(numGroups);
		groups.setSize(numGroups);
		
		guestPrefCxn = new SortedVector[numGuests];
		
		
		rng.setSeed(System.currentTimeMillis());
		
		for(int i = 0;i<numGuests;i++) {
			guests[i] = new Guest(i,Math.abs(rng.nextInt()) % 50);
			guestPrefCxn[i] = new SortedVector();
		}
	}
	public void run() {
		int time = 0;
		while(true) {
			while(occupiedGroupSlots<numGroups) {
				int candidateGuest;
				candidateGuest = (Math.abs(rng.nextInt())%numGuests);
				while(guests[candidateGuest].isConnected)
					candidateGuest = (Math.abs(rng.nextInt())%numGuests);
				guests[candidateGuest].isConnected = true;
				groups.set(occupiedGroupSlots,guests[candidateGuest]);
				occupiedGroupSlots++;
			}
			
			resetCxnPrefs();
			
			for(int i = 0;i<occupiedGroupSlots;i++) {
				Guest leader = (Guest) groups.elementAt(i);
				//see if leader will accept any free guests
				for(int j=0;j<guests.length;j++) {
					if(guests[j].isConnected) continue;
					leader.updateOverlap(new Guest[] { guests[j] });
					guestPrefCxn[leader.id].insert(new GuestScore(guests[j],OVERHEAD*(leader.peers.size()+2)+leader.songFraction()*(1/leader.calculateOverlap())));
					
				}
				
				//System.out.println("Group " + leader + " top choice is " + (GuestScore) (guestPrefCxn[leader.id].elementAt(0)));
			}
				//see if guests are interested in any groups
						
			for(int i = 0;i<guests.length;i++) {
				if(guests[i].isConnected) continue;
				for(int j = 0;j<occupiedGroupSlots;j++) {
					Guest proposedLeader = (Guest) groups.elementAt(j);
					if(guests[i].isConnected) System.err.println("Err. proposed sphere is connected");
					if(!proposedLeader.isConnected) System.err.println("Err. proposed leader is not connected");
					guests[i].updateOverlap(new Guest[] { proposedLeader } );
					guestPrefCxn[guests[i].id].insert(new GuestScore(proposedLeader,OVERHEAD*(proposedLeader.peers.size()+2)+ (guests[i].songFraction() * (1/guests[i].calculateOverlap()))));
					
				}
				/*
				 System.out.println("Sphere " + guests[i] + "," + i+ " ranks: ");
				for(int k = 0;k<guestPrefCxn[guests[i].id].size();k++)
							System.out.println("         "+((GuestScore) (guestPrefCxn[guests[i].id].elementAt(k))));
							*/
			}
			
			for(int i = 0;i<occupiedGroupSlots;i++) {
				Guest leader = (Guest) groups.elementAt(i);
				Guest proposedMember;
				if(guestPrefCxn[leader.id].size()==0) continue;
				int idx = 0;
				proposedMember = ((GuestScore) (guestPrefCxn[leader.id].elementAt(idx))).guest;
				while(proposedMember.isConnected && idx<(guestPrefCxn[leader.id].size())) {
					proposedMember = ((GuestScore) (guestPrefCxn[leader.id].elementAt(idx++))).guest;
					}
				if(proposedMember.isConnected) continue;
				
				for(int j=0;j<guests.length;j++) {
					if(guests[j].isConnected) continue;
					if( proposedMember == guests[j])
						if(((GuestScore) (guestPrefCxn[guests[j].id].elementAt(0))).guest == leader) {
						leader.peers.add(guests[j]);
						guests[j].leader = leader;
						guests[j].isConnected = true;
						//System.out.println("Group " + leader + " added sphere " + guests[j].id);
						
					} else {
						if(Math.abs(rng.nextInt()%100)<20) {
							idx = Math.abs(rng.nextInt()% guestPrefCxn[leader.id].size());
							proposedMember = ((GuestScore) (guestPrefCxn[leader.id].elementAt(idx))).guest;
							j=-1;
							
						}
					}
				}
				
			}
			time++;
			if(time%10==0) {
				System.out.print(time);
				for(int i = 0;  i<numGroups; i++)
					System.out.print(" "+ ((((Guest) groups.elementAt(i)).peers.size())+1));
				System.out.println();
			}
			//Random disconnects 
			/*
			if((rng.nextInt()%100) == 0) {
				int group = Math.abs(rng.nextInt())%numGroups;
				Guest leader =((Guest) groups.elementAt(group));
				leader.isConnected = false;
				for(int i = group;i<(occupiedGroupSlots-1);i++)
					groups.setElementAt(groups.elementAt(i+1),i);
				occupiedGroupSlots--;
				
				for(int j = 0;j<leader.peers.size();j++)
					((Guest)leader.peers.elementAt(j)).isConnected = false;
					leader.peers = new Vector();
			}
			*/
		} //while loop
		
	}

	public void resetCxnPrefs() {
		for(int i = 0;i<numGuests;i++) {
			guestPrefCxn[i] = new SortedVector();
		}
	}
	
public static void main(String args[]) {
	SmartPartySimulation sps = new SmartPartySimulation(Integer.parseInt(args[0]),Integer.parseInt(args[1]),Integer.parseInt(args[2]));
	new Thread(sps).start();
	
	}
}
