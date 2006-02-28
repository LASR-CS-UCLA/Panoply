package panoply.sphere;

import java.io.Serializable;
import java.net.InetAddress;
import java.util.Vector;

import panoply.event.DiscoveryControl;
import panoply.event.DiscoveryEvent;
import panoply.network.Network;

/** ****************************************************************************
 ** SphereMembership **
 **********************
 ** SphereMembership represents a given sphere's membership information for 
 ** one other sphere. This stores information such as the SphereID, contact
 ** information, etc., necessary to discover, connect to, and verify other sphere
 ** members.
 **
 ** @author kfe
 **
 **/

public class SphereMembership implements Serializable {
	SphereID sphereid;
	String sharedsecret;
	SphereHandle shandle;
	transient int state = 0;
	transient Vector<InetAddress> contacts; 
	transient Vector<InetAddress> newcontacts;
	transient boolean isLocalLeader = false;
	transient boolean hasLocalLeader = false;
	transient boolean hasZoneLeader = false;
	transient boolean isZoneLeader = false;
	transient boolean isConnectedToPrincipal = false;
	transient boolean isPrincipal = false;
	transient boolean hasNewContacts = false;
	transient boolean discover = true;
	boolean iscomm = false; //special: is this a communication sphere?
	
	static int INITIAL = 0;
	static int DISCOVERY = 1;
	static int LEADER = 2;
	static int FOLLOWER = 3;
	static int ELECTION = 4;
	
	//MembershipThread
	
	public SphereMembership(SphereHandle shandle) {
		this.shandle = shandle;
		sphereid = shandle.getSphereid();
		newcontacts = new Vector<InetAddress>();
		contacts = new Vector<InetAddress>();
	}
	
	SphereMembership() {
		newcontacts = new Vector<InetAddress>();
		contacts = new Vector<InetAddress>();
	}
	
	//create a SphereMembership that describes the sphere consisting
	//of nodes that can communicate
	
	public static SphereMembership createCommMembership() {
		SphereMembership membership = new SphereMembership();
		membership.sphereid = new SphereID("COMM");
		membership.iscomm = true; 
		membership.discover = true;
		return membership;
	}
	
	//we've found a new contact
	public void addContact(InetAddress contact, long flags) {
		if(newcontacts==null) newcontacts = new Vector<InetAddress>();
		if(contacts==null) contacts = new Vector<InetAddress>();
		
		synchronized(newcontacts) { 
			newcontacts.add(contact); 
			if(((flags & DiscoveryControl.UDPBC) == DiscoveryControl.UDPBC) ||
			   ((flags & DiscoveryControl.UDPMC) == DiscoveryControl.UDPMC)) {
				   
			   }
			   
			hasNewContacts = true;
		}
	}
	
	
}

class ProcessNewContacts implements Runnable {
	
	public void run() {
		
	}
	
}
