package panoply.event;

public class PowerEvent extends Event {

	public PowerEvent(EventSubType subType) {
		super();
		type.val = EventType.POWER;
		this.subType = subType;
	}
	
}
