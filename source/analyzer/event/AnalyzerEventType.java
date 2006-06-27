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
	public AnalyzerEventType (String[] typs) {
		String[] types = null;
		
		if (typs!=null) {
			
			// get the real depth
			int depth = 0;
			for (int i=0; i<typs.length; i++) {
				if (typs[i]!=null) depth++;
			}
			
			// now grab the types
			if (depth > 0) {
				types = new String [depth];
				int idx = 0;
				for (int i=0; i<typs.length; i++) {
					if (typs[i]!=null) {
						types[idx] = typs[i];
						idx++;
					}
				} // for
			} // if				
		}
		if ((types==null) || (types.length<=0)) {
			type = null;
			subType = null;
			return;
		}
		
		type = types[0];
		
		if (types.length==1) {
			subType = null;
			return;
		}
		
		AnalyzerEventType st = new AnalyzerEventType (types[types.length-1]);
		for (int i=types.length-2; i>0; i--) {
			st = new AnalyzerEventType (types[i], st);
		}
		
		subType = st;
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
