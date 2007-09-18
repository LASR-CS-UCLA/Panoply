package panoply.doorman.discovery;

import java.net.*;
import java.io.*;

import panoply.doorman.Doorman;
import panoply.event.DiscoveryControl;
import panoply.event.DiscoveryEvent;
import panoply.utils.NetworkMessage;
import panoply.utils.debug.Debug;
import panoply.event.EventSender;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;

public class MulticastDiscovery extends EventSender implements DiscoveryInterface {
	Doorman dm;
	Thread discthread;

	MulticastSocket s = null;
    public static String MC_SPHERE_GROUP = "225.1.1.1";
    public static int    MC_SPHERE_PORT = 5560;
    InetAddress group = null;
    boolean running = true;
    boolean killed = false;
    
    public MulticastDiscovery() {
        try  {
            group = InetAddress.getByName(MC_SPHERE_GROUP);
            s = new MulticastSocket(MC_SPHERE_PORT);
    		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
            //s.joinGroup(group);

        } catch (UnknownHostException e)  {
            e.printStackTrace();
        } catch (IOException e)  {
            e.printStackTrace();
        }
		   discthread = new Thread(this,"MulticastDiscovery");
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
					//if(!s.isBound())
						try {
						
							s.joinGroup(group);
							} catch (IOException ie) {
								ie.printStackTrace();
							}
					s.setSoTimeout(3500);
					buf = new byte[1500];
			        recv = new DatagramPacket(buf, buf.length);
					
                    s.receive(recv);
					msg = new String(recv.getData(), recv.getOffset(), recv.getLength()); 
					if(dm.sif.isMyAddress(recv.getAddress())) {
						//if(Debug.on) Debug.print("MulticastDiscovery", Debug.DETAIL, "Heard my own beacon, dropping...");
						continue;
					}
					//create a DiscoveryEvent (MEMBERSHIP, DISCOVERY)
					Debug.println("MulticastDiscovery",Debug.INFO,"Found " + msg);
					de = new DiscoveryEvent();
					de.setAttachment(new NetworkMessage(recv));
					de.setFlags(getFlags());
					sendMyEvent(de);

                } catch (java.net.SocketTimeoutException ste) {
					continue;
                } catch (SocketException se) {
					Debug.println("MulticastDiscovery",Debug.EXTRAINFO,"SocketException  - delaying 2 seconds.");
					try { Thread.sleep(2000); } catch (InterruptedException ie) { ie.printStackTrace(); }
					continue;
                } catch (IOException e)  {
                    Debug.println("MulticastDiscovery",Debug.WARNING,e.toString());
					continue;
                } 
            }
			try {
				s.leaveGroup(group);
			} catch (IOException ie ) { ie.printStackTrace(); }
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
	
	public int getFlags() { return DiscoveryControl.UDPMC; }

}

