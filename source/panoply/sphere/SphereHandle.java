package panoply.sphere;

import panoply.network.*;
import panoply.utils.Statistics;
import panoply.utils.StatisticsException;
import panoply.utils.TimeWindowedList;
import panoply.utils.debug.Debug;

import java.io.*;

import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;
import java.net.*;
import javax.net.*;

import panoply.event.*;

public class SphereHandle extends EventReceiver implements Serializable, Runnable {
    /**
	 * 
	 */
	private static final long serialVersionUID = 4050763797301900084L;
	protected Network external;
    protected Network internal;
    protected SphereID sphereid; // we need a way to name the sphere
    protected transient Socket sock;
    protected transient PriorityBlockingQueue<Event> queuedevents;
    protected transient EventReceiver localrcvr; // our local point of contact 
    protected transient int [] eventInterest;
    
    protected transient String[] supplementalInterest;
    
    protected boolean killed = false;
    protected boolean unregistered = false;
    protected boolean active = false;
    Vector<SphereMembership> memberships = new Vector<SphereMembership>();
	
	
    transient public boolean justdisconnected = false;
    
    transient ObjectOutputStream oos = null;
    
    transient ObjectInputStream ois = null;
    
    public transient Thread shthread;
    transient Thread hbthread; //heartbeat thread
    transient protected HeartBeatMonitor hbmonitor; //monitor
    transient public long heartbeattime = 0;
    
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
                try {
					
                    oos.writeObject(event);
                    oos.flush();
					
                } catch (NotSerializableException nse) {
                    Debug.println("SphereHandle: tried to serialize a non-serializable object\n " + nse.getMessage());
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }
    
    public int[] getEventInterest() {
        return eventInterest;
    }
    
    public String[] getUserInterest() {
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
		int timeout = 3500; //KFE this should be configurable somewhere
		sock = sf.createSocket();
		sock.connect(new InetSocketAddress(external.getGateway(), external.getPort()), timeout); 
        return sock;
    }
    
    // connect to the referenced sphere's internal interface
    public Socket connectInternal(SocketFactory sf) throws IOException {
		//do we need a timeout here (ala connectExternal?)
        sock = sf.createSocket(internal.getGateway(), internal.getPort());
        return sock;
    }

    public void start() {
        if(sphereid !=null)
			shthread = new Thread(this,sphereid.readablename);
        else
			shthread = new Thread(this,"Unnamed SphereHandle");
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
                if(hbthread == null) {
                    hbmonitor = new HeartBeatMonitor(this);
                    hbthread = new Thread(hbmonitor);
                    heartbeattime = System.currentTimeMillis();
                    hbthread.start();
                }
               if (Debug.on)
                    Debug.println("SphereHandle " + sphereid.readablename + " thread is running");
                try {
                    
                    if (ois == null || oos == null) {
                        oos = new ObjectOutputStream(sock.getOutputStream());
                        
                        oos.flush();
                        
                        sock.getOutputStream().flush();
                        
                        ois = new ObjectInputStream(is);
                        if(Debug.on) Debug.println("SphereHandle " + sphereid.readablename + ": init'ted oos/ois");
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
                            oos.flush();
                            event = (Event) ois.readObject();
                        } catch (ClassNotFoundException cnfe) {
                            cnfe.printStackTrace();
                        } catch (EOFException eof) {
                            Debug.println("SphereHandle " + sphereid.readablename + " (" + ((EventReceiver) this) + ") in EOFException");
                            disconnect();
                            unregister();
                            break;
                        } catch (SocketException se) {
                            Debug.println("SphereHandle " + sphereid.readablename + " (" + ((EventReceiver) this) + ") in SocketException");
                            disconnect();
                            unregister();
                            break;
                        }
                        
                        if (event != null) {
                            heartbeattime = System.currentTimeMillis();
                            if(event.getType().val == EventType.HEARTBEAT)  {
                                hbmonitor.reportMeasurementWithLowerThreshold(HeartBeatMonitor.HEARTBEATINTERVAL);
                                continue;
                            }
                            event.producingobject = this;
                            if (Debug.on)
                                Debug
                                .println("SphereHandle " + sphereid.readablename + " (" + ((EventReceiver) this) +  ") received an event from remote sphere " + event.hashCode());
                            
                            if(event.getTypeVal() == EventType.EVENT && event.getSubTypeVal() == EventSubType.REGISTER) {
                            	
                                eventInterest = EventInterest.extractEventInterest((String [])event.getAttachment());
                                supplementalInterest = EventInterest.extractSuppInterest((String []) event.getAttachment());
                                localrcvr.queueEvent(new RegistryEvent(this));
                            } else {
                            localrcvr.queueEvent(event);
                            }
                        } else {
                            if (Debug.on)
                                Debug
                                .println("SphereHandle " + sphereid.readablename + " (" + ((EventReceiver) this) +  "): received a null event?");
                        }
                    } // end of incoming event
                } catch (IOException ie) {
                    disconnect();
                    unregister();
                    //localrcvr.queueEvent(new MemberEvent(MemberEvent.UNREGISTER,this,0));
                    //ie.printStackTrace();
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
        justdisconnected = true;
        try {
            oos.close();
        ois.close();
        sock.close();
        this.justdisconnected = true;
        if(Debug.on) Debug.println("SphereHandle " + sphereid.readablename + " was just disconnected");
        //localrcvr.queueEvent(new MemberEvent(MemberEvent.UNREGISTER,this,0));
        } catch (Exception e) {e.printStackTrace();}
        killed = true;
        hbmonitor.kill();
        setActive(false);
    }
    
