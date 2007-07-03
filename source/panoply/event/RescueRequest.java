package panoply.event;

import java.io.Serializable;

public class RescueRequest extends Event implements Serializable {
 
	public RescueRequest() {
		super();
	    this.type.val = EventType.CONNECTIVITY;
	    this.subType.val = EventSubType.RESCUE;
	}
}
