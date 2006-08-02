package analyzer.event;

public class EventParsingException extends Exception{

	/**
	 * 
	 */
	private static final long serialVersionUID = 428455791209057475L;
	
	public static final String LONG_EXPECT = "Expecting a long";
	public static final String STRING_EXPECT = "Expecting a string";
	public static final String EVENT_TYPE_EXPECT = "Expecting an event type";
	
	public EventParsingException(String msg){
		super(msg);
	}
}
