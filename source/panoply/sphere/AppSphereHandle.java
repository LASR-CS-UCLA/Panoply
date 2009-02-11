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

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.CodeID;
import panoply.apps.analyzer.log.PanoplyLogger;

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
    EventReceiver er;
    public volatile Thread ashthread;
    boolean killed = false;
    int rxevents = 0;
	//SphereID appid = null;
    SphereID localsphereid = null;
	boolean connected = false;
	SphereApp app;
	static boolean overrideProducerReset = false;
	int eventCtr = 0;
	
    public AppSphereHandle(Network netdesc, SphereApp recvr) {
        super(netdesc);
		//appid = recvr.getLocalSphereID(); 
		//kfe: NOT INITIALIZED YET
		er = (EventReceiver) recvr; //application event receiver to pass events down
		app = recvr;
        internal = netdesc;
		queuedevents = new LinkedBlockingQueue();
		connect();
        ashthread = new Thread(this,"AppSphereHandle");
        ashthread.setPriority(Thread.MAX_PRIORITY);
        ashthread.start();
        
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
    }
    
	public void connect() {
		
		connected = false;
        
        while(!connected) {
                try { 
					if(sock!=null) sock.close();
					sock = connectInternal(SocketFactory.getDefault());
                    oos = new ObjectOutputStream(sock.getOutputStream());
                    ois = new ObjectInputStream(sock.getInputStream());
					if (PanoplyLogger.on) {
						PanoplyLogger.logPanoplyObjectCreated(
							oos,		// createdObject
							this, 		// creatorObject
							null		// unknown conditionEvent
							);
						PanoplyLogger.logPanoplyObjectCreated(
								ois,		// createdObject
								this, 		// creatorObject
								null		// unknown conditionEvent
								);
					}
					//while(is.available()<=0) try { Thread.sleep(500); } catch (InterruptedException ie) {}
					try {
						localsphereid = (SphereID) ois.readObject();
						System.out.println("Connected to " + localsphereid);
						if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectAssociated(
								null,			// protocolID
								this,			// sourceObject
								localsphereid, 	// destObject
								null			// conditionEvent
								);
					} catch (ClassNotFoundException cnfe) {
						cnfe.printStackTrace();
					}
                    //ashthread = new Thread(this);
                    //ashthread.start();
					connected = true;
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
    public void queueEvent(Event event) {  
        assert(queuedevents!=null);
        if(event.getTypeVal() == EventType.DIRECTED)
        {
            Event embeddedEvent = (Event) event.getAttachment();
            if(!overrideProducerReset) embeddedEvent.eventproducer = app.getAppID();
            event.setAttachment(embeddedEvent);
        }
		if(!overrideProducerReset) event.eventproducer = app.getAppID();  
    	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved (
    			CodeID.P_APP_SPHERE_HANDLE_RECV2, event, null, this, null);
        queuedevents.offer(event);
		flushEvents();
    }
    
    //inbound event for the application
    public void queueToApp(Event event) {
        rxevents++;
        if(er == null) {System.err.println("AppSphereHandle: called queueEvent with null handler specified"); return;}   
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
				CodeID.P_APP_SPHERE_HANDLE_SEND, event, this, er, null);             
        er.queueEvent(event);        
    }
    
    public void setReceiver(EventReceiver er) {
        this.er = er;
    }
    
    public void flushEvents() {
        Event evt = null;
		if(oos == null) {
			if(Debug.on) Debug.println(moduleName,Debug.WARNING,"ObjectOutputStream is NULL, can't flush");
			return;
		}
		synchronized(oos) {
	        do {
	        	evt = queuedevents.poll();
	            if(evt!=null) {
	                try {						
	                    assert(oos!=null);

		            	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
		            			CodeID.P_APP_SPHERE_HANDLE_SEND2,	// protocolID
		            			evt,	// analyzerEventInterface
		            			this, 	// forwarder
		            			oos, 	// receiver
		            			null	// unknown conditionEvent
		            			);
						oos.writeObject(evt);
	                    oos.flush();
						oos.reset();
	                    
	                    //Rate Limit application event flow
	                    //TODO: detect burst event flows and apply intelligent
	                    //flow-control?
	                    //eventCtr++;
	                    //
						//if(eventCtr%10==0) {
	                    //	try { Thread.sleep(0); } catch (Exception e) {}
	                    //	eventCtr = 0;
	                    //}

	                    } catch (IOException e) {
	                    if(sock.isClosed()) connect();
							
	                        e.printStackTrace();
	                    }
	            }
	        } while (evt!=null && oos!=null);
		}
    }
    
    //watch the input stream for any incoming objects
    //when we get one, read it in and ship it back to the application
    
    public void run() {
        Event evt = null;
		boolean first = true;
        while (!killed) {
            try {
                while (!killed && connected) {
                    try {
                        evt = (Event) ois.readObject();
						first = false;
                    } catch (ClassNotFoundException cnfe) {
                        cnfe.printStackTrace();
                    } catch (EOFException eof) {
                        oos.close();
                        ois.close();
                        sock.close();
                        break;
                    }

                    if (evt != null) {
                    	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
                    			CodeID.P_APP_SPHERE_HANDLE_RECV,		// protocolID
                    			evt,		// analyzerEventInterface
                    			ois, 		// sender
                    			this, 		// receiver
                    			null		// conditionEvent
                    			);
						//if(Debug.on) Debug.println("AppSphereHandle",Debug.DETAIL,"Got an event for app : " + evt);
						queueToApp(evt);
                    }
                }
            } catch (IOException ie) {
                //ie.printStackTrace();
				if(killed) { 
                    continue;
                }
                if(first) {
					
					System.out.println("...reconnecting....");
					connect();
					continue;
				}
				
				if(Debug.on) Debug.println("AppSphereHandle",Debug.WARNING,"Exception in read : " + ie.getMessage() + ", app shutdown");
				ie.printStackTrace();
				System.out.println(ie);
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
			try {
				Thread.sleep(250);
			} catch (InterruptedException ie) {}
       }
    }

    public void shutdown() {
        killed = true;
        try {
        if(ois!=null) { ois.close(); ois = null; }
        if(oos!=null) { oos.close(); oos = null; }
        } catch (IOException ie) {
            ie.printStackTrace();
            
        }
        
        ashthread.interrupt();
    }


	public SphereID getLocalsphereid() {
		return localsphereid;
	}
	

	public String toString() {
		if(localsphereid!=null)
			return localsphereid.toString();
		else return "<disconnected local sphere>";
	}
    
}