package panoply.event;

import panoply.apps.analyzer.event.*;

public class DropEvent extends Event {
	public static final String USER_TYPE_DROP_EVENT = "dropevent";
    public DropEvent() {
        super();
        this.type.val = EventType.APPLICATION;
        this.setUserType(USER_TYPE_DROP_EVENT);
	}
    
    public DropEvent(int subtypeval, EventToDrop eventtodrop) {
        super();
        this.type.val = EventType.APPLICATION;
        this.subType.val = subtypeval;
        this.setUserType(USER_TYPE_DROP_EVENT);
        this.attachment = eventtodrop;
    }
}
