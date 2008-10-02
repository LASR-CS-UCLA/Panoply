package panoply.sphere;


import java.util.Vector;

/**
 * GroupSphereHandle is a virtual sphere that is aware of other siblings
 * and may even route events through those other spheres. The GSH is associated
 * with a specific sphere membership.
 * 
 * For example, we may participate in many long term relationships, but
 * cannot be connected to those other spheres at all times. The GSH is
 * instantiated at launch time and will attempt to maintain an awareness
 * of other nearby spheres who participate in that relationship. 
 * 
 * When we are connected to the Sphere Leader for the membership, the 
 * SphereHandle points at that leader. Otherwise, it points at the local leader.
 * 
 * 
 * Qs:
 * Does the GroupSphereHandle have it's on EventProcessor? 
 * 
 * @author kfe
 *
 */
public class GroupSphereHandle extends SphereHandle {
	
	SphereID sid; //the membership ID
	SphereMembership membership; //the membership this group represents
	Vector<SphereHandle> members; 
	
	public GroupSphereHandle(SphereMembership membership) {
		super(membership.sphereid);
		this.membership = membership;
		sid = membership.sphereid;
	}
	
	
}
