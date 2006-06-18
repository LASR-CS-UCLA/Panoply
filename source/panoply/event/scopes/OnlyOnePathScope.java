package panoply.event.scopes;

import panoply.event.EventReceiver;


public class OnlyOnePathScope extends EventScope {
	
	transient boolean delivered = false;
	
	@Override
	public boolean checkForProcessing() {
		return true;
	}
	
	@Override
	public boolean checkForDelivery(EventReceiver er) {	
		
		if(!delivered) {
			delivered = true;
			return true;
		}
		else return false;
	}
	
}
