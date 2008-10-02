package panoply.event.scopes;

import panoply.event.EventReceiver;

public class TypeSeeking extends EventScope {
	int targetType;
	int []transitTypes;
	boolean foundType = false;
	
	public TypeSeeking(int targetType, int... transitTypes) {
		this.targetType = targetType;
		this.transitTypes = transitTypes;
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
		if(foundType) { //we've entered into a node of the sought type
						//so look for apps or sphere components
			if(er.getType() == EventReceiver.APPLICATION || er.getType() == EventReceiver.SPHERE_COMPONENT)
				return true;
			else
				return false;
		}
		
		else { //not yet found type
			if(er.getType() == targetType) { //is ER of target type?
				foundType = true;
				return true;
			} else {
				for(int i = 0;i<transitTypes.length;i++)
					if(er.getType()==transitTypes[i])
						return true;
			}
			return false;
		}
	}
}
