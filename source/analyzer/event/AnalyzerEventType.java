package analyzer.event;


public class AnalyzerEventType {
	String type;					// type of this event
	AnalyzerEventType subType;		// subtype
	public static final String EVENT_SEPERATOR = "~~"; 
	public static final String APP_NATIVE_EVENT = "AppNativeEvent";
	public static final String OBJECT_CREATION_EVENT = "ObjectCreationEvent";
	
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
			sb.append(EVENT_SEPERATOR);
			sb.append(subType.toString());
		}
		
		return sb.toString();
	}
	
	public static AnalyzerEventType parse(String s){
		if ((s==null) || s.equals("")) return null;
		
		int index = s.indexOf(EVENT_SEPERATOR);
		if (index<0) {
			// no subtype
			return new AnalyzerEventType(s, null);
		} else if (index==0) {
			String subtypestr = s.substring(index+EVENT_SEPERATOR.length());
			return new AnalyzerEventType(null, parse(subtypestr));
		} else {
			String subtypestr = s.substring(index+EVENT_SEPERATOR.length());
			return new AnalyzerEventType(s.substring(0, index), parse(subtypestr));
		}
	}
	
	public boolean equals(Object obj) {
		if (!(obj instanceof AnalyzerEventType)) return false;
		AnalyzerEventType eventType = (AnalyzerEventType) obj;
		
		if (eventType==null) return false;
		if (type==null){
			if (eventType.type!=null) return false;
		} else if (!type.equals(eventType.type)) return false;
		if (subType==null) return (eventType.subType==null);
		return subType.equals(eventType.subType); 
	}
	
	public int compare(AnalyzerEventType typ){
		if (typ==null) return 1;	// null is smallest
		if (type!=null){
			if (typ.type==null) return 1;
			int result = type.compareTo(typ.type);
			if (result!=0) return result;
		} else {
			if (typ.type!=null) return -1;
		}
		
		// have to check subtype
		if (subType==null) { 
			if (typ.subType==null) return 0;
			else return -1; 
		}
		
		// subType!=null
		return subType.compare(typ.subType);
	}
	
	public int hashCode(){
		String str = toString();
		if (str==null) return 0;
		return str.hashCode();
	}
}
