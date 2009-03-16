/*
 * Created on Feb 9, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.io.*;
import java.net.*;
import javax.net.ssl.*;
import java.security.*;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Set;
import java.util.Vector;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;
import panoply.security.*;
import panoply.utils.Measurements;
import panoply.utils.debug.Debug;
import panoply.network.*;
import panoply.event.*;
import panoply.policy.*;

import analyzer.*;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.CodeID;

/**
 * RelationManager
 * 
 * The RelationManager holds handles to the local sphere's parents and children.
 * 
 * @author kfe
 * 
 * 
 */
public class RelationManager extends EventReceiver implements Runnable {
	static final String moduleName = "RelationManager";
	SphereManager sm;
	MembershipManager membermgr;
	KeyManager keymgrs[] = new KeyManager[1];
	TrustManager trustmgrs[] = new TrustManager[1];
	char[] password = null;
	KeyStore ks;
	PanoplyX509KeyManager pkm = null;
	PanoplyX509TrustManager ptm = null;
	SecureRandom sr = new SecureRandom();
	SSLSocketFactory sf;
	SSLContext sslctx;
	LinkedBlockingQueue eventQueue;
    Hashtable<SphereID,ConnectThread> sphereNegThreads;
	protected Vector<EventReceiver> parents;
	protected Vector<EventReceiver> children;
	protected Vector<EventReceiver> siblings;
	protected Vector<SphereHandle> relations;
	static int PARENT = 0;
	static int CHILD = 1;
	static int SIBLING = 2;
	Thread rmthread;
	
