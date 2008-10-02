package panoply.event.scopes;

import java.io.Serializable;
import panoply.event.EventReceiver;

public class EventScope implements Serializable {
	
	transient boolean processed = false;
	/*
	 * Examples:
	 * 
	 * Propagate fully (default?)
	 * Propagate n hops.
	 * Only propagate to social/location/device spheres.
	 * Propagate to parents then propagate down to children.
	 * 
	 */
	
	
	/*
	 * Event scoping processing. 
	 * EventProcessor:
	 * 	Check event scope before propagating.
	 * 	Update event scope if necessary.
	 * 		-increment TTL
	 * 		-change state in EventScope	
	 * 
	 */
	
	public EventScope() {
		
	}
	
	public boolean checkForProcessing() {
		return true;
	}
	
	public boolean checkForDelivery(EventReceiver er) {	
		return true;
	}
	
}
