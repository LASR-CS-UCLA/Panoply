package panoply.event;

import java.net.DatagramPacket;
import java.net.InetAddress;

public class DiscoveryEvent extends Event {
	
	public DiscoveryEvent() {
		super(new EventType(EventType.MEMBERSHIP), new EventSubType(
				EventSubType.DISCOVERY));
		
	}
	
	public DiscoveryEvent(DatagramPacket dp) {
		attachment = dp;
	}
	
	
	
}