	/* (non-Javadoc)
	 * @see panoply.event.EventReceiver#getEventReceiverProtocolID()
	 */
	public String getEventReceiverProtocolID(){
		return null;
	}
	
	
	public RelationManager(SphereManager sm) {
		this.sm = sm;
		super.setOutgoingEventHandler(sm);
		this.password = sm.password;
		try {
			initializeSSLClient();
		} catch (IOException e) {
			e.printStackTrace();
		}
		// create event queue
		eventQueue = new LinkedBlockingQueue();
        sphereNegThreads = new Hashtable<SphereID,ConnectThread>();
		// create negotiation event queue
		sendMyEvent(new RegistryEvent(this));
		parents = new Vector(10);
		children = new Vector(10);
		siblings = new Vector(10);
		rmthread = new Thread(this, "RelationManager");
		rmthread.start();
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				CodeID.P_REL_MANAGER_CREATE,
				this,		// createdObject
				sm, 		// creatorObject
				sm,			// unknown conditionEvent
				null		// no param
				);
	}
	
	public SphereHandle[][] relations() {
		SphereHandle[][] relations = new SphereHandle[3][];
		relations[0] = new SphereHandle[parents.size()];
		relations[1] = new SphereHandle[children.size()];
		relations[2] = new SphereHandle[siblings.size()];
		synchronized (parents) {
			// pack up our relations
			for (int c = 0; c < parents.size(); c++) {
				relations[0][c] = (SphereHandle) parents.elementAt(c);
			}
		}
		synchronized (children) {
			for (int c = 0; c < children.size(); c++) {
				relations[1][c] = (SphereHandle) children.elementAt(c);
			}
		}
		synchronized (siblings) {
			for (int c = 0; c < siblings.size(); c++) {
				relations[2][c] = (SphereHandle) siblings.elementAt(c);
			}
		}
		return relations;
	}
    
    public boolean isRelation(SphereID spid)
    {
        SphereID sid = null;
        synchronized (parents) {
            // pack up our relations
            for (int c = 0; c < parents.size(); c++) {
                sid = ((SphereHandle) parents.elementAt(c)).sphereid;
                if(sid.equals(spid))
                    return true;
            }
        }
        synchronized (children) {
            for (int c = 0; c < children.size(); c++) {
                sid = ((SphereHandle) children.elementAt(c)).sphereid;
                if(sid.equals(spid))
                    return true;
            }
        }
        synchronized (siblings) {
            for (int c = 0; c < siblings.size(); c++) {
                sid = ((SphereHandle) siblings.elementAt(c)).sphereid;
                if(sid.equals(spid))
                    return true;
            }
        }
        return false;
    }
	
	boolean negotiate(ConnectThread ct, LinkedBlockingQueue<Event> negEventQueue, Event ob, ObjectInputStream ois, ObjectOutputStream oos)
	throws Exception {
        boolean interruptFlag = false;
		if (ob.getType().val == EventType.POLICY) {
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
					null,				// protocolID
					ob,					// analyzerEventInterface
					this, 				// forwarder
					sm.policymanager, 	// receiver
					null				// unknown conditionEvent
					);
	        ct.queueReadyForNegotiation = false;
			sm.policymanager.queueEvent(ob);
			if (((PolicyEvent) ob).coreMessage().getType() != NegotiationMessageType.TERMINATE) {
				// Negotiation loop
				Event evt;
				while (true) {
					
					evt = negEventQueue.poll();
					if (evt == null) {
                        if(interruptFlag)   // Timeout
                            break;
                        // nothing in the queue
						try {
							//Thread.sleep(1000); // yield to other threads
                            EventTimer et = null;
                            if(Sphere.SOCKET_TIMEOUT > 0)
                            {
                                et = new EventTimer(Constants.NEGLOCALTIMEOUT,negEventQueue,null);
                                et.start();
                            }
                            synchronized(negEventQueue)
                            {
                                if(negEventQueue.peek() == null)
                                {
                                    ct.queueReadyForNegotiation = true;
                                    negEventQueue.wait();
                                }
                                if(Sphere.SOCKET_TIMEOUT > 0)
                                {
                                    et.interrupt();
                                    interruptFlag = true;
                                }
                            }
						} catch (InterruptedException e) {}
						continue;
					} else {
                        interruptFlag = false;
						if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(evt, this);
						if (evt.getType().val == EventType.POLICY) {
							PolicyEvent pevt = (PolicyEvent) evt;
							if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
									null,		// protocolID
									pevt,		// analyzerEventInterface
									this, 		// forwarder
									oos, 		// receiver
									ob			// conditionEvent
									);
							try{
                                oos.writeObject(pevt);
    							oos.flush();
    							if (pevt.coreMessage().getType() == NegotiationMessageType.TERMINATE)
    								break;
    							Event obj = (Event) ois.readObject();
    							if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
    									null,		// protocolID
    									obj,		// analyzerEventInterface
    									ois, 		// sender
    									this, 		// receiver
    									pevt		// conditionEvent
    									);
    							if (obj instanceof PolicyEvent) {
    								if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
    										null,				// protocolID
    										obj,				// analyzerEventInterface
    										this, 				// forwarder
    										sm.policymanager,	// receiver
    										pevt				// conditionEvent
    										);
    								sm.policymanager.queueEvent(obj);
    								if (((PolicyEvent) obj).coreMessage().getType() == NegotiationMessageType.TERMINATE)
    									break;
    							    }
                                    else if(obj instanceof JoinEvent)
                                        return false;
                                } catch (SocketTimeoutException ste) {
                                    if(Debug.on)
                                        Debug.println(moduleName,Debug.WARNING,"Join/Negotiation socket timeout");
                                    NegotiationMessage nm = ((PolicyEvent) ob).coreMessage();
                                    NegotiationMessage nmesg = new NegotiationMessage(nm.getSrc(), nm.getDst(),
                                            NegotiationMessageType.TERMINATE);
                                    nmesg.timestamp = nm.timestamp;
                                    PolicyEvent pe = new PolicyEvent(nmesg);
                                    pe.eventproducer = ob.eventproducer;
                                    pe.sourcesphere = ob.sourcesphere;
                                    if (PanoplyLogger.on)
                                    	PanoplyLogger.logPanoplyEventSending(
                                    			pe,					// analyzerEventInterface
                                    			this, 				// sender
                                    			sm.policymanager, 	// receiver
                                    			evt					// conditionEvent
                                    			);
                                    sm.policymanager.queueEvent(pe);
                                    return false;
                                }
						}
					}
				}
			}
            if(interruptFlag)
            {
                if(Debug.on)
                    Debug.println(moduleName,Debug.WARNING,"Join/Negotiation local timeout");
                NegotiationMessage nm = ((PolicyEvent) ob).coreMessage();
                NegotiationMessage tnm = new NegotiationMessage(nm.getDst(),nm.getSrc(),
                        NegotiationMessageType.TERMINATE);
                tnm.timestamp = nm.timestamp;
                oos.writeObject(new PolicyEvent(tnm));
                oos.flush();
            }
		}
		return !interruptFlag;
	}
	
	// once we are approved as a candidate
	// connect to external SphereManager
	void initializeSSLClient() throws IOException {
		FileInputStream fis = null;
		try {
			sslctx = SSLContext.getInstance("TLS");
			if(Sphere.getProps().usesJessie)
				ks = KeyStore.getInstance("PKCS12");
			else
				ks = KeyStore.getInstance(KeyStore.getDefaultType());
			try {
				try {
					fis = new FileInputStream("PanoplyKeyStore");
					ks.load(fis, password);
				} catch (FileNotFoundException fnfe) {
					try {
						ks.load(null, null);
					} catch (IOException ie) {
						ie.printStackTrace();
					}
				}
			} catch (java.security.cert.CertificateException ce) {
				ce.printStackTrace();
			} finally {
				if (fis != null)
					fis.close();
			}
			sr.nextInt(); // get a SecureRandom int
			ptm = new PanoplyX509TrustManager(ks); // create
			// panoply
			// trust
			// manager
			trustmgrs[0] = (TrustManager) ptm;
			pkm = new PanoplyX509KeyManager(ks, password); // create PKM
			keymgrs[0] = (KeyManager) pkm;
		} catch (NoSuchAlgorithmException NSAE) {
			if (Debug.on)
				Debug.println(moduleName, Debug.WARNING,
				"SSLContext cannot find JSSE protocols!");
			NSAE.printStackTrace();
		} catch (KeyStoreException kse) {
			kse.printStackTrace();
		} catch (UnrecoverableKeyException uke) {
			uke.printStackTrace();
		}
		try { // initialize SSL with key and trust managers, and secure random
			// int
			sslctx.init(keymgrs, trustmgrs, sr);
		} catch (KeyManagementException kme) {
			kme.printStackTrace();
		}
		if (Debug.on)
			Debug.println(moduleName, Debug.INFO, "SSLContext initialized!");
		sm.sslctx = sslctx; // store the SSLContext so other components can
		// access it
		String aliases[] = pkm.getServerAliases("RSA", null);
		if (aliases == null) {
			if (Debug.on)
				Debug.println(moduleName, Debug.INFO, "ClientAliases are null.");
			// CertCreator cc = new CertCreator(ks, "clientsphere", password);
			ptm.reloadKeyStore();
			pkm.reloadKeyStore();
			aliases = pkm.getServerAliases("RSA", null);
			// FileOutputStream fos = new FileOutputStream("PanoplyKeyStore");
			// try {
			// ks.store(fos, password);
			// } catch (Exception e) {
			// e.printStackTrace();
			// }
			// fos.close();
		}
		if (Debug.on)
			Debug.println(moduleName, Debug.INFO, "Found cert " + aliases[0]);
		sf = sslctx.getSocketFactory();
	}
	
	
	// Runnable interface
	public void run() {
		this.membermgr = sm.membershipmanager;
		Event evt;
		while (true) {
			evt = (Event) eventQueue.poll();
			if (evt == null) { // nothing in the queue
				try {
					synchronized (eventQueue) {
                        if(eventQueue.peek() == null)
                            eventQueue.wait(); // yield to other threads
					}
				} catch (InterruptedException e) {
				}
				continue;
			} else { // begin handing DOORMAN events
				if (evt.getTypeVal() == EventType.DOORMAN) {
					if (evt instanceof CandidateEvent) {
						if (evt.getSubTypeVal() == EventSubType.OUT) { // outgoing
							// connection
							// formed
							if (Debug.on)
								Debug.println(
										moduleName,
										Debug.MOREINFO,
										"RelationManager: "
										+ " Got outgoing candidacy event");
							SphereHandle handle = (SphereHandle) evt.attachment;
							ConnectThread connthread;
							SphereHandle target = findHandle(handle);
							//if(target!=null) {
							//	System.out.println("Can merge " + handle + " with " + target);
							//	target.addIncomingLeader(handle);
							//} else {
							connthread = new ConnectThread(handle,this);
							if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
									CodeID.P_CONNECT_THREAD_CREATE,
									connthread, this, evt, null);
							((new Thread(connthread,"ConnectThread -- " + handle.getInternal().getGateway().getHostAddress()))).start();
							//}
							continue;
						}
					}
					continue;
				} // end of DOORMAN events
				else if (evt.getTypeVal() == EventType.MEMBERSHIP) {
					if (evt.getSubTypeVal() == EventSubType.REGISTER) {
						if (evt instanceof MemberEvent) {
							MemberEvent me = (MemberEvent) evt;
							if (me.relationship == MemberEvent.PARENT) {
								if (Debug.on)
									Debug.println(moduleName, Debug.MOREINFO,
									"RelationManager: Submitting events to parent");
								SphereHandle newParent = (SphereHandle) me.attachment;
								String[] keys = sm.extractSphereInterest(newParent);
								/*
								 * if (Debug.on) { for (int i = 0; i <
								 * keys.length; i++) {
								 * Debug.println("RelationManager: AppInterest
								 * in " + keys[i]); } }
								 */
								EventInterest neweventinterest = new EventInterest(keys); 
								if (PanoplyLogger.on)
									PanoplyLogger.logPanoplyEventSending(
											neweventinterest,		//	analyzerEventInterface
											this, 					// sender
											newParent,				// receiver
											evt						// conditionEvent
											);
								newParent.queueEvent(neweventinterest);
								continue;
							}
							if (me.relationship == MemberEvent.CHILD) {
								if (Debug.on)
									Debug.println(
											moduleName,
											Debug.INFO,
											"RelationManager: added child "
											+ ((SphereHandle) me.attachment).sphereid);
								SphereHandle childsh = (SphereHandle) me.getAttachment();
								
								//Does this child belong to one of our virtual relations?
								//if so, associate it with the virtual handle
								
								childsh.setEventReceiver(sm);
								childsh.setActive(true);
								childsh.start();
								synchronized (children) {
									if (children.contains((EventReceiver) childsh))
										children.remove((EventReceiver) childsh);
									children.add((EventReceiver) childsh);
								}
								String[] keys = sm.extractSphereInterest(childsh);
								/*
								 * if (Debug.on) { for (int i = 0; i <
								 * keys.length; i++) {
								 * Debug.println("RelationManager: AppInterest
								 * in " + keys[i]); } }
								 */
								EventInterest neweventinterest = new EventInterest(keys); 
								if (PanoplyLogger.on)
									PanoplyLogger.logPanoplyEventSending(
											neweventinterest,		//	analyzerEventInterface
											this, 					// sender
											childsh,				// receiver
											evt						// conditionEvent
											);
								childsh.queueEvent(neweventinterest);
								// submit event registrations to child
								continue;
							} // got a new child
						} // member event
					} // register event
					else if (evt.getSubTypeVal() == EventSubType.UNREGISTER) {
						SphereHandle sh = (SphereHandle) evt.attachment;
						
						for(int i = 0; i<sh.memberships.size();i++) {
							synchronized(sh.memberships.elementAt(i)) {
								sh.memberships.elementAt(i).removeContact(sh);
							}
						}
						synchronized (children) {
							for (int i = children.indexOf(sh, 0); i >= 0; i = children.indexOf(
									sh, i)) {
								/*while(children.contains(sh))
								 children.remove(sh) */
								if (!((SphereHandle) children.elementAt(i)).isActive())
									children.remove((EventReceiver) sh);
								else
									i++;
							}
						}
						synchronized (parents) {
							for (int i = parents.indexOf(sh, 0); i >= 0; i = parents.indexOf(
									sh, i)) {
								if (!((SphereHandle) parents.elementAt(i)).isActive())
									parents.remove((EventReceiver) sh);
								else
									i++;
							}
						}
						synchronized (siblings) {
							for (int i = siblings.indexOf(sh, 0); i >= 0; i = siblings.indexOf(
									sh, i)) {
								if (!((SphereHandle) siblings.elementAt(i)).isActive())
									siblings.remove((EventReceiver) sh);
								else {
									System.out.println("Sibling " + sh
											+ " is still active!");
									i++;
								}
							}
						}
						sendMyEvent(new Event(new EventType(EventType.EVENT),
								new EventSubType(EventSubType.UPDATE)));
						continue;
					} else if (evt.getSubTypeVal() == EventSubType.REQUEST) {
						// we've got a membership request
						if (evt.getPath().size() > 1)
							evt.resetVisit(); // more than 1 hop, reset the
						// last hop so we route properly
						MembershipQueryResponse mqr = new MembershipQueryResponse(relations());
						// ANALYZER
						if (PanoplyLogger.on)
							PanoplyLogger.logPanoplyObjectCreated(
									CodeID.P_REL_MANAGER_MEMBERSHIP_RESPONSE,
									mqr,		// createdObject
									this, 		// creatorObject
									evt,		// conditionEvent
									null		// no param
									);
						DirectedEvent de = new DirectedEvent(evt, mqr);
						sendMyEvent(de);
						continue;
					} // membership request 
					else if(evt.getSubTypeVal() == EventSubType.STOP) {
						System.out.println("Disconnecting " + (String) evt.attachment);
						disconnectHandle((String) evt.attachment); 
					}
				}// membership event
				else if (evt.getTypeVal() == EventType.DIRECTED) {
					DirectedEvent de = (DirectedEvent) evt;
					// reverse source routing by explicit path
					if (Debug.on) {
						de.dumpPath();
						de.dumpAddress();
						Debug.println("DirectedEvent",Debug.INFO,"Attachment is " + de.attachment +","+ ((Event) de.attachment).getUserType());
						
					}
//					TODO: remove this
					
					//TODO debugging - remove later
					/*					Event event = (Event) de.getAttachment();
					 if(event.getUserType()!=null && event.getUserType().equals("MediaDelivery") && event.getSubTypeVal()==EventSubType.RESPONSE) {
					 Vector v = (Vector) event.attachment;
					 System.out.println("MediaDelivery contents: "  + v);
					 }*/
					
					if (de.hasNextSphere()) {
						if(Debug.on) Debug.println(moduleName,Debug.INFO,"DE path has next sphere");
						SphereID next = de.getNextSphere();
						while (de.hasNextSphere() && sm.sid.equals(next)) {
							
							next = de.getNextSphere();
						}
						if (sm.sid.equals(next)) {
							de.resetVisit();// sm.sid);
							if (!de.hasNextSphere()) {
								forwardEvent(de.extractEvent());
							} else
								forwardEvent(de);
							continue;
						}
						Enumeration handles;
						synchronized (parents) {
							handles = parents.elements();
							while (handles.hasMoreElements()) {
								SphereHandle shandle = (SphereHandle) handles.nextElement();
								if (shandle.sphereid.equals(next)) {
									if (PanoplyLogger.on)
										PanoplyLogger.logPanoplyEventForwarding(
												null,		// protocolID
												evt,		// analyzerEventInterface
												this, 		// forwarder
												shandle,	// receiver
												null		// condition
												);
									shandle.queueEvent(evt);
									continue;
								}
							}
						}
						synchronized (children) {
							handles = children.elements();
							while (handles.hasMoreElements()) {
								SphereHandle shandle = (SphereHandle) handles.nextElement();
								if (shandle.sphereid.equals(next)) {
									if (PanoplyLogger.on)
										PanoplyLogger.logPanoplyEventForwarding(
												null,		// protocolID
												evt,		// analyzerEventInterface
												this, 		// forwarder
												shandle,	// receiver
												null		// condition
												);
									shandle.queueEvent(evt);
									continue;
								}
							}
						}
					} else {
						//the event is mine
						if(Debug.on) Debug.println(moduleName,Debug.DETAIL,"Can't find a recipient for DE, resubmitting locally.");
                        de.resetVisit();
						de.dumpPath();
						forwardEvent(de.extractEvent(), de);
						continue;
					}
					continue;
				} // DIRECTED event
				else
					forwardEvent(evt);
			}
		}
	}
	
	/**
	 * hasActiveConnection
	 */
	public boolean hasActiveConnection() {
		Enumeration<EventReceiver> elems;
		synchronized (parents) {
			elems = parents.elements();
			while (elems.hasMoreElements()) {
				SphereHandle sh = (SphereHandle) elems.nextElement();
				if(sh.active && !sh.virtual) return true;
			}
		}
		synchronized (parents) {
			elems = children.elements();
			while (elems.hasMoreElements()) {
				SphereHandle sh = (SphereHandle) elems.nextElement();
				if(sh.active && !sh.virtual) return true;
			}
		}
		return false;
	}
	
	
	/**
	 * isConnected
	 * 
	 * Test if we have a connection to the specified sphere.
	 * 
	 * @param sid SphereID to test
	 * @return true if we have a connection, false otherwise
	 */
	public boolean isConnected(SphereID sid) {
		Enumeration<EventReceiver> elems;
		synchronized (parents) {
			elems = parents.elements();
			while (elems.hasMoreElements()) {
				SphereHandle sh = (SphereHandle) elems.nextElement();
				if(sh.sphereid==sid) return true;
			}
		}
		synchronized (parents) {
			elems = children.elements();
			while (elems.hasMoreElements()) {
				SphereHandle sh = (SphereHandle) elems.nextElement();
				if(sh.sphereid==sid) return true;
			}
		}
		return false;
	}
	
	/**
	 * 
	 */
	public boolean hasActiveHandle(Network net) {
		Enumeration elems;
		synchronized (parents) {
			elems = parents.elements();
			while (elems.hasMoreElements()) {
				SphereHandle sh = (SphereHandle) elems.nextElement();
				
				if (sh.getExternal() == null)
					continue;
				if (   sh.getExternal().equals(net)
						|| sh.getInternal().equals(net)) {
					if (Debug.on) {
						Debug.println("RelationManager", Debug.INFO, "----");
						Debug.println("RelationManager", Debug.INFO,
								net.gwString() + " is matched by one of:");
						Debug.println("RelationManager", Debug.INFO,
								sh.getSphereid() + " is active: "
								+ sh.isActive());
						Debug.println("RelationManager", Debug.INFO,
								sh.getExternal().gwString());
						Debug.println("RelationManager", Debug.INFO,
								sh.getInternal().gwString() + "\n----");
					} 
					return true;
				} else {
					if(Debug.on) Debug.println("RelationManager",Debug.INFO,
							net.gwString() + " does not equal " + sh.getExternal().gwString());
					
					
				}
			}
		}
		// TODO: Fix Children active handle checks
		//What's wrong with them?
		//Exception in thread "Thread-8" java.lang.AssertionError
		//at panoply.sphere.RelationManager.hasActiveHandle(RelationManager.java:454)
		//at panoply.sphere.MembershipManager.run(MembershipManager.java:249)
		//at java.lang.Thread.run(Thread.java:595)
		/*
		 synchronized (children) { elems = children.elements();
		 
		 while (elems.hasMoreElements()) { SphereHandle sh = (SphereHandle)
		 elems.nextElement(); assert(sh.getExternal()!=null);
		 assert(sh.getInternal()!=null); if (sh.getExternal().equals(net) ||
		 sh.getInternal().equals(net)) { if(Debug.on) { Debug.print("----");
		 Debug.print(net.gwString() + " is matched by one of:");
		 Debug.print(sh.getSphereid() + " is active: " + sh.isActive());
		 Debug.print(sh.getExternal().gwString());
		 Debug.print(sh.getInternal().gwString() + "\n----"); } return true; } } }
		 */
		return false;
	}
	
	// EventReceiver interface
	public void queueEvent(Event evt) {
		logEventQueued(evt);		// logging trace for analyzer
		synchronized (eventQueue) {
			eventQueue.offer(evt);
			eventQueue.notifyAll();
		}
	}
	
	public int[] getEventInterest() {
		return new int[] { EventType.DOORMAN, EventType.MEMBERSHIP,
				EventType.DIRECTED };
	}
	
	public String[] getUserInterest() {
		return null;
	}
	
	public Vector getChildren() {
		return children;
	}
	
	public Vector getParents() {
		return parents;
	}
	
	/**
	 * updateInterestRegistration
	 * 
	 * We've received an update from an entity, and need to propagate it to our
	 * relations.
	 * 
	 * TODO: we need to check how if/how far we propagate to a given
	 * spherehandle
	 * 
	 * @param er
	 */
	public void updateInterestRegistration(EventReceiver er, Event evt) {
		boolean eventinterest = false;
		if (evt instanceof RegistryEvent) {
			eventinterest = true;
			if (Debug.on)
				Debug.println(moduleName, Debug.INFO, "event is an"
						+ " instance of RegistryEvent");
		} else if (Debug.on)
			Debug.println(moduleName, Debug.INFO, "alt. event is an"
					+ " instance of " + evt.getClass().getCanonicalName());
		synchronized (parents) {
			for (EventReceiver sh : parents) {
				if (er == sh)
					continue;
				String[] keys = sm.extractSphereInterest((SphereHandle) sh);
				if (keys.length > 0) {
					EventInterest neweventinterest = null;
					if (eventinterest)
						neweventinterest = new EventInterest(keys, evt);
					else
						neweventinterest = new EventInterest(keys);
					
					if (PanoplyLogger.on)
						PanoplyLogger.logPanoplyEventSending(
								neweventinterest,		// analyzerEventInterface
								this, 					// forwarder
								sh,						// receiver
								evt						// conditionEvent
								);
					sh.queueEvent(neweventinterest);
				}
			}
		}
		synchronized (children) {
			for (EventReceiver sh : children) {
				if (er == sh)
					continue;
				String[] keys = sm.extractSphereInterest((SphereHandle) sh);
				if (keys.length > 0) {
					EventInterest neweventinterest = null;
					if (eventinterest)
						neweventinterest = new EventInterest(keys, evt);
					else
						neweventinterest = new EventInterest(keys);
					
					if (PanoplyLogger.on)
						PanoplyLogger.logPanoplyEventSending(
								neweventinterest,		// analyzerEventInterface
								this, 					// forwarder
								sh,						// receiver
								evt						// conditionEvent
								);
					sh.queueEvent(neweventinterest);
				}
			}
		}
	}
	
	public void addParent(SphereHandle sh) {
		synchronized (parents) {
			if (parents.contains(sh))
				return;
			else
				parents.add(sh);
		}
	}
	
	public void addChild(SphereHandle sh) {
	}
	
	public void addSibling(SphereHandle sh) {
		synchronized (siblings) {
			if (!siblings.contains(sh)) {
				if (Debug.on)
					Debug.println("RelationManager", Debug.INFO, "Added "
							+ sh.toString() + " to sibling set");
				siblings.add(sh);
			} else if (Debug.on)
				Debug.println("RelationManager", Debug.WARNING, "Sibling set"
						+ "already contained sphere handle " + sh.toString());
		}
	}
	
	/**
	 * addMember
	 * 
	 * Given an incoming SphereHandle associated with a membership, see if we
	 * have a local SphereHandle that is in charge of this membership. If so,
	 * add the SphereHandle to the relations set in that handle.
	 * 
	 * @param membership
	 * @param sh
	 */
	public void addMember(SphereMembership membership, SphereHandle sh) {
		
		SphereHandle target = findHandle(membership);
		
		if (target == null) {
			System.out.println("Can't find virtual handle with membership "
					+ membership.sphereid);
		} else
			target.associate(sh);
	}
	
	/**
	 * removeMember
	 * 
	 * Given an SphereHandle associated with a membership, see if we
	 * have a local SphereHandle that is in charge of this membership. If so,
	 * remove the SphereHandle from the relations set in that handle.
	 * 
	 * @param membership
	 * @param sh
	 */
	public void removeMember(SphereMembership membership, SphereHandle sh) {
		
		SphereHandle target = findHandle(membership);
		
		if (target == null) {
			System.out.println("Can't find virtual handle with membership "
					+ membership.sphereid);
		} else
			target.dissociate(sh);
	}
	
	
	SphereHandle findHandle(SphereHandle sh) {
		Enumeration handles;
		synchronized (parents) {
			handles = parents.elements();
			while (handles.hasMoreElements()) {
				SphereHandle shandle = (SphereHandle) handles.nextElement();
				String first = shandle.sphereid.toString().substring(0,shandle.sphereid.toString().indexOf(':'));
				String second = sh.sphereid.toString().substring(0,sh.sphereid.toString().indexOf(':'));
				//System.out.println("Comparing " + first + " to " + second);
				if (first.equals(second))
					return shandle;
			}
		}
		synchronized (children) {
			handles = children.elements();
			while (handles.hasMoreElements()) {
				SphereHandle shandle = (SphereHandle) handles.nextElement();
				String first = shandle.sphereid.toString().substring(0,shandle.sphereid.toString().indexOf(':'));
				String second = sh.sphereid.toString().substring(0,sh.sphereid.toString().indexOf(':'));
				//System.out.println("Comparing " + first + " to " + second);
				if (first.equals(second))
					return shandle;
			}
		}
		return null;
	}
	
	
	
	SphereHandle findHandle(SphereMembership membership) {
		Enumeration handles;
		synchronized (parents) {
			handles = parents.elements();
			while (handles.hasMoreElements()) {
				SphereHandle shandle = (SphereHandle) handles.nextElement();
				//System.out.println("Comparing " + shandle.sphereid + " to " + membership.sphereid.toString());
				if (shandle.sphereid.toString().equals(membership.sphereid.toString()))
					return shandle;
			}
		}
		synchronized (children) {
			handles = children.elements();
			while (handles.hasMoreElements()) {
				SphereHandle shandle = (SphereHandle) handles.nextElement();
				if (shandle.sphereid.toString().equals(membership.toString()))
					return shandle;
			}
		}
		return null;
	}
	
	SphereHandle findExactHandle(SphereID sid) {
		Enumeration handles;
		synchronized (parents) {
			handles = parents.elements();
			while (handles.hasMoreElements()) {
				SphereHandle shandle = (SphereHandle) handles.nextElement();
				if(shandle.sphereid.equals(sid))
					return shandle;
			}
		}
		synchronized (children) {
			handles = children.elements();
			while (handles.hasMoreElements()) {
				SphereHandle shandle = (SphereHandle) handles.nextElement();
				if(shandle.sphereid.equals(sid))
					return shandle;
			}
		}
		return null;
	}
	public void printInterests(String target) {
		
		Enumeration<EventReceiver> handles;
		synchronized (parents) {
			handles = parents.elements();
			while (handles.hasMoreElements()) {
				EventReceiver er = handles.nextElement();
				if(!(er instanceof SphereHandle)) continue;
				SphereHandle shandle = (SphereHandle) er;
				if (shandle.sphereid.readablename.equals(target)) {
					if(shandle.virtual) {
						System.out.println("Printing virtual handle");
						Enumeration<SphereHandle> mbers = shandle.members.elements();
						while(mbers.hasMoreElements()) {
							SphereHandle handle = mbers.nextElement();
							System.out.println(shandle.sphereid.readablename + "--> " + handle.sphereid.readablename + " : " + handle.getUserInterestStr() + " (" + handle.isActive()+")");
						}
						
					} else {
						System.out.println("P: " + shandle.sphereid.readablename + " : " + shandle.getUserInterestStr());
					}
				}
			}
		}
		synchronized (children) {
			handles = children.elements();
			while (handles.hasMoreElements()) {
				EventReceiver er = handles.nextElement();
				if(!(er instanceof SphereHandle)) continue;
				SphereHandle shandle = (SphereHandle) er;
				if (shandle.sphereid.readablename.equals(target)) { 
					System.out.println("C: " + shandle.sphereid.readablename + " : " + shandle.getUserInterestStr());
				}
			}
		}
		
	}
	
	public void disconnectHandle(String target) {
		Enumeration handles;
		synchronized (parents) {
			handles = parents.elements();
			while (handles.hasMoreElements()) {
				SphereHandle shandle = (SphereHandle) handles.nextElement();
				//System.out.println("Comparing " + shandle.sphereid + " to " + membership.sphereid.toString());
				if (shandle.sphereid.readablename.equals(target)) {
					if(shandle.virtual) {
						Enumeration<SphereHandle> mbers = shandle.members.elements();
						while(mbers.hasMoreElements()) {
							SphereHandle targ = mbers.nextElement();
							targ.disconnect();
							targ.unregister();
						}
					} else {
						System.out.println("Disconnecting handle");
						shandle.disconnect();
						shandle.unregister();
					}
				}
			}
		}
		synchronized (children) {
			handles = children.elements();
			while (handles.hasMoreElements()) {
				SphereHandle shandle = (SphereHandle) handles.nextElement();
				if (shandle.sphereid.readablename.equals(target)) { 
					System.out.println("Disconnecting handle");
					shandle.disconnect();
					shandle.unregister();
				}
			}
		}
	}

    private SphereID[] getPathToSphere(SphereID sid)
    {
        SphereID[] path = new SphereID[0];
        return path;
    }
    
    public void queueNegEvent(SphereID destID, Event evt)
    {
        ConnectThread ct = sphereNegThreads.get(destID);
        if(ct == null)
        {
            // Get path (sequence of SphereIDs) to the destination 'destID'
            SphereID[] path = getPathToSphere(destID);
            // Create DirectedEvent with encapsulated 'evt' and send it
            DirectedEvent de = new DirectedEvent(evt,path);
			
			if (PanoplyLogger.on)
				PanoplyLogger.logPanoplyEventSending(
						de,		// analyzerEventInterface
						this, 	// forwarder
						sm		// receiver
						);
            sm.queueEvent(de);
        }
        else
        {
            while(!ct.queueReadyForNegotiation)
                Thread.yield();
            synchronized(ct.negEventQueue)
            {
                ct.negEventQueue.offer(evt);
                ct.negEventQueue.notifyAll();
            }
        }
    }
	
	public void printRelations() {
		Enumeration<EventReceiver> handles;
		synchronized (children) {
			handles = children.elements();
			while (handles.hasMoreElements()) {
				SphereHandle shandle = (SphereHandle) handles.nextElement();
				Debug.println(moduleName,Debug.INFO,"Child: " + shandle);
			}
		}
		synchronized (parents) {
			handles = parents.elements();
			while (handles.hasMoreElements()) {
				SphereHandle shandle = (SphereHandle) handles.nextElement();
				Debug.println(moduleName,Debug.INFO,"Parents: " + shandle);
			}
		}
	}
    
    public boolean tryingToConnect(Network net)
    {
        Enumeration e = sphereNegThreads.keys();
        while(e.hasMoreElements())
        {
            SphereID key = (SphereID) e.nextElement();
            ConnectThread ct = sphereNegThreads.get(key);
            Network ctnet = ct.sh.getExternal();
            if(ctnet.equals(net) && PolicyManager.currentlyNegotiatingWith(key))
                return true;
        }
        return false;
    }
}

/*******************************************************************************
 * * ConnectThread ** ****************** * This thread manages connecting to
 * specified Sphere's internal interface * and initiates a TLS connection.
 ******************************************************************************/
class ConnectThread extends DefaultStatelessAnalyzerObject implements Runnable {
	SphereHandle sh;
	RelationManager rm;
	static Object negLock = new Object();
    LinkedBlockingQueue<Event> negEventQueue;
	static boolean setFirst = false;
    boolean queueReadyForNegotiation;   // Flag indicates whether or not 'negEventQueue' is being waited on
	public ConnectThread(SphereHandle shandle, RelationManager rm) {
		sh = shandle;
		this.rm = rm;
        negEventQueue = new LinkedBlockingQueue<Event>(100);
	}
	
	public void run() {
		ObjectOutputStream oos = null;
		ObjectInputStream ois = null;
		JoinEvent je_query = null;
		JoinEvent je_resp = null;
		SSLSocket sock = null;
		
		boolean addedConnectThread = false;
		try { 
			
			assert(sh.getInternal()!=null);
			assert(sh.getInternal().gwString()!=null);
			if (Debug.on) {
				
				Debug.println("ConnectThread", Debug.INFO,
						"Attempting to connect to "
						+ sh.getInternal().gwString());
				
			}
			
			sock = (SSLSocket) sh.connectInternal(rm.sf);
			sock.setSoTimeout(Sphere.SOCKET_TIMEOUT);
			
			sock.setUseClientMode(true);
			sock.startHandshake();
			
			oos = new ObjectOutputStream(sock.getOutputStream());
			ois = new ObjectInputStream(sock.getInputStream());
			
			sh.setEventReceiver(rm.sm);
		} catch (IOException ioe) {
			ioe.printStackTrace();
			if(Debug.on) Debug.println("ConnectThread",Debug.INFO,"Error in ConnectThread connecting to " +sh.getInternal().gwString());
			JoinEvent bcje = new JoinEvent(sh.getExternal(), EventSubType.FAILURE);
            bcje.eventproducer = sh.getSphereid();
            bcje.sourcesphere = sh.getSphereid();
    		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(bcje, this, rm.sm, null);
            rm.sm.queueEvent(bcje);
            /*rm.sm.queueEvent(new JoinEvent(sh.getExternal(),
					EventSubType.FAILURE));*/
			return;
		}
		// TODO: put some useful info in the JoinEvent
		je_query = new JoinEvent();
		je_query.setAttachment(rm.sm.sid); // Will transfer 'sid' to
		// eventproducer later in order
		// to set a PolicyEvent as attachment
		// else in the attachment field
		// NEGOTIATION start
		// Adding policy (negotiation) info to the Join Event
		SphereID destID = sh.getSphereid();
        
		if(Debug.on) Debug.println("ConnectThread", Debug.INFO, "target SID is " + destID);
		if(Debug.on) Debug.println("ConnectThread", Debug.INFO, "trying to get Negotiation Lock for " + destID);
		synchronized(negLock) {
			if(Debug.on) Debug.println("ConnectThread", Debug.INFO, "got Negotiation Lock for " + destID);
			if(PolicyManager.currentlyNegotiatingWith(destID)) {
				Debug.println("ConnectThread",Debug.INFO,"Discontinuing ConnectThread to " + destID + " due to competing Negotiation session");
				//rm.sm.queueEvent(new JoinEvent(sh.getExternal(),
				//		EventSubType.FAILURE));
				try {
				oos.close();
				ois.close();
				sock.close();
				}catch (IOException ie) {
					ie.printStackTrace();
				}
				return;
			}
            else {
				if(Debug.on) Debug.println("ConnectThread", Debug.INFO, "Set Negotiation intent for " + destID);
				PolicyManager.setNegotiationIntent(destID);
            }
        }//end of synchronized portion

		boolean finishedNegotiation = false;

		try {
			try {				
				try {
					assert(rm!=null);
					assert(rm.sm!=null);
					assert(rm.sm.policymanager!=null);
					if(Debug.on) Debug.println("ConnectThread", Debug.INFO, "Preparing Negotiation query for " + destID);
					je_query = rm.sm.policymanager.prepare(je_query, destID);
				} catch (Exception e) {
					e.printStackTrace();
				}
				// Sending JOIN request
				if(Debug.on) Debug.println("ConnectThread", Debug.INFO, "Sending Negotiation query to " + destID);
        		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
        				CodeID.P_CONNECT_DOORMAN_UNDEFINE_SEND,
        				je_query, this, oos);
                oos.writeObject(je_query);
				oos.flush();
				if (Debug.on)
					Debug.println("ConnectThread", Debug.EXTRAINFO,
					"Written out Negotiation join object");
				Event ob = null;
				try { 
					ob = (Event) ois.readObject();
					if (PanoplyLogger.on)
						PanoplyLogger.logPanoplyEventRecved(
								null,			// protocolID
								ob,				// analyzerEventInterface
								ois, 			// sender
								this, 			// receiver
								je_query		// conditionEvent
								);
				} catch (EOFException ee) { 
					//The stream died
					if(Debug.on) Debug.println("ConnectThread",Debug.WARNING,
							"Exception connecting to " + destID.readablename);
					ee.printStackTrace();
                    JoinEvent bcje = new JoinEvent(sh.getExternal(), EventSubType.FAILURE);
                    bcje.eventproducer = sh.getSphereid();
                    bcje.sourcesphere = sh.getSphereid();
                    if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(bcje, this, rm.sm, je_query);
                    rm.sm.queueEvent(bcje);
					/*rm.sm.queueEvent(new JoinEvent(sh.getExternal(),
							EventSubType.FAILURE));*/
					PolicyManager.unsetNegotiationIntent(destID);
					return;
				} catch (SocketTimeoutException ste) {
				    // Socket timed out
                    if(Debug.on) Debug.println("ConnectThread",Debug.WARNING,
                            "Socket connection to " + destID.readablename + " timed out");
                    NegotiationMessage nm = (NegotiationMessage) je_query.getAttachment();
                    NegotiationMessage nmesg = new NegotiationMessage(nm.getDst(), nm.getSrc(),
                            NegotiationMessageType.TERMINATE);
                    nmesg.timestamp = nm.timestamp;
                    PolicyEvent pe = new PolicyEvent(nmesg);
                    pe.eventproducer = sh.sphereid;
                    pe.sourcesphere = sh.sphereid;
                    if (PanoplyLogger.on) 
                    	PanoplyLogger.logPanoplyEventSending(pe, this, rm.sm.policymanager, je_query);
                    rm.sm.policymanager.queueEvent(pe);
                    JoinEvent bcje = new JoinEvent(sh.getExternal(), EventSubType.ERROR);
                    bcje.eventproducer = sh.getSphereid();
                    bcje.sourcesphere = sh.getSphereid();
                    if (PanoplyLogger.on) 
                    	PanoplyLogger.logPanoplyEventSending(bcje, this, rm.sm, je_query);
                    rm.sm.queueEvent(bcje);
                    /*rm.sm.queueEvent(new JoinEvent(sh.getExternal(),
                            EventSubType.ERROR));*/
                    PolicyManager.unsetNegotiationIntent(destID);
                    return;
                }
				// Receiving JOIN reply in the form of a working sphere handle
                boolean negotiationCompleted = true;
				if (ob instanceof JoinEvent)
					je_resp = (JoinEvent) ob;
				else {
					try {
						rm.sphereNegThreads.put(sh.getSphereid(),this);
						addedConnectThread = true;
						 if(!setFirst) Measurements.startingNegotiation = System.currentTimeMillis();
						negotiationCompleted = rm.negotiate(this, negEventQueue, ob, ois, oos);
						
				
					} catch (Exception e) {
						e.printStackTrace();
						if(!finishedNegotiation)
							PolicyManager.unsetNegotiationIntent(destID);
					}
					oos.flush();
                    if(!negotiationCompleted)
                    {
                        je_resp = new JoinEvent(sh.getExternal(),EventSubType.ERROR);
                        je_resp.eventproducer = sh.getSphereid();
                        je_resp.sourcesphere = sh.getSphereid();
                        je_resp.setAttachment(sh.getSphereid());
						PanoplyLogger.logPanoplyObjectCreated(
								je_resp,		// createdObject
								this, 			// creatorObject
								ob				// conditionEvent)
								);
                    }
                    else{
                        je_resp = (JoinEvent) ois.readObject();
						PanoplyLogger.logPanoplyEventRecved(
								CodeID.P_REL_MANAGER_DOORMAN_SUCCESS_RECV,				// protocolID
								je_resp,			// analyzerEventInterface
								ois, 				// sender
								this, 				// receiver
								ob					// conditionEvent
								);
                    }
					if(!setFirst) Measurements.endingNegotiation = System.currentTimeMillis();
					finishedNegotiation = true;
				}
		        String negTest = SpherePrefs.getProperty("NegotiationTesting");
		        if(negTest != null && negTest.equals("on"))
		        	System.exit(0);
				sh.sphereid = (SphereID) je_resp.getAttachment();
                if (je_resp.getSubTypeVal() == EventSubType.ERROR) {
                    if (Debug.on)
                        Debug.println("ConnectThread", Debug.WARNING,
                                "Problem JOINING sphere " + sh.sphereid + ". Flagging ERROR!");
                    //rm.sm.policymanager.failureMessage(sh.sphereid);
                    PolicyManager.unsetNegotiationIntent(destID);
                    JoinEvent bcje = new JoinEvent(sh.getExternal(), EventSubType.ERROR);
                    bcje.eventproducer = sh.getSphereid();
                    bcje.sourcesphere = sh.getSphereid();
                    if (PanoplyLogger.on) 
                    	PanoplyLogger.logPanoplyEventSending(bcje, this, rm.sm, je_resp);
                    rm.sm.queueEvent(bcje);
                    /*rm.sm.queueEvent(new JoinEvent(sh.getExternal(),
                            EventSubType.ERROR));*/
                    return;
                }
				if (je_resp.getSubTypeVal() == EventSubType.FAILURE) {
					if (Debug.on)
						Debug.println("ConnectThread", Debug.WARNING,
								"Join REJECT from sphere " + sh.sphereid);
					rm.sm.policymanager.failureMessage(sh.sphereid);
                    PolicyManager.unsetNegotiationIntent(destID);
                    //System.exit(0);
					// Send out an event indicating reason for failure that
					// interested applications
					// and components can catch
					return;
				}
				if (Debug.on)
					Debug.println("ConnectThread", Debug.MOREINFO,
							"Join APPROVAL from sphere " + sh.sphereid);
				// NEGOTIATION end
				if (Debug.on)
					Debug.println("ConnectThread", Debug.DETAIL,
					"Completed SSL handshake with ISI.");
				// send an event to our sphere manager indicating a successful
				// sphere
				// connection.
				// TODO: replace the sphere handle with a sphere ID
				
				//TODO -- hook up to virtual handle if there is one...
				sh.setObjectStreams(ois, oos);
				sh.setActive(true);
				sh.start();
				if (rm.parents.contains((EventReceiver) sh)) { // we already
					// have
					// an entry for this
					synchronized (rm.parents) {
						int idx = rm.parents.indexOf(sh);
						SphereHandle oldparent = (SphereHandle) rm.parents.elementAt(idx);
						oldparent.disconnect();
						oldparent.unregister();
						//rm.parents.remove(idx);
					}
				} else // Finalize Policy Manager state after successful join
					rm.sm.policymanager.updateRelation(destID,
							MemberEvent.PARENT, 0);
				synchronized (rm.parents) {
					rm.parents.add((EventReceiver) sh);
				}
				
				if (Debug.on)
					Debug.println("ConnectThread", Debug.EXTRAINFO,
							"added parent " + sh.sphereid);
				MemberEvent newmemberevent = new MemberEvent(MemberEvent.REGISTER, sh,
						MemberEvent.PARENT); 
				if (PanoplyLogger.on){
					PanoplyLogger.logPanoplyEventSending(
							CodeID.P_REL_MANAGER_MEMBER_REG_SENDING,			// protocolID
							newmemberevent, 	// analyzerEventInterface
							this, 				// sender
							rm.sm, 				// receiver
							je_resp, 			// conditionEvent
							null				// no extraParameter
							);
				}
				rm.sm.queueEvent(newmemberevent);
				// report success to the Doorman
                JoinEvent bcje = new JoinEvent(sh.getExternal(), EventSubType.SUCCESS);
                bcje.eventproducer = sh.getSphereid();
                bcje.sourcesphere = sh.getSphereid();
				if (PanoplyLogger.on){
					PanoplyLogger.logPanoplyEventSending(
							bcje,
							this,				// sender
							rm.sm, 				// receiver
							je_resp				// conditionEvent
							);
				}                
                rm.sm.queueEvent(bcje);
                //(new java.io.File("negsem")).createNewFile();
					/*rm.sm.queueEvent(new JoinEvent(sh.getExternal(),
							EventSubType.SUCCESS));*/
				if(Measurements.measurementMode == Measurements.SMARTPARTYOH) {
					if(!setFirst) { 
						Measurements.joinVoucherSpecifiedGroup = System.currentTimeMillis(); 
						setFirst = true;
					}
					else {
						Measurements.joinLocationGroup = System.currentTimeMillis();
						Measurements.printStats();
						if(Measurements.exit)
						System.exit(0);
					}
				}

				PolicyManager.unsetNegotiationIntent(destID);
					
                    //System.exit(0);
				//}//end of synchronized portion
			} catch (ClassNotFoundException cnfe) {
				if(!finishedNegotiation)
					PolicyManager.unsetNegotiationIntent(destID);
				cnfe.printStackTrace();
                JoinEvent bcje = new JoinEvent(sh.getExternal(), EventSubType.FAILURE);
                bcje.eventproducer = sh.getSphereid();
                bcje.sourcesphere = sh.getSphereid();
                rm.sm.queueEvent(bcje);
				/*rm.sm.queueEvent(new JoinEvent(sh.getExternal(),
						EventSubType.FAILURE));*/
                //System.exit(0);
			}
		} catch (IOException ioe) {
			if(!finishedNegotiation) {
				if (Debug.on)
					Debug.println("ConnectThread", Debug.INFO,
							"Asking PolicyManager to unset negotiation intent for " + sh.sphereid);
				
				PolicyManager.unsetNegotiationIntent(destID);
				
			}
			ioe.printStackTrace();
            JoinEvent bcje = new JoinEvent(sh.getExternal(), EventSubType.FAILURE);
            bcje.eventproducer = sh.getSphereid();
            bcje.sourcesphere = sh.getSphereid();
            rm.sm.queueEvent(bcje);
			/*rm.sm.queueEvent(new JoinEvent(sh.getExternal(),
					EventSubType.FAILURE));*/
            //System.exit(0);
		} finally {
            if(addedConnectThread) {
                //rm.sphereNegThreads.remove(sh.getSphereid());
				rm.sphereNegThreads.remove(destID);
				if (Debug.on)
					Debug.println("ConnectThread", Debug.EXTRAINFO,
							"Removed connect thread ID " + sh.sphereid);
			
            }
        }
	}
}
