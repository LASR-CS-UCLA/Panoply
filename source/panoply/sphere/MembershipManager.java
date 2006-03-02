package panoply.sphere;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.*;
import panoply.utils.debug.Debug;

//Look at our membership information
//Look at our current relations
//Figure out if we need to be looking for our groups

/* Select a sphere membership. If we don't currently have a connection to either
 * the sphere leader or another member of the sphere, we are in a DISCOVERY mode
 * for that sphere. 
 * 
 * DISCOVERY phase:
 * listen for beacons, send beacons on our broadcast/multicast channels
 * If we discover another peer, if we do not already have a connection to them 
 * (check with RelationManager), we want to establish a connection. Both 
 * participants may simultaneously attempt to establish a connection, so we'll
 * initially have the participant with the lower IP address (w/lexicographic 
 * ordering) initiate the connection (simple bully algorithm). 
 * 
 * If we have relatives in sphere and we do not yet know of a leader, and there 
 * has not yet been an election, we need to have an ELECTION. 
 * 
 * If we have a connection and there has been an election, we are either in the
 * role of a FOLLOWER or a LEADER for that relationship. 
 * 
 * 
 * DISCOVERY
 * FOLLOWER
 * LEADER
 * ELECTION
 */

public class MembershipManager extends EventReceiver implements Runnable{

	Vector<SphereMembership> memberships; //our known membership info
	SphereManager sm;
	RelationManager rm;
	PriorityBlockingQueue<Event> eventQueue;
	boolean killed = false;
	static Thread mmthread = null;
	
	//EventQueue
	
	public MembershipManager(SphereManager sm, RelationManager rm) {
		//initialize membership information
		initMemberships();
		eventQueue = new PriorityBlockingQueue<Event>();
		this.sm = sm;
		this.rm = rm;
		sm.queueEvent(new RegistryEvent(this));
		mmthread = new Thread(this);
		mmthread.start();
	}

	public void run() {
		int membersize = 0;
		Event evt;
		SphereMembership smember;
		while(!killed) {
			evt = eventQueue.poll();
			if(evt == null) {
				synchronized(memberships) {
					membersize = memberships.size();
				}
				for(int j = 0; j<membersize; j++) {
					SphereMembership membership = memberships.elementAt(j);
					//transition from INITIAL --> DISCOVERY (if discovery is on)
				
					if(membership.state == SphereMembership.INITIAL &&
								 	       membership.discover) {
						membership.state = SphereMembership.DISCOVERY;
						runDiscovery(membership);
					} else if(membership.state == SphereMembership.DISCOVERY &&
							membership.hasNewContacts) {
							String ouraddr = sm.netif.ourip.toString(); 
							//we've got new contacts
							for(InetAddress contact : membership.newcontacts) {
								if(ouraddr.compareTo(contact.toString())>0) {
									if(Debug.on) Debug.println(
											"MembershipManager",Debug.INFO,
											"Contacting discovered contact");
								}
							}
						}
				}
				try { Thread.sleep(1000); } catch (InterruptedException ie) { continue;}
			} else { //handle incoming events
				if(evt.getSubTypeVal() == EventSubType.DISCOVERY) {
					//we found something
					DatagramPacket dp = (DatagramPacket) evt.getAttachment();
					if(sm.netif.isMyAddress(dp.getAddress())) {
						if(Debug.on) Debug.print("MembershipManager", Debug.INFO, "Heard my own beacon, dropping...");
						continue;
					}
					
					//is it in one of our relations?
					if((smember = getMembership(new String(dp.getData(),dp.getOffset(),dp.getLength()))) !=null) {
						//looks like it is...
						if(Debug.on) Debug.print("MembershipManager", Debug.INFO, "Discovered a sphere (" + smember.sphereid.readablename + ") at " + dp.getAddress());
						//now what? we can add it to the membership structure
						//and flag that there is a new known member
						smember.addContact(dp.getAddress(),((DiscoveryEvent) evt).getFlags());
						
						
					} else { // it's not one of our relatives
						if(Debug.on) Debug.print("MembershipManager", Debug.INFO, "Discovered a foreign sphere (" +new String(dp.getData(),dp.getOffset(),dp.getLength()) + ") at " + dp.getAddress());
					}
					continue;
				}
				else continue;
			}
		
		}
	}

	
	SphereMembership getMembership(String membershipID) {
		for(SphereMembership sm : memberships) {
			if(sm.sphereid.readablename.startsWith(membershipID)) {
					return sm;
			}
		}
		
		return null;
	}
	
