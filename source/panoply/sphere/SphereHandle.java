package panoply.sphere;

import panoply.network.*;
import panoply.utils.Statistics;
import panoply.utils.StatisticsException;
import panoply.utils.TimeWindowedList;
import panoply.utils.debug.Debug;

import java.io.*;

import java.util.Vector;
import java.util.concurrent.LinkedBlockingQueue;
import java.net.*;
import javax.net.*;

import panoply.event.*;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.CodeID;
import panoply.apps.analyzer.log.PanoplyLogger;

public class SphereHandle 	extends EventReceiver 
implements Serializable, Runnable {
	private static final long serialVersionUID = 4050763797301900084L;
	static String moduleName = "SphereHandle";
	protected Network external;
	protected Network internal;
	protected SphereID sphereid; // we need a way to name the sphere
	protected transient Socket sock;
	protected transient LinkedBlockingQueue<Event> queuedevents;
	// protected transient EventReceiver localrcvr; // the local point of contact, 
	//typically the EventProcessor
	protected transient int[] eventInterest;
	protected transient String[] supplementalInterest;
	protected boolean killed = false;
	protected boolean unregistered = false;
	protected boolean active = false;
	protected boolean running = false;
	protected boolean virtual = false;
	transient ObjectOutputStream oos = null;
	transient ObjectInputStream ois = null;
	public transient Thread shthread;
	transient Thread hbthread; // heartbeat thread
	transient protected HeartBeatMonitor hbmonitor = null; // monitor
	transient public long heartbeattime = 0;
	transient int value = 0;
	protected transient ConnectionCloser ccloser = null;
	Vector<SphereMembership> memberships = new Vector<SphereMembership>();
	transient Vector<SphereHandle> members = new Vector<SphereHandle>();
	
	public SphereHandle() {
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
		
	}
	public SphereHandle(SphereID sid) {
		queuedevents = new LinkedBlockingQueue();
		sphereid = sid;
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
	}
	
	public SphereHandle(Network netdesc) {
		external = netdesc;
		queuedevents = new LinkedBlockingQueue();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
	}
	
	public SphereHandle(SphereID sid, Socket sock, ObjectInputStream ois,
			ObjectOutputStream oos) {
		this.sock = sock;
		this.sphereid = sid;
		this.external = new Network(sid.ip.getHostAddress()+":"+sid.port);
		this.oos = oos;
		this.ois = ois;
		queuedevents = new LinkedBlockingQueue();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
		
	}
	
	/** Queue an outbound event for the sphere this
	 * handle represents.
	 * 
	 */
	public void queueEvent(Event event) {
		logEventQueued(event);		// logging trace for analyzer
		synchronized(queuedevents) {
			
	            queuedevents.offer(event); //add the incoming event into the queue
	            queuedevents.notifyAll(); //notify any waiting threads
	        }
	}
	
	public int[] getEventInterest() {
		return eventInterest;
	}
	
	public String[] getUserInterest() {
		return supplementalInterest;
	}
	
	public String getUserInterestStr() {
		StringBuffer buff = new StringBuffer();
		if(supplementalInterest == null) return "null";
		if(supplementalInterest.length>0)
			buff.append(supplementalInterest[0]);
		for(int i = 1;i<supplementalInterest.length;i++) {
			buff.append(", ");
			buff.append(supplementalInterest[i]);
			
		}
		return buff.toString();
	}
	
	public void setEventReceiver(EventReceiver er) {
		// this.localrcvr = er;
		super.setOutgoingEventHandler(er);
	}
	
	public void setObjectStreams(ObjectInputStream ois, ObjectOutputStream oos) {
		this.ois = ois;
		this.oos = oos;
	}
	
	
	
	/** Do we have any current queued events?
	 * 
	 * @return true if there are queued events, false otherwise
	 */
	
	boolean hasQueuedEvents() {
		return !queuedevents.isEmpty();
	}
	
	// connect to the referenced sphere's external interface
	public Socket connectExternal(SocketFactory sf) throws IOException {
		// NAM NGUYEN to create bug use timeout = 3500, other wise use timeout = 0
		int timeout = 3500; // KFE this should be configurable somewhere
		// int timeout = 0;		// NAM NGUYEN TIMEOUT
		if(external == null) return null;
		sock = sf.createSocket();
		sock.connect(new InetSocketAddress(external.getGateway(), external
				.getPort()), timeout);
		return sock;
	}
	
	// connect to the referenced sphere's internal interface
	public Socket connectInternal(SocketFactory sf) throws IOException {
		int timeout = 3500;
		if(internal == null) return null;
		// do we need a timeout here (ala connectExternal?)
		sock = sf.createSocket();
		//sock.setSoLinger(true,0);
		sock.connect(new InetSocketAddress(internal.getGateway(), internal.getPort()), timeout);
		return sock;
	}
	
	public void start() {
		if (sphereid != null)
			shthread = new Thread(this, sphereid.readablename);
		else
			shthread = new Thread(this, "Unnamed SphereHandle");
		shthread.start();
	}
	
	
	//TODO: add support for handling event queuing to the peerset in
	//virtual spheres
	public void run() {
		SphereHandleQueueService shqs = null;
		Event event = null;
		InputStream is = null;
		
		//if we have an active connection
		if(active) {
			try {
				is = sock.getInputStream();
			} catch (IOException ie) {
				ie.printStackTrace();
			}
		}
		
		while (!killed) {
			if (active) {
				if(SpherePrefs.getBooleanProperty("SphereHeartbeats",true)) {
					if (hbthread == null) {
						hbmonitor = new HeartBeatMonitor(this);		// this event is logged inside constructor
						hbthread = new Thread(hbmonitor,"HeartbeatMonitor for " + sphereid.readablename);
						heartbeattime = System.currentTimeMillis();
						hbthread.start();
					}
				}
				shqs = new SphereHandleQueueService(this,oos,queuedevents,hbmonitor);		// this event is logged inside constructor
				Thread shqsthread = new Thread(shqs,"SphereHandleQueueService for " + sphereid.readablename);
				shqsthread.start();

				if (Debug.on)
					Debug.println("SphereHandle",Debug.DETAIL,sphereid.readablename+" running.");
				try {
					//initialize object streams if necessary
					if (ois == null || oos == null) {
						oos = new ObjectOutputStream(sock.getOutputStream());
						if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
								oos,		// createdObject
								this, 		// creatorObject
								null		// unknown conditionEvent
								);
						oos.flush();
						sock.getOutputStream().flush();
						ois = new ObjectInputStream(is);
						if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
								ois,		// createdObject
								this, 		// creatorObject
								null		// unknown conditionEvent
								);
					}
				} catch (IOException ioe) {
					ioe.printStackTrace();
				}
			}
			if(ois!=null && oos!=null) running = true;
			while (active && !killed) {
				try {
					//look for incoming events
					if (!killed) {
						try {
							//oos.flush();
							event = (Event) ois.readObject();
						} catch (ClassNotFoundException cnfe) {
							cnfe.printStackTrace();
						} catch (EOFException eof) {
							Debug.println("SphereHandle",Debug.WARNING,
									sphereid.readablename + ":EOFException");
                            //eof.printStackTrace();
							
							disconnect();
							unregister();
							break;
						} catch (SocketException se) {
							Debug.println("SphereHandle",Debug.WARNING,
									sphereid.readablename +":SocketException");
                            //se.printStackTrace();
							disconnect();
							unregister();
							break;
						}
						
						if (event != null) {
							if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
									CodeID.P_SPHERE_HANDLE_RECV,		// protocolID
									event,		// analyzerEventInterface
									ois, 		// sender
									this, 		// receiver
									null		// conditionEvent
									);
							heartbeattime = System.currentTimeMillis();
							if (event.getType().val == EventType.HEARTBEAT) {
								//report heartbeat, ignoring heartbeats that
								//are below the threshold
								if(hbmonitor!=null)
									hbmonitor.reportMeasurementWithLowerThreshold();
								else if(event.getSubType().val != EventSubType.RESPONSE) { 
									//we're not running a heartbeat
									//and this isn't a response (it shouldn't be!)
									//so we need to respond
									queueEvent(new Event(new EventType(EventType.HEARTBEAT),
											new EventSubType(EventSubType.RESPONSE)));
								}
								continue;
							}
							event.producingobject = this;
							if (event.getTypeVal() == EventType.EVENT
									&& event.getSubTypeVal() == EventSubType.REGISTER) {
								eventInterest = 
									EventInterest.extractEventInterest((String[]) event.getAttachment());
								supplementalInterest = 
									EventInterest.extractSuppInterest((String[]) event.getAttachment());
								sendMyEvent(new RegistryEvent(this,event), event);
							} else {
								sendMyEvent(
										CodeID.P_SPHERE_HANDLE_SEND2,		// protocolID
										event, 			// event
										null, 			// conditionEvent
										null			// extraParams
										);
							}
						} else {
							if (Debug.on)
								Debug.println("SphereHandle",Debug.DETAIL,
										sphereid.readablename + 
										" received a null event?");
						}
					} // end of incoming event
				} catch (IOException ie) {
					disconnect();
					unregister();
				}
				Thread.yield();
			} // end of active loop
			while(virtual && !killed) {
				
				try {
					Thread.sleep(5000);
				} catch (InterruptedException e) {
				}	
			}
			try {
				Thread.sleep(5000);
			} catch (InterruptedException e) {
			}
		}// running loop
		if(shqs!=null) shqs.kill();
	}
	
	public void disconnect() {
		
		setActive(false);
		try {
			
			if(ccloser==null) { //only create one per sphere handle
				ccloser = new ConnectionCloser(oos,ois,sock);
				
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
						ccloser,		// createdObject
						this, 			// creatorObject
						null			// conditionEvent
						);
				
				new Thread(ccloser,"ConnectionCloser").start();
			}
			//if(sock!=null ) sock.close();
			if (Debug.on)
				Debug.println("SphereHandle",Debug.WARNING,sphereid.readablename
						+ " was just disconnected");
		} catch (Exception e) {
			e.printStackTrace();
		}
		running = false;
		killed = true;
		
		if(hbmonitor!=null) hbmonitor.kill();
	
	}
	
	public void unregister() {
		if(Debug.on) Debug.println(moduleName,Debug.INFO,"unregistering " + toString());
		if (!unregistered) {
			unregistered = true;
			if(super.getOutgoingEventHandler()!=null) sendMyEvent(new MemberEvent(MemberEvent.UNREGISTER, this,0));
		}
	}
	
	public boolean equals(Object o) {
		
		if (o == null)
			return false;
		if (!(o instanceof SphereHandle))
			return false;
		SphereHandle other = (SphereHandle) o;
		if(this.sphereid!=null && other.sphereid!=null)
			return (this.sphereid.equals(other.sphereid));
		else if(this.external!=null && other.external!=null)
			return(this.external.networkEquals(other.external));
		else {
			if(Debug.on) Debug.println(moduleName,Debug.WARNING,"Cannot determine equality of SphereHandles");
			return false;
		}
	}
	
	public void associate(SphereHandle sh) {
		if(Debug.on) Debug.println("SphereHandle",Debug.INFO,sh + " is associated with " + this);
		members.add(sh);
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectAssociated(
				null,		// protocolID
				this,		// sourceObject
				sh, 		// destObject
				null		// unknown conditionEvent
				);
		
		if(shthread == null) {
			killed = false;
			virtual = true;
			
			this.start();
		}
	}
	
	public void dissociate(SphereHandle sh) {
		if(!members.contains(sh)) return;
		if(Debug.on) Debug.println("SphereHandle",Debug.INFO,sh + " is dissociated with " + this);
		while(members.contains(sh))
			members.remove(sh);
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectUnassociated(
				null,		// protocolID
				this,		// sourceObject
				sh, 		// destObject
				null		// unknown conditionEvent
				);
	}
	
	
	public void touch() {
		if(external !=null)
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
	 * The network to set.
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
	 * The internal network to set.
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
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectAssociated(
				null,		// protocolID
				this,		// sourceObject
				membership, // destObject
				null		// unknown conditionEvent
				);
	}
	
	public int getValue() {
		return value;
	}
	
	public int incrementValue() {
		value++;
		return value;
	}
	
	public int decrementValue() {
		value--;
		return value;
	}
	
	public String toString() {
		if (sphereid==null) return null;
		return sphereid.toString() + " (" + value + ")";
	}
	
	@Override
	public int getType() {
		 
		return sphereid.getSphereType();
		
	}
}

