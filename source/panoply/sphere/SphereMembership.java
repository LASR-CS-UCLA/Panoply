package panoply.sphere;

import java.io.Serializable;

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
	boolean discover = true;
	boolean iscomm = false; //special: is this a communication sphere?
	
	static  int INITIAL = 0;
	static int DISCOVERY = 1;
	static int LEADER = 2;
	static int FOLLOWER = 3;
	static int ELECTION = 4;
	
	//MembershipThread
	
	public SphereMembership(SphereHandle shandle) {
		this.shandle = shandle;
		sphereid = shandle.getSphereid();
	}
	
	SphereMembership() {
		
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
	
	
}
