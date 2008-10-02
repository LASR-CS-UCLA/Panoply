package panoply.utils;

import java.io.Serializable;
import java.net.DatagramPacket;
import java.net.InetAddress;

public class NetworkMessage implements Serializable {

	String msg;
	InetAddress src;
	public NetworkMessage(DatagramPacket pkt) {
		src = pkt.getAddress();
		msg = new String(pkt.getData(),pkt.getOffset(),pkt.getLength());
	}
	public String getMsg() {
		return msg;
	}
	
	public InetAddress getAddress() {
		return src;
	}
	
}
