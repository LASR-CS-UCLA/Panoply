package panoply.apps.smartparty.simulation;

public class GuestScore implements Comparable {
	Guest guest;
	double score;
	public GuestScore(Guest guest, double score) {
		this.guest = guest;
		this.score = score;
	}
	public int compareTo(Object o) {
		GuestScore other = (GuestScore) o;
		if(this.score < other.score) return 1;
		if(this.score == other.score) return 0;
		return -1;
	}
	
	public String toString() {
		return new String("Guest " + guest + " with score " + score);
	}
}