class ConnectionCloser extends DefaultStatelessAnalyzerObject implements Runnable, Serializable {
	ObjectOutputStream oos;
	ObjectInputStream ois;
	Socket sock;
	
	public ConnectionCloser(ObjectOutputStream oos, ObjectInputStream ois, Socket sock) {
		this.oos = oos;
		this.ois = ois;
		this.sock = sock;
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
	}
	public void run() {
		try {
			sock.setSoTimeout(500);
			oos.flush();
			if(ois!=null)
				ois.close();
			
		} catch(SocketException se) { System.out.println("CLOSED socket " + sock); }
		catch (IOException ie) { ie.printStackTrace(); }
		try {
			
			if(oos!=null)
				oos.close();
			
		} catch (IOException ie) { ie.printStackTrace(); }
		try {
			if(sock!=null) 
				sock.close();
		} catch (IOException ie) { ie.printStackTrace(); }
	}
	
}

class HeartBeatMonitor extends DefaultStatelessAnalyzerObject implements Runnable {
	SphereHandle handle;
	
	boolean killed = false;
	
	public static long HEARTBEATINTERVAL = 2500;
	
	public static long TIMEWINDOW = 60000; // one minute timing window for
	// stats
	
	long lastmeasurement = 0;
	
	double FUDGEFACTOR = 4;
	
