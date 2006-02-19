package panoply.doorman.discovery;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;

import panoply.doorman.Doorman;
import panoply.event.DiscoveryControl;

public class UDPDiscovery implements DiscoveryInterface {
	Doorman dm;
	DatagramSocket s = null;
    public static int BC_SPHERE_PORT = 5570;
    InetAddress group = null;
    boolean running = true;
    boolean killed = false;
    String iface;
	Thread discthread;
    public UDPDiscovery() {
        try  {
            s = new DatagramSocket(BC_SPHERE_PORT);
            s.setBroadcast(true);

       } catch (IOException e)  {
            e.printStackTrace();
        }
	   discthread = new Thread(this);
	   discthread.start();
    }

    
    public void run() {
		iface = dm.sif.getNif().getName();
		try {
        NetworkInterface eth = NetworkInterface.getByName(iface);
		} catch (SocketException se) {se.printStackTrace(); }
		
		byte buf[] = new byte[1500];
        String msg = null;
        DatagramPacket recv = new DatagramPacket(buf, buf.length);
        long c = 0;
        while(!killed) {
            
            while(running) {
                try  {
					s.setSoTimeout(3500);
                    s.receive(recv);
					msg = new String(recv.getData(), recv.getOffset(), recv.getLength()); 
	                System.out.println(c++ + ": " +msg);
                } catch (java.net.SocketTimeoutException ste) {
					continue;
                } catch (IOException e)  {
                    System.out.println("BroadcastBeaconReceiver:" + e.toString());
					continue;
                }
                
            }
           try { Thread.sleep(2500); } catch (InterruptedException ie) {};
        }
    }

	public void setDoorman(Doorman dm) {
		this.dm = dm;
	}

	public void startDiscovery() {
		// TODO Auto-generated method stub
		
	}

	public void stopDiscovery() {
		// TODO Auto-generated method stub
		
	}

	public boolean getAutoStart() { 
		return false;
	}
	
	public int getFlags() { return DiscoveryControl.UDP; }

}
