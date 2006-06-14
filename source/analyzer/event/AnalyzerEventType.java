package analyzer.event;

public class AnalyzerEventType {
	String type;					// type of this event
	AnalyzerEventType subType;		// subtype
	
	/*
	 * Constructor
	 * 
	 */
	public AnalyzerEventType (String atype, AnalyzerEventType subtype) {
		type = atype;
		subType = subtype;
	}
	
	/*
	 * Constructor
	 */
	public AnalyzerEventType (String atype) {
		type = atype;
		subType = null;
	}
	
	/*
	 * Constructor
	 * 
	 */
	public AnalyzerEventType (String atype, String subtype) {
		type = atype;
		subType = new AnalyzerEventType (subtype);
	}
	
	/*
	 * 
	 * Constructor
	 * 
	 */
	public AnalyzerEventType (String atype, String subtype1, String subtype2) {
		type = atype;
		subType = new AnalyzerEventType (subtype1, subtype2);
	}
	
	public String toString () {
		StringBuffer sb = new StringBuffer ();
		if (type == null) sb.append("?");
		else sb.append(type);
		
		if (subType != null) {
			sb.append("~~");
			sb.append(subType.toString());
		}
		
		return sb.toString();
	}
}
