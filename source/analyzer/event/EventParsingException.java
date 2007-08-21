package analyzer.event;

public class EventParsingException extends Exception{

	/**
	 * 
	 */
	private static final long serialVersionUID = 428455791209057475L;
	
	public static final String LONG_EXPECT = "Expecting a long";
	public static final String STRING_EXPECT = "Expecting a string";
	public static final String EVENT_TYPE_EXPECT = "Expecting an event type";
	public static final String OBJECT_TYPE_EXPECT = "Expecting an object type";
	public static final String CLOSE_TAG_EXPECT = "Expecting a close tag";
	public static final String INVALID_TAG = "Invalid tag";
	public static final String NULL_EVENT = "Null event";
	
	public EventParsingException(String msg){
		super(msg);
	}
}
