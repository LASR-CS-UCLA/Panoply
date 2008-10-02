package panoply.event;

public class TimeWarpEvent extends Event {
	/**
	 * 
	 */
	private static final long serialVersionUID = 3258125856164361269L;

	
	
	public TimeWarpEvent(long interval) {
		this.type = new EventType(EventType.TIMEWARP);
		this.subType = new EventSubType(EventSubType.START);
		setAttachment(interval);
	}
}
