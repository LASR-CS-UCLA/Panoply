package panoply.event.scopes;

import panoply.event.EventReceiver;

public class TtlEventScope extends EventScope {
	int ttl=0;
	
	public TtlEventScope(int timeToLive) {
		ttl = timeToLive;
	}
	
	@Override
	public boolean checkForProcessing() {
		if(!processed)
		ttl--;
		processed = true;
		
		if(ttl>0) return true;
		else return false;
	}
	
	@Override
	public boolean checkForDelivery(EventReceiver er) {
		if(ttl>0 || er.getType() == EventReceiver.APPLICATION)
			return true;
		else return false;
	}
	
}
