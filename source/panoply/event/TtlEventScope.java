package panoply.event;

public class TtlEventScope extends EventScope {
	int ttl=0;
	
	public TtlEventScope(int timeToLive) {
		ttl = timeToLive;
	}
	
	@Override
	public void process() {
		if(!processed)
		ttl--;
		processed = true;
	}
	
	@Override
	public boolean withinScope(EventReceiver er) {
		if(ttl>0)
			return true;
		else return false;
	}
	
}
