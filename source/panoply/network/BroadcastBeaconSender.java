package panoply.network;

import java.net.*;
import java.io.*;

import panoply.sphere.SpherePrefs;

public class BroadcastBeaconSender implements Runnable {
    DatagramSocket s = null;
    public static int    BC_SPHERE_PORT = 5570;
    InetAddress group = null;
    boolean running = true;
    boolean killed = false;
    String msg;
	String iface =  "";
    public BroadcastBeaconSender() {
        try  {
            s = new DatagramSocket();
            s.setBroadcast(true);
            
       } catch (IOException e)  {
            e.printStackTrace();
        }
    }

    
    public void run() {
        byte buf[] = msg.getBytes();
		IfController ifcontrol = new IfController(iface);
		DatagramPacket recv = null;
		recv = new DatagramPacket(buf, buf.length, ifcontrol.getBroadcastAddress(), BC_SPHERE_PORT);

        long c = 0;
        while(!killed) {
            
            while(running) {
                try  {
                    s.send(recv);
					Thread.sleep(1000);
                } catch (IOException e)  {
                    System.out.println("BroadcastBeaconSender:" + e.toString());
                } catch (InterruptedException ie) {
					ie.printStackTrace();
                }
            }
            Thread.yield();
        }
    }

    public static void main(String args[]) {
        BroadcastBeaconSender mbr = new BroadcastBeaconSender();
		mbr.msg = args[1];
		mbr.iface = args[0];
		Thread T = new Thread(mbr);
        T.start();
    }
    
}

