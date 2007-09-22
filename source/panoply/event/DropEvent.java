package panoply.event;

import panoply.apps.analyzer.event.*;

public class DropEvent extends Event {
    public DropEvent() {
        super();
        this.type.val = EventType.DROPEVENT;        
	}
    
    public DropEvent(int subtypeval, EventToDrop eventtodrop) {
        super();
        this.type.val = EventType.DROPEVENT;
        this.subType.val = subtypeval;
        this.attachment = eventtodrop;
    }
}
