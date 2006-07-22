package panoply.apps.smartparty;

public class RatedContent implements Comparable<RatedContent> {
	String name;
	int rating;
	
	public RatedContent(String name, int rating) {
		this.name = name;
		this.rating = rating;
	}

	public int compareTo(RatedContent other) {
		if(rating < other.rating) return -1;
		if(rating == other.rating) return 0;
		return 1;
	}
	
	public String toString() {
		return name + ";" + rating;
	}
	
	@Override 
	public boolean equals(Object rc) {
		
		if(this.name.equals(((RatedContent) rc).name)) return true;
		else return false;
	}
}
