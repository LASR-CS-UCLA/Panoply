package analyzer.object;

import java.io.*;
import java.util.StringTokenizer;
import analyzer.event.AnalyzerEventType;
import analyzer.event.EventParsingException;

/**
 * @author Nam Nguyen
 *
 */
public class AnalyzerObjectType implements Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = 6443780008156385729L;
	
	String type = null;					// type of this event
	AnalyzerObjectType subType = null;		// subtype
	
	public static final String OBJ_TYP_SEPERATOR = "~~"; 

	
	/*
	 * Constructor
	 */
	public AnalyzerObjectType (String atype) {
		this(atype, null);
	}
	
	/*
	 * Constructor
	 */
	public AnalyzerObjectType () {
		this(null, null);
	}
	
	/*
	 * Constructor
	 * 
	 */
	public AnalyzerObjectType (String atype, AnalyzerObjectType subtype) {
		init(atype, subtype);
	}
	
	/*
	 * Constructor
	 * 
	 */
	public AnalyzerObjectType (String[] typs) {
		String[] types = null;
		
		if (typs!=null) {
			
			// get the real depth
			int depth = 0;
			for (int i=0; i<typs.length; i++) {
				if ((typs[i]!=null) && !typs[i].equals("")) depth++;
			}
			
			// now grab the types
			if (depth > 0) {
				types = new String [depth];
				int idx = 0;
				for (int i=0; i<typs.length; i++) {
					if ((typs[i]!=null) && !typs[i].equals("")) {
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
		
		try {
			AnalyzerObjectType st = this.getClass().newInstance();
			st.init(types[types.length-1], null);
			for (int i=types.length-2; i>0; i--) {
				AnalyzerObjectType subst = st;
				st = this.getClass().newInstance();
				st.init(types[i], subst);
			}
			subType = st;
		} catch (Exception e) {
			System.out.println("Exception in creating AnalyzerObjectType"+e);
			subType = null;
		}
	}
	
	public void init(String atype, AnalyzerObjectType subtype) {
		type = atype;
		subType = subtype;
	}
	
	public String toString () {
		StringBuffer sb = new StringBuffer ();
		if (type == null) sb.append("?");
		else sb.append(type);
		
		if (subType != null) {
			sb.append(OBJ_TYP_SEPERATOR);
			sb.append(subType.toString());
		}
		
		return sb.toString();
	}
	
	public static AnalyzerObjectType parseObjectType(StringTokenizer st) throws EventParsingException{
		if (!st.hasMoreTokens()) {
			throw new EventParsingException(EventParsingException.OBJECT_TYPE_EXPECT);
		}
		return parseObjectType(st.nextToken());
	}
	
	public static AnalyzerObjectType parseObjectType(String s){
		if ((s==null) || s.equals("")) return null;
		
		int index = s.indexOf(OBJ_TYP_SEPERATOR);
		if (index<0) {
			// no subtype
			return new AnalyzerObjectType(s, null);
		} else if (index==0) {
			String subtypestr = s.substring(index+OBJ_TYP_SEPERATOR.length());
			return new AnalyzerObjectType(null, parseObjectType(subtypestr));
		} else {
			String subtypestr = s.substring(index+OBJ_TYP_SEPERATOR.length());
			return new AnalyzerObjectType(s.substring(0, index), parseObjectType(subtypestr));
		}
	}
	
	public boolean equals(Object obj) {
		if (!(obj instanceof AnalyzerObjectType)) return false;
		AnalyzerObjectType eventType = (AnalyzerObjectType) obj;
		
		if (eventType==null) return false;
		if (type==null){
			if (eventType.type!=null) return false;
		} else if (!type.equals(eventType.type)) return false;
		if (subType==null) return (eventType.subType==null);
		return subType.equals(eventType.subType); 
	}
	
	/**
	 * Compare 2 types lexical
	 * 
	 * @param typ
	 * @return
	 */
	public int compare(AnalyzerObjectType typ){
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
