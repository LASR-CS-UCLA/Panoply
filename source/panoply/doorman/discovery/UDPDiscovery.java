package panoply.doorman.discovery;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import panoply.doorman.Doorman;
import panoply.event.DiscoveryControl;
import panoply.event.DiscoveryEvent;
import panoply.utils.NetworkMessage;
import panoply.utils.debug.Debug;
import panoply.event.EventSender;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;

public class UDPDiscovery extends EventSender implements DiscoveryInterface {
	Doorman dm;
	DatagramSocket s = null;
    public static int BC_SPHERE_PORT = 5570;
    InetAddress group = null;
    boolean running = true;
    boolean killed = false;
    
	Thread discthread;
    public UDPDiscovery() {
        try  {
            s = new DatagramSocket(BC_SPHERE_PORT);
            s.setBroadcast(true);
    		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);

       } catch (IOException e)  {
            e.printStackTrace();
        }
	   discthread = new Thread(this,"UDPDiscovery");
	   discthread.start();
    }

    
    public void run() {
		
		byte buf[];
        String msg = null;
        DatagramPacket recv;
		DiscoveryEvent de;
        while(!killed) {
            
            while(running) {
                try  {
					if(s==null)
						try  {
				            s = new DatagramSocket(BC_SPHERE_PORT);
				            s.setBroadcast(true);

				       } catch (IOException e)  {
				            e.printStackTrace();
				        }
						
					s.setSoTimeout(3500);
					buf = new byte[1500];
			        recv = new DatagramPacket(buf, buf.length);
                    s.receive(recv);
					msg = new String(recv.getData(), recv.getOffset(), recv.getLength()); 
					if(dm.sif.isMyAddress(recv.getAddress())) {
						//Heard my own beacon, dropping...
						continue;
					}
					//create a DiscoveryEvent (MEMBERSHIP, DISCOVERY)
					de = new DiscoveryEvent();
					de.setAttachment(new NetworkMessage(recv));
					de.setFlags(getFlags());
					sendMyEvent(de);

                } catch (java.net.SocketTimeoutException ste) {
					continue;
                } catch (IOException e)  {
                    Debug.println("UDPDiscovery",Debug.INFO,e.toString());
					continue;
                } 
            }
           try { Thread.sleep(2500); } catch (InterruptedException ie) {};
        }
    }

	public void setDoorman(Doorman dm) {
		this.dm = dm;
		setOutgoingEventHandler(dm);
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
	
	public int getFlags() { return DiscoveryControl.UDPBC; }

}