	void initMemberships() {
		Vector<SphereMembership> mships = new Vector();
		FileInputStream fis;
		
		try {
			fis = new FileInputStream("PanoplyMemberships");
			ObjectInputStream ois = new ObjectInputStream(fis);
			mships = (Vector) ois.readObject();
		} catch(FileNotFoundException fnfe) {
			if(Debug.on) Debug.print("MembershipManager",Debug.INFO,
					"PanoplyMemberships not found");
		} catch (ClassNotFoundException cnfe) {
			if(Debug.on) Debug.print("MembershipManager",Debug.INFO,
					"SphereMemberships could not be parsed");
		}
		catch (IOException ie) {
			//ie.printStackTrace();
			if(Debug.on) Debug.println("MembershipManager",Debug.WARNING,
					"Error reading PanoplyMemberships -- recreating");
			File pm = new File("PanoplyMemberships");
			if(pm.exists()) {
				int i = 0;
				File nm = new File("PanoplyMemberships."+i);
				while(nm.exists()) {
					nm = new File("PanoplyMemberships."+ (++i));
				}
				pm.renameTo(nm);
				if(Debug.on) Debug.println("MembershipManager",Debug.WARNING,
				"Old Memberships file saved as " + nm.getName());
			}
		} 
		
		memberships = mships;
		if(mships.isEmpty()) {
			mships.add(SphereMembership.createCommMembership());
			updateMemberships();
		}
	}

	public void addMembership(SphereMembership membership		, boolean temporary) {
		synchronized(memberships) {
			memberships.add(membership);
			updateMemberships();
			}	
	}
	
	
	public void addMembership(SphereMembership membership) {
		addMembership(membership, false);
	}
	
	public void updateMemberships() {
		try { 
			FileOutputStream fos = new FileOutputStream("PanoplyMemberships");
			ObjectOutputStream oos = new ObjectOutputStream(fos);
			oos.writeObject(memberships);
		} catch (IOException ie) {
			ie.printStackTrace();
		}
	}
	
	void runDiscovery(SphereMembership membership) {
		
		//tickle the Doorman with the appropriate event
		//how frequently do we send out discovery packets?
		
		//start listening for broadcast UDP packets if we're not already
		//queue a Discovery event for the DiscoveryManager
	
		DiscoveryControl dcbc = new DiscoveryControl(new EventSubType(EventSubType.START));
		dcbc.setFlags(DiscoveryControl.UDPBC);
		sm.queueEvent(dcbc);
		
		//start listening for multicast UDP packets if we're not already
		//queue a Discovery event for the DiscoveryManager
	
		DiscoveryControl dcmc = new DiscoveryControl(new EventSubType(EventSubType.START));
		dcmc.setFlags(DiscoveryControl.UDPMC);
		sm.queueEvent(dcmc);

		
		//start sending out our group identifier for this membership
		//queue an Advertisement event for the AdvertisementManager
		//to send a message to the UDP broadcast beacon module
		AdvertisingControl ac = new AdvertisingControl(new EventSubType(EventSubType.START));
		ac.setFlags(AdvertisingControl.UDPBC);
		ac.setGid(membership.sphereid.getReadablename());
		ac.setInterval(3500);
		ac.setRepeat(true);
		sm.queueEvent(ac);

		//start sending out our group identifier for this membership
		//queue an Advertisement event for the AdvertisementManager
		//to send a message to the multicast beacon module
		
		AdvertisingControl acmc = new AdvertisingControl(new EventSubType(EventSubType.START));
		acmc.setFlags(AdvertisingControl.UDPMC);
		acmc.setGid(membership.sphereid.getReadablename());
		acmc.setInterval(3500);
		acmc.setRepeat(true);
		sm.queueEvent(acmc);
	}
	
	void runFollower() {
		//start a follower thread that listens for events from the associated
		//leader
	}
	
	void runLeader() {
		//we're running the show, so we need to figure out what we know, and
		//how to organize our peers
		// local (broadcast) discovery
		// merging through mobility
		// location sphere merging / social sphere merging
		// collect maps from followers
		// broadcasting beacons, stability information
		
		//start a leader thread
	}
	
	void runElection() {
		
	}

	@Override
	public void queueEvent(Event evt) {
		eventQueue.add(evt);
		
		if(mmthread!=null) mmthread.interrupt();
	}

	@Override
	public int[] getEventInterest() {
			return new int[] { EventType.MEMBERSHIP};
	}

	@Override
	public String[] getUserInterest() {
		// TODO Auto-generated method stub
		return null;
	}

}
