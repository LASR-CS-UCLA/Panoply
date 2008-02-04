package panoply.sphere;

import java.io.Serializable;
import java.net.InetAddress;
import java.util.Vector;
import panoply.utils.debug.Debug;

import panoply.event.DiscoveryControl;
import panoply.network.Network;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;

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

public class SphereMembership extends DefaultStatelessAnalyzerObject implements Serializable {
	SphereID sphereid;
	String sharedsecret;
	SphereHandle shandle;
	transient int state = 0;
	transient Vector<InetAddress> contacts; 
	transient Vector<InetAddress> newcontacts;
	transient Vector<SphereHandle> members;
	
	transient SphereID localLeader = null;
	transient boolean isLocalLeader = false;
	transient boolean hasLocalLeader = false;
	transient long timeLastChangedLocationLeader = 0;
	transient boolean hasLocalBully = false;
	
	transient SphereHandle zoneLeader = null;
	transient boolean isZoneLeader = false;
	transient boolean hasZoneLeader = false;
	transient long timeLastChangedZoneLeader = 0;
	transient boolean hasZoneBully = false;
	
	transient boolean isConnectedToPrincipal = false;
	transient boolean isPrincipal = false;
	transient boolean hasNewContacts = false;
	boolean discover = true;
	transient boolean advertising = false;
	boolean iscomm = false; //special: is this a communication sphere?
	
	
	transient long bindTime = 0;
	transient long bindTimeRef = 0;
	transient long activeRelationTime = 0;
	
	static int INITIAL = 0;
	static int DISCOVERY = 1;
	static int LEADER = 2;
	static int FOLLOWER = 3;
	static int ELECTION = 4;
	
//	static int SLEEP_VARIANCE = 5000; //milliseconds we might wait

	//MembershipThread
	
	public SphereMembership(SphereHandle shandle) {
		this.shandle = shandle;
		sphereid = shandle.getSphereid();
		newcontacts = new Vector<InetAddress>();
		contacts = new Vector<InetAddress>();
		members = new Vector<SphereHandle>();
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
	}
	
	SphereMembership() {
		newcontacts = new Vector<InetAddress>();
		contacts = new Vector<InetAddress>();
		members = new Vector<SphereHandle>();
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);		
	}
	public void init() {
		if(newcontacts==null) newcontacts = new Vector<InetAddress>();
		if(contacts==null) contacts = new Vector<InetAddress>();
		if(members==null) members = new Vector<SphereHandle>();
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
	
	public static SphereMembership createMembership(String sID) {
		SphereMembership membership = new SphereMembership();
		membership.sphereid = new SphereID(sID);
		membership.iscomm = false; 
		membership.discover = true;
		return membership;
	}

	//we've found a new member
	public void addMember(SphereHandle sh, long flags) {
		synchronized(this) {
		if(newcontacts==null) newcontacts = new Vector<InetAddress>();
		if(contacts==null) contacts = new Vector<InetAddress>();
		if(members==null) members = new Vector<SphereHandle>();
		
		if(!members.contains(sh)){
			synchronized(members) { 
				//System.out.println("SphereMembership adding member to vector");
				members.add(sh); 
			}
		}
		}
	}

	
	//we've found a new contact
	public void addContact(InetAddress contact, long flags) {
		synchronized(this) {
		if(newcontacts==null) newcontacts = new Vector<InetAddress>();
		if(contacts==null) contacts = new Vector<InetAddress>();
		if(members==null) members = new Vector<SphereHandle>();
		if(!contacts.contains(contact) && !newcontacts.contains(contact)) {
			Debug.println("SphereMembership", Debug.INFO,"Contact is new!");
			synchronized(newcontacts) { 
				newcontacts.add(contact); 
				if(((flags & DiscoveryControl.UDPBC) == DiscoveryControl.UDPBC) ||
				   ((flags & DiscoveryControl.UDPMC) == DiscoveryControl.UDPMC)) {
					//Discovered via BC or MC
					
				   }
				   
			hasNewContacts = true;
			}
		}
		}
	}
	
	public boolean isContact(Network candidate) {
		if(newcontacts==null) newcontacts = new Vector<InetAddress>();
		if(contacts==null) contacts = new Vector<InetAddress>();
		InetAddress caddr = candidate.getGateway();
		if(Debug.on) Debug.println("SphereMembership",Debug.INFO,"Contact is " + caddr.toString());
		if(contacts.contains(caddr) || newcontacts.contains(caddr))
			return true;
		return false;
		
	}
	
	public void ageNewContacts() {
		synchronized(this) {
			for(InetAddress addr: newcontacts) {
				contacts.add(addr);
			}
			newcontacts.clear();
		}
	}
	
	public void removeContact(SphereHandle handle) {
		synchronized(this) {
		InetAddress contact = handle.getExternal().getGateway();
		if(newcontacts==null) newcontacts = new Vector<InetAddress>();
		if(contacts==null) contacts = new Vector<InetAddress>();
		if(members==null) members = new Vector<SphereHandle>();
		synchronized(contacts) {
			
			while(contacts.contains(contact)) {
				Debug.println("SphereMembership", Debug.INFO,"Contact exists in " + sphereid.readablename +", removing contact");
				contacts.remove(contact);
			}
		}
		synchronized(newcontacts) { 
			while(newcontacts.contains(contact)) {
				Debug.println("SphereMembership", Debug.INFO,"New contact exists, removing contact");
				newcontacts.remove(contact); 
			}
			if(newcontacts.size()==0)
			hasNewContacts = false;
		}
		synchronized(members) { 
			while(members.contains(handle)) {
				Debug.println("SphereMembership", Debug.INFO,"Member exists in " +sphereid.readablename +", removing contact");
				members.remove(handle); 
			}
			
		}
		
	}
	}
	
	public void resetLeader() {
		//synchronized() //protect the leader from synchronization issues
		
	}
	
	public void disconnectMembersBelowThreshold(int threshold) {
		SphereHandle thandle = null;
		synchronized(members) {
			for(int m=0;m<this.members.size();m++) {
				thandle = members.elementAt(m);
				if(thandle.getValue()<threshold && thandle.active && thandle.running) {
					if(Debug.on) Debug.println("SphereMembership",Debug.INFO,sphereid + " : disconnecting " + thandle.sphereid + " below threshold " + threshold);
					thandle.disconnect();
					thandle.unregister();
				}
			}
		}
	}
	
		
	public void updateRelationTime() {
		activeRelationTime = System.currentTimeMillis();
	}
	
	public long getRelationTime() {
		return activeRelationTime;
	}
	
	public void resetZoneLeader() {
		hasZoneLeader = false;
		
	}
}

