package panoply.sphere;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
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
	}

	public void run() {
		mmthread = Thread.currentThread();
		int membersize = 0;
		Event evt;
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
				}
			}
			try { Thread.sleep(1000); } catch (InterruptedException ie) {}
			} else {
				
				
				
			}
		}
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
			ie.printStackTrace();
		} 
		
		memberships = mships;
		if(mships.isEmpty()) {
			mships.add(SphereMembership.createCommMembership());
			updateMemberships();
		}
	}

	public void addMembership(SphereMembership membership) {
		synchronized(memberships) {
		memberships.add(membership);
		updateMemberships();
		}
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
		//sm.queueEvent(new Discovery
		//tickle the Doorman with the appropriate event
		//how frequently do we send out discovery packets?
		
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
