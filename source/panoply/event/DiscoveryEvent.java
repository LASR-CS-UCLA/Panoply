package panoply.event;

import java.net.DatagramPacket;
import java.net.InetAddress;

public class DiscoveryEvent extends Event {
	
	long flags = 0;
	
	public DiscoveryEvent() {
		super(new EventType(EventType.MEMBERSHIP), new EventSubType(
				EventSubType.DISCOVERY));
		
	}
	
	public DiscoveryEvent(DatagramPacket dp) {
		attachment = dp;
	}

	public long getFlags() {
		return flags;
	}

	public void setFlags(long flags) {
		this.flags = flags;
	}
	
	
	
}
