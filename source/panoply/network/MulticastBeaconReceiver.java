package panoply.network;

import java.net.*;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Iterator;
import java.io.*;

public class MulticastBeaconReceiver implements Runnable {
    MulticastSocket s = null;
    public static String MC_SPHERE_GROUP = "131.179.32.255";
    public static int    MC_SPHERE_PORT = 5560;
    InetAddress group = null;
    boolean running = true;
    boolean killed = false;
    
    public MulticastBeaconReceiver(String iface) {
        try  {
            group = InetAddress.getByName(MC_SPHERE_GROUP);
            s = new MulticastSocket(MC_SPHERE_PORT);
            NetworkInterface eth = NetworkInterface.getByName(iface);
            s.joinGroup(group);
//            s.setNetworkInterface(eth);
            System.out.println("IF: "+s.getNetworkInterface().toString());
                    
        } catch (UnknownHostException e)  {
            e.printStackTrace();
        } catch (IOException e)  {
            e.printStackTrace();
        }
    }

    
    public void run() {
        byte buf[] = new byte[1500];
        String msg = null;
        DatagramPacket recv = new DatagramPacket(buf, buf.length);
        
        while(!killed) {
            
            while(running) {
                try  {
                    s.receive(recv);
                } catch (IOException e)  {
                    System.out.println("MulticastBeaconReceiver:" + e.toString());
                }
                msg = new String(recv.getData(), recv.getOffset(), recv.getLength()); 
                System.out.println(msg);
            }
            Thread.yield();
        }
    }

    public static void main(String args[]) {
        MulticastBeaconReceiver mbr = new MulticastBeaconReceiver(args[0]);
        Thread T = new Thread(mbr);
        T.start();
    }
    
}