	boolean timingout = false;
	
	Statistics stats = new Statistics(new TimeWindowedList(TIMEWINDOW));
	
	public HeartBeatMonitor(SphereHandle sh) {
		handle = sh;

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				sh, 		// creatorObject
				null		// unknown conditionEvent
				);  
	}
	
	public void run() {
		long currtime;
		while (!killed) {
			handle.queueEvent(new Event(new EventType(EventType.HEARTBEAT),
					new EventSubType(EventSubType.UPDATE)));
			try {
				Thread.sleep(HEARTBEATINTERVAL);
			} catch (InterruptedException ie) { }
			currtime = System.currentTimeMillis();
			long hbtime = currtime - handle.heartbeattime;
			if(killed) return;
			if (Debug.on && hbtime > HEARTBEATINTERVAL)
				Debug.println("HeartBeat",Debug.INFO,handle.toString() + " idle time is " + hbtime);
			try {
				if ((hbtime > ((stats.average() + Math.max(FUDGEFACTOR * stats.stdev(),5000))))) {
					// we've been disconnected
					if (timingout && !killed) {
						if (Debug.on)
							Debug
							.println("HeartBeat",Debug.WARNING,handle.toString() +" disconnection has occured");
						if (Debug.on)
							Debug
							.println("HeartBeat",Debug.WARNING,"Avg HB: " + stats.average() + ", fudging: " + FUDGEFACTOR*stats.stdev() + " or 5000");
						System.out.println("SHHB : Disconnecting handle");
						handle.disconnect();
						System.out.println("SHHB : Unregistering handle");
						handle.unregister();
						System.out.println("SHHB : Killing handle");
						kill();
						System.out.println("SHHB : Killed handle");
						return;
					} else {
						if (!killed) {
							timingout = true;
							if (Debug.on)
								Debug
								.println("HeartBeat",Debug.INFO, handle.toString() + " timing out.... (one more interval)");
							if (Debug.on)
								Debug
							.println("HeartBeat",Debug.WARNING,"Avg HB: " + stats.average() + ", fudging: " + FUDGEFACTOR*stats.stdev() + " or 5000");
						}
					}
				} else
					timingout = false;
			} catch (StatisticsException se) {
				// we may get a StatisticsException if we're using a
				// time-windowed Stats object and we've emptied it.
				// because of a large timeout (such as a sleep event)
				if (!killed && (hbtime > FUDGEFACTOR * HEARTBEATINTERVAL)) {
					handle.disconnect();
					handle.unregister();
					kill();
				}
			}
		}
	}
	
	void update() {
		handle.heartbeattime = System.currentTimeMillis();
	}
	
	public void kill() {
		if(Debug.on) Debug.println("HeartBeat",Debug.INFO,"Monitor killed");
		this.killed = true;
	}
	
	public void reportMeasurement() {
		long newmeasurement = System.currentTimeMillis();
		if (lastmeasurement == 0) {
			lastmeasurement = newmeasurement;
			return;
		} else {
			stats.add(newmeasurement - lastmeasurement);
			
			lastmeasurement = newmeasurement;
		}
	}
	
	public void reportMeasurementWithLowerThreshold() {
		long threshold = HEARTBEATINTERVAL;
		long newmeasurement = System.currentTimeMillis();
		if (lastmeasurement == 0) {
			lastmeasurement = newmeasurement;
			return;
		} else {
			if ((newmeasurement - lastmeasurement) < threshold)
				return;
			stats.add(newmeasurement - lastmeasurement);
			
			lastmeasurement = newmeasurement;
		}
	}
}

class SphereHandleQueueService extends DefaultStatelessAnalyzerObject implements Runnable {
	ObjectOutputStream oos;
	SphereHandle sh;
	LinkedBlockingQueue eventQueue;
	Event event;
	boolean killed;
	HeartBeatMonitor hb;
	
	public SphereHandleQueueService(SphereHandle sh, ObjectOutputStream oos, 
			LinkedBlockingQueue eventQueue,HeartBeatMonitor hb) {
		this.oos = oos;
		this.sh = sh;
		this.eventQueue = eventQueue;
		this.hb = hb;
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				sh, 		// creatorObject
				null		// unknown conditionEvent
				);  
	}
	
	public void kill() {
		killed = true;
	}
	
	public void run() {
		while(true && !killed) {
		synchronized(eventQueue) {
            if(Debug.on) Debug.println("SphereHandleQueueService",Debug.DETAIL,
					"Polling queue");
			event = (Event) eventQueue.poll();
        }
			
        if(event == null) {
            synchronized(eventQueue) {
				try {
					eventQueue.wait(5000);
                } catch (InterruptedException e) {
                 continue;
                } 
            }
            continue; 
        }
        else {
			if(Debug.on) Debug.println("SphereHandleQueueService",Debug.DETAIL, "Sending event");
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
					CodeID.P_SPHERE_HANDLE_PROCESSING, 
					event, 	// analyzerEventInterface
					this	// processor
					);
			if (sh.active && oos != null) {
				try {
					
						
					//
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
							CodeID.P_SPHERE_HANDLE_SEND,		// protocolID
							event,		// analyzerEventInterface
							this,		// sender
							oos, 		// receiver
							null		// unknown conditionEvent
							);
					
					oos.writeObject(event);
					oos.flush();
					oos.reset();
					if(Debug.on) Debug.println("SphereHandleQueueService",Debug.DETAIL,"Event sent: " + event.toString());
					if(hb!=null) hb.update(); //succesfully sent an event, as good as a heartbeat
				} catch (NotSerializableException nse) {
					Debug.println("SphereHandle",Debug.WARNING,
							" tried to serialize a non-serializable object\n "
							+ nse.getMessage());
				} catch (IOException e) {
					e.printStackTrace();
				}
			} else {
				if(Debug.on) Debug.println("SphereHandleQueueService",Debug.DETAIL,
				"Event not sent--tossed");
				//eventQueue.offer(event);
				//TODO: trigger later delivery
			}
		}
	}
	}
	
}
