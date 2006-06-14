package panoply.event;

import java.io.Serializable;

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
	
	public void process() {
		
	}
	
	public boolean withinScope(EventReceiver er) {	
		return true;
	}
	
}
