package panoply.event;

import panoply.sphere.SphereID;

public class MembershipManagementEvent extends Event {
	public static int LEADERPROPOSAL = 0;
	public static int LEADERACK = 1;
	protected int zmtype;
	SphereID candidate;
	long bindtime;
	SphereID membership;
	
	public MembershipManagementEvent(SphereID sid, SphereID membershipid, long bindingtime, int type ) {
		this.type = new EventType(EventType.SPHEREMANAGEMENT);
		this.subType = new EventSubType(EventSubType.UPDATE);
		this.zmtype = type;
		bindtime = bindingtime;
		candidate = sid;
		membership = membershipid;
	}
	
	public SphereID getLeaderID() {
		return candidate;
	}
	
	public SphereID getMembershipID() {
		return membership;
	}
	
	public long getLeaderBindTime() {
		return bindtime;
	}
	
	public int getManagementType() {
		return zmtype;
	}
}
