package panoply.apps.smartparty.simulation;

public class GuestLink {
GuestProfile g = null;
double linkVal = 0;


	public GuestLink(GuestProfile gp, double link) {
		g = gp;
		linkVal = link;
	}
	
	public double linkVal() {
		return linkVal;
	}
	
	public GuestProfile guestProfile() {
		return g;
	}
}
