package panoply.apps.smartparty;

/*
 * associates a value with a name
 * used in matching genre, artist and storing average preference in MediaPrefs
 */

public class RatedField {
	public String name = "";
	public double value = 0.0;
	
	RatedField(String s, double val) {
		name = s;
		value = val;
	}
	
	public boolean equals(Object o) {
		RatedField other = (RatedField) o;
		if (name.equals(other.name))
			return true;
		else
			return false;
	}
	
	public int hashCode() {
		return name.hashCode();
	}
	
	public String toString() {
		StringBuffer sb = new StringBuffer();
		sb.append('[' + name + ',' + value + ']');
		return new String(sb);
	}
}