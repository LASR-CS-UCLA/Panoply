package panoply.sphere;

import panoply.network.*;
import panoply.utils.debug.Debug;

import java.io.*;
import java.util.*;
import java.util.concurrent.PriorityBlockingQueue;
import java.net.*;
import javax.net.*;

import panoply.event.*;

public class SphereHandle implements Serializable, EventReceiver, Runnable {
    protected Network external;
    protected Network internal;
    protected SphereID sphereid; // we need a way to name the sphere
    protected transient Socket sock;
    protected transient PriorityBlockingQueue<Event> queuedevents;
    protected transient EventReceiver localrcvr; // our local point of contact 
    protected transient int [] eventInterest;
    
    protected transient String[] supplementalInterest;
    
    protected boolean killed = false;
    
    protected boolean active = false;
    transient public boolean justdisconnected = false;
    
    transient ObjectOutputStream oos = null;
    
    transient ObjectInputStream ois = null;
    
    public transient Thread shthread;
    
    public SphereHandle(Network netdesc) {
        external = netdesc;
        queuedevents = new PriorityBlockingQueue(20);
    }
    
    public SphereHandle(SphereID sid, Socket sock, ObjectInputStream ois, ObjectOutputStream oos) {
        this.sock = sock;
        this.sphereid = sid;
        this.oos = oos;
        this.ois = ois;
        queuedevents = new PriorityBlockingQueue(20);
    }
    
    // Queue an event for this sphere
    public void queueEvent(Event event) {
        if(active && oos!=null) {
            if (event != null) {
                if (Debug.on)
                    Debug
                    .println("SphereHandle: sending event to remote sphere");
                try {
                    oos.writeObject(event);
                    //oos.flush();
                    //sock.getOutputStream().flush();
                    //sock.getOutputStream().flush();
                    if (Debug.on)
                        Debug
                        .println("SphereHandle: sent event to remote sphere");
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }
    
    public int[] getEventInterest() {
        return eventInterest;
    }
    
    public String[] getSupplementalEventInterest() {
        return supplementalInterest;
    }
    
    public void setEventReceiver(EventReceiver er) {
        this.localrcvr = er;
    }
    
    public void setObjectStreams(ObjectInputStream ois, ObjectOutputStream oos) {
        this.ois = ois;
        this.oos = oos;
    }
    
    // Do we have any current queued events?
    boolean hasQueuedEvents() {
        return !queuedevents.isEmpty();
    }
    
    // connect to the referenced sphere's external interface
    public Socket connectExternal(SocketFactory sf) throws IOException {
        sock = sf.createSocket(external.getGateway(), external.getPort());
        return sock;
    }
    
    // connect to the referenced sphere's internal interface
    public Socket connectInternal(SocketFactory sf) throws IOException {
        sock = sf.createSocket(internal.getGateway(), internal.getPort());
        return sock;
    }

    public void start() {
        shthread = new Thread(this);
        shthread.start();
    }
    
    public void run() {
        InputStream is = null;
        try {
            is = sock.getInputStream();
        } catch (IOException ie) {
            ie.printStackTrace();
        }
        
        Event event = null;
        while (!killed) {
            if (active) {
                if (Debug.on)
                    Debug.println("SphereHandle thread is running");
                try {
                    
                    if (ois == null || oos == null) {
                        oos = new ObjectOutputStream(sock.getOutputStream());
                        
                        oos.flush();
                        
                        sock.getOutputStream().flush();
                        
                        ois = new ObjectInputStream(is);
                        Debug.println("SphereHandle: init'ted oos/ois");
                    }
                } catch (IOException ioe) {
                    ioe.printStackTrace();
                }
            }
            
            while (active && !killed) {
                try {
                    // check for incoming events
//                    if (Debug.on)
//                        Debug
//                        .println("SphereHandle checking for incoming events from socket");
//                    
                    if (!killed) {// && is.available() > 0) {
                        try {                                
                            event = (Event) ois.readObject();
                        } catch (ClassNotFoundException cnfe) {
                            cnfe.printStackTrace();
                        } catch (EOFException eof) {
                            oos.close();
                            ois.close();
                            sock.close();
                        	this.setActive(false);
                        	this.justdisconnected = true;
                        	if(Debug.on) Debug.println("SphereHandle was just disconnected");
                            localrcvr.queueEvent(new MemberEvent(MemberEvent.UNREGISTER,this,0));
                            break;
                        } catch (SocketException se) {
                        	this.setActive(false);
                        	this.justdisconnected = true;
                        	if(Debug.on) Debug.println("SphereHandle was just disconnected");
                            localrcvr.queueEvent(new MemberEvent(MemberEvent.UNREGISTER,this,0));
                        }
                        
                        if (event != null) {
                            if (Debug.on)
                                Debug
                                .println("SphereHandle: received an event from remote sphere");
                            
                            if(event.getTypeVal() == EventType.EVENT && event.getSubTypeVal() == EventSubType.REGISTER) {
                            	//TODO: allow more general event registration
                            	eventInterest = new int[] {EventType.APPLICATION};
                            	supplementalInterest = (String []) event.getAttachment();
                            	localrcvr.queueEvent(new RegistryEvent(this));
                            } else {
                            localrcvr.queueEvent(event);
                            }
                        } else {
                            if (Debug.on)
                                Debug
                                .println("SphereHandle: received a null event?");
                        }
                    } // end of incoming event
                } catch (IOException ie) {
                    localrcvr.queueEvent(new MemberEvent(MemberEvent.UNREGISTER,this,0));
                    ie.printStackTrace();
                }     
                Thread.yield();
            } // end of active loop
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
             }
        }// running loop
    }
    
    public void join() {
    };
    
    public void leave() {
    }; // Leave this sphere
    
    public void reconnect() {
    };
    
    public void disconnect() {
    };
    
    public void getServices() {
    };
    
    public void requestService() {
    };
    
    // Equality currently defined as network equality
    // Update to use SphereID
    //
    public boolean equals(Object o) {
        if (o == null)
            return false;
        if (!(o instanceof SphereHandle))
            return false;
        return (this.sphereid.equals(((SphereHandle) o).sphereid));
    }
    
    public void touch() {
        external.touch();
    }
    
    /**
     * @return Returns the external network.
     */
    public Network getExternal() {
        return external;
    }
    
    /**
     * @param external
     *                  The network to set.
     */
    public void setExternal(Network external) {
        this.external = external;
    }
    
    /**
     * @return Returns the internal network.
     */
    public Network getInternal() {
        return internal;
    }
    
    /**
     * @param internal
     *                  The internal network to set.
     */
    public void setInternal(Network internal) {
        this.internal = internal;
    }
    
    public boolean isActive() {
        return active;
    }
    
    public void setActive(boolean active) {
        this.active = active;
        
    }
    
    public PriorityBlockingQueue<Event> getQueuedevents() {
        return queuedevents;
    }
    
    public void setQueuedevents(PriorityBlockingQueue<Event> queuedevents) {
        this.queuedevents = queuedevents;
    }

    public SphereID getSphereid() {
        return sphereid;
    }
}
