package analyzer.event;

import analyzer.*;
import analyzer.object.AnalyzerObjectType;
import analyzer.object.DefaultStatelessAnalyzerObject;

public class AnalyzerEventType extends AnalyzerObjectType {
	public static final String APP_NATIVE_EVENT = "AppNativeEvent";
	public static final String OBJECT_CREATION_EVENT = "ObjectCreationEvent";
	public static final String OBJECT_ASSOCIATION_EVENT = "ObjectAssociateEvent";
	public static final String OBJECT_UNASSOCIATION_EVENT = "ObjectUnassociateEvent";
		
	/*
	 * Constructor
	 */
	public AnalyzerEventType () {
		this(null, null);
	}
	
	/*
	 * Constructor
	 */
	public AnalyzerEventType (String atype) {
		this(atype, null);
	}
	
	/*
	 * Constructor
	 * 
	 */
	public AnalyzerEventType (String atype, AnalyzerEventType subtype) {
		super(atype, subtype);
	}
	
	/*
	 * Constructor
	 * 
	 */
	public AnalyzerEventType (String[] typs) {
		super(typs);
	}

	/**
	 * Generate an AnalyzerEvent 
	 * 
	 * @param creator
	 * @param sender
	 * @param receiver
	 * @param finalReceiver
	 * @param eventstatus:
	 *            (send/receive/queue, ...) those constants defined in
	 *            AnalyzerEvent
	 */
	public AnalyzerEvent createAnalyzerEvent(Object creator,
			Object sender, Object receiver, Object finalReceiver,
			int eventstatus // status defined in
								// AnalyzerEvent.EVENTSTATUS_????
	) {
		AnalyzerEvent e = AnalyzerEvent.generateEvent(
				this, // type of event
				null, // auto generated userDefinedID
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(creator),
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(sender),
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(receiver),
				eventstatus);
		return e;
	}	
	
	public static AnalyzerEventType parseEventType(String s){
		if ((s==null) || s.equals("")) return null;
		
		int index = s.indexOf(OBJ_TYP_SEPERATOR);
		if (index<0) {
			// no subtype
			return new AnalyzerEventType(s, null);
		} else if (index==0) {
			String subtypestr = s.substring(index+OBJ_TYP_SEPERATOR.length());
			return new AnalyzerEventType(null, parseEventType(subtypestr));
		} else {
			String subtypestr = s.substring(index+OBJ_TYP_SEPERATOR.length());
			return new AnalyzerEventType(s.substring(0, index), parseEventType(subtypestr));
		}
	}
}
