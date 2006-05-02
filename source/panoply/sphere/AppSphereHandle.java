/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import panoply.network.Network;
import panoply.utils.debug.Debug;
import panoply.event.*;
import java.io.*;
import java.net.ConnectException;
import java.net.Socket;


import javax.net.SocketFactory;
import java.util.concurrent.*;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class AppSphereHandle extends SphereHandle implements Runnable {

    Socket sock = null;
    InputStream is = null;
    OutputStream os = null;
    ObjectOutputStream oos = null;
    ObjectInputStream ois = null;
    BufferedOutputStream bos = null;
    BufferedInputStream  bis = null;
    EventReceiver er;
    public volatile Thread ashthread;
    boolean killed = false;
    int rxevents = 0;
    SphereID localsphereid = null;
    public AppSphereHandle(Network netdesc, EventReceiver recvr) {
        super(netdesc);
        boolean connected = false;
        er = recvr; //application event receiver to pass events down
        internal = netdesc;
        queuedevents = new PriorityBlockingQueue();
        while(!connected) {
                try { 
                    sock = connectInternal(SocketFactory.getDefault());
                    
                    connected = true;
                    
                    os = sock.getOutputStream();
                    bos = new BufferedOutputStream(os, 50*1024);
                    oos = new ObjectOutputStream(bos);
                    oos.flush();
                    //sock.getOutputStream().flush();
                    is = sock.getInputStream();
                    bis = new BufferedInputStream(is, 50*1024);
                    ois = new ObjectInputStream(bis);
					try {
						localsphereid = (SphereID) ois.readObject();
					} catch (ClassNotFoundException cnfe) {
						cnfe.printStackTrace();
					}
                    ashthread = new Thread(this);
                    ashthread.start();
                } catch(ConnectException ie) { 
                    
					continue;     
                } catch(IOException ie) {
                ie.printStackTrace();
                }
				if(!connected) {
					try {
						if(Debug.on) Debug.println("AppSphereHandle",Debug.WARNING,"Can't connect to local sphere... will retry in 1 sec");
						Thread.sleep(1000);
					} catch (InterruptedException ie) {
						ie.printStackTrace();
					}
				}
        }
    }
    
	
    //Queue an outbound event for this sphere
    public void deliverEvent(Event event) {  
        assert(queuedevents!=null);
        queuedevents.offer(event);
    }
    
    //inbound event for the application
    public void queueEvent(Event event) {
        rxevents++;
        if(er == null) {System.err.println("AppSphereHandle: called queueEvent with null handler specified"); return;}
        er.queueEvent(event);
        
    }
    
    public void setReceiver(EventReceiver er) {
        this.er = er;
    }
    
    public void flushEvents() {
        Event evt = null;
        do {
        	evt = queuedevents.poll();
            if(evt!=null) {
                try {
                    assert(oos!=null);
					oos.writeObject(evt);
                    oos.flush();
                    //bos.flush();
                    //sock.getOutputStream().flush();
                    
                    try { Thread.sleep(2); } catch (Exception e) {}
                    } catch (IOException e) {
                        System.out.println("Exception in flush.");
                        e.printStackTrace();
                }
            }
        } while (evt!=null && oos!=null);
    }
    
    //watch the input stream for any incoming objects
    //when we get one, read it in and ship it back to the application
    
    public void run() {
        Event evt = null;
        while (!killed) {
            try {
                while (!killed) {
                    try {
                        bos.flush();
                        evt = (Event) ois.readObject();
                    } catch (ClassNotFoundException cnfe) {
                        cnfe.printStackTrace();
                    } catch (EOFException eof) {
                        oos.close();
                        ois.close();
                        sock.close();
                        break;
                    }

                    if (evt != null) {
                        queueEvent(evt);
                    }
                }
            } catch (IOException ie) {
                if(Debug.on) Debug.println("AppSphereHandle",Debug.WARNING,"Exception in read : " + ie.getMessage() + ", app shutdown");
                shutdown();
                boolean hassm = false;
                Thread []threads = new Thread[Thread.activeCount()];
                Thread.enumerate(threads); 
                for(int i=0;i<threads.length;i++) {
                    if(threads[i].getName().equals("SphereManager"))
                        hassm = true;
                }
                if(!hassm) System.exit(0);
            }
       }
    }

    public void shutdown() {
        try {
        if(ois!=null) { ois.close(); ois = null; }
        if(oos!=null) { oos.close(); oos = null; }
        } catch (IOException ie) {
            ie.printStackTrace();
            
        }
        killed = true;
        ashthread.interrupt();
    }


	public SphereID getLocalsphereid() {
		return localsphereid;
	}
    
}