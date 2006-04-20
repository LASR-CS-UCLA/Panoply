package panoply.event;

import panoply.sphere.SphereID;

public class ZoneManagementEvent extends Event {
	public static int LEADERPROPOSAL = 0;
	public static int LEADERACK = 1;
	protected int zmtype;
	SphereID candidate;
	long bindtime;
	
	public ZoneManagementEvent(SphereID sid, long bindingtime, int type ) {
		this.type = new EventType(EventType.SPHEREMANAGEMENT);
		this.subType = new EventSubType(EventSubType.UPDATE);
		this.zmtype = type;
		bindtime = bindingtime;
		candidate = sid;
	}
}
