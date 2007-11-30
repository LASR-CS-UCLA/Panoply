package panoply.apps.smartparty;

public class RatedContent implements Comparable<RatedContent> {
	String name;
	MediaMetaData content;
	double rating;
	double decay;
	
	public RatedContent(String name, double rating) {
		this.name = name;
		this.rating = rating;
		this.decay = 0;
	}

	public RatedContent(MediaMetaData media, double rating) {
		this.name = media.filename;
		this.content = media;
		this.rating = rating;
		this.decay = 0;
	}
	
	public int compareTo(RatedContent other) {
		if((rating-decay) < (other.rating-other.decay)) return -1;
		if((rating-decay) == (other.rating-other.decay)) return 0;
		return 1;
	}
	
	public String toString() {
		return name + ";" + getRating();
	}
	
	public void resetDecay() {
		decay = 0;
	}
	public void setDecay(double decayVal) {
		decay += decayVal;
	}
	
	public double getDecay() {
		return decay;
	}
	
	public void updateDecay(double val) {
		if(decay==0 || val == 1.0) return;
		
		decay*=val;
		if(decay<0) decay = 0;
	}
	
	@Override
	public int hashCode() {
		return name.hashCode();
	}
	
	@Override 
	public boolean equals(Object rc) {
		
		if(this.name.equals(((RatedContent) rc).name)) return true;
		else return false;
	}

	public double getPureRating() {
		return rating;
	}

	
	public double getRating() {
		return rating-decay;
	}
	
	public void setRating(double val) {
		rating =  val;
	}

	public String getName() {
		return name;
	}
}
