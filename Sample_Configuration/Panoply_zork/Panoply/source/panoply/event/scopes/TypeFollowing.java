package panoply.event.scopes;

import panoply.event.EventReceiver;

public class TypeFollowing extends EventScope {
	int targetType;
	boolean foundType = false;
	
	public TypeFollowing(int type) {
		targetType = type;
	}
	@Override
	public boolean checkForProcessing() {
		return true;
	}
	
	/*
	 * Deliver to a EventReceiver if it matches the specified type *or*
	 * if we've already entered into a receiver of the correct type, deliver
	 * to local applications or Sphere components.
	 */
	@Override
	public boolean checkForDelivery(EventReceiver er) {
		if(er.getType() == targetType) foundType = true;
		if(er.getType() == targetType || 
		   (foundType && (er.getType() == EventReceiver.APPLICATION || 
		   er.getType() == EventReceiver.SPHERE_COMPONENT)))
			return true;
		else return false;
	}
}