    public void unregister() {
        
        if(!unregistered) {
            unregistered = true;
            //if(Debug.on) Debug.println("SphereHandle " +  sphereid.readablename + " unregistering...");
            localrcvr.queueEvent(new MemberEvent(MemberEvent.UNREGISTER,this,0));
            
        }
    }
    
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
        //if(Debug.on) Debug.println(this + " does " + ((this.sphereid.equals(((SphereHandle) o).sphereid)) ? "" : " not ") +" equal " + o); 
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

    public void setSphereid(SphereID sid) {
        this.sphereid = sid;
    }

	public Vector<SphereMembership> getMemberships() {
		return memberships;
	}

	public void addMembership(SphereMembership membership) {
		memberships.add(membership);
	}
	
}

class HeartBeatMonitor implements Runnable {
    SphereHandle handle;
    boolean killed = false;
    public static long HEARTBEATINTERVAL = 2500;
    public static long TIMEWINDOW = 60000; //one minute timing window for stats
    long lastmeasurement = 0;
    double FUDGEFACTOR = 4; 
    boolean timingout = false;
    Statistics stats = new Statistics(new TimeWindowedList(TIMEWINDOW));
    
    public HeartBeatMonitor(SphereHandle sh) {
        handle = sh;
        
    }
    public void run() {
        long currtime;
        while(!killed) {
                handle.queueEvent(new Event(new EventType(EventType.HEARTBEAT),new EventSubType(EventSubType.UPDATE)));
                try {
                Thread.sleep(HEARTBEATINTERVAL);
                } catch (InterruptedException ie) {
                  
            }
         currtime = System.currentTimeMillis();
         long hbtime = currtime-handle.heartbeattime;
         if(Debug.on && hbtime > HEARTBEATINTERVAL) Debug.println("HeartBeat: idle time is " + hbtime);
         try {
             if((hbtime > ((stats.average()+(FUDGEFACTOR*stats.stdev()))))) { 
                 //we've been disconnected
                 if(timingout && !killed) {
                     if(Debug.on) Debug.println("HeartBeat: disconnection has occured");
                     handle.disconnect();
                     handle.unregister();
                     kill();
                     }
                 else {
                         if(!killed) {
                         timingout = true;
                         if(Debug.on) Debug.println("HeartBeat: timing out.... (one more interval)");
                         }
                     }
             } else timingout = false;
         } catch (StatisticsException se) {
             //we may get a StatisticsException if we're using a time-windowed Stats object and we've emptied it.
             //because of a large timeout (such as a sleep event)
             if(hbtime>FUDGEFACTOR*HEARTBEATINTERVAL) {
                 handle.disconnect();
                 handle.unregister();
                 kill();
             }
         }
        }
    }
    public void kill() {
        this.killed = true;
    }
    
    public void reportMeasurement() {
        long newmeasurement = System.currentTimeMillis();
        if(lastmeasurement == 0) {
            lastmeasurement = newmeasurement;
            return;
        } else {
            stats.add(newmeasurement-lastmeasurement);
          
            lastmeasurement = newmeasurement;
        }
    }
    
    public void reportMeasurementWithLowerThreshold(long threshold) {
        long newmeasurement = System.currentTimeMillis();
        if(lastmeasurement == 0) {
            lastmeasurement = newmeasurement;
            return;
        } else {
            if( (newmeasurement-lastmeasurement) < threshold) return;
            stats.add(newmeasurement-lastmeasurement);
          
            lastmeasurement = newmeasurement;
        }
    }
}
