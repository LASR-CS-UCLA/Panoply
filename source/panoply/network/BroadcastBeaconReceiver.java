package panoply.network;

import java.net.*;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Iterator;
import java.io.*;

public class BroadcastBeaconReceiver implements Runnable {
    DatagramSocket s = null;
    public static int    BC_SPHERE_PORT = 5570;
    InetAddress group = null;
    boolean running = true;
    boolean killed = false;
    
    public BroadcastBeaconReceiver(String iface) {
        try  {
            s = new DatagramSocket(BC_SPHERE_PORT);
            s.setBroadcast(true);
            NetworkInterface eth = NetworkInterface.getByName(iface);
       } catch (IOException e)  {
            e.printStackTrace();
        }
    }

    
    public void run() {
        byte buf[] = new byte[1500];
        String msg = null;
        DatagramPacket recv = new DatagramPacket(buf, buf.length);
        long c = 0;
        while(!killed) {
            
            while(running) {
                try  {
                    s.receive(recv);
                } catch (IOException e)  {
                    System.out.println("BroadcastBeaconReceiver:" + e.toString());
                }
                msg = new String(recv.getData(), recv.getOffset(), recv.getLength()); 
                System.out.println(c++ + ": " +msg);
            }
            Thread.yield();
        }
    }

    public static void main(String args[]) {
        BroadcastBeaconReceiver mbr = new BroadcastBeaconReceiver(args[0]);
        Thread T = new Thread(mbr);
        T.start();
    }
    
}

