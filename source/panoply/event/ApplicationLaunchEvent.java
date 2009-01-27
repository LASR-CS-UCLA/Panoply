package panoply.event;

public class ApplicationLaunchEvent extends Event {

	
	public ApplicationLaunchEvent(String app) {
		super();
		type  = new EventType(EventType.COMPONENT);
		subType = new EventSubType(EventSubType.START);
		attachment = app;
	}
	
	public ApplicationLaunchEvent(String app, String args) {
		super();
		type  = new EventType(EventType.COMPONENT);
		subType = new EventSubType(EventSubType.START);
		attachment = app;
		userType = args;
	}
}
