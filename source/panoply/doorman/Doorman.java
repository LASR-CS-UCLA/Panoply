/*
 * Main Doorman class
 *
 */
package panoply.doorman;

import java.net.*;
import java.util.Hashtable;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;
import panoply.doorman.discovery.*;
import panoply.doorman.advertising.*;
import panoply.event.*;
import panoply.sphere.*;
import panoply.network.*;
import panoply.utils.Measurements;
import panoply.utils.StringTokenizer;
import panoply.utils.debug.*;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.CodeID;

/*******************************************************************************
 * Doorman ********
 * 
 * @author kfe
 */
public class Doorman extends EventReceiver implements Runnable {
	SphereManager sm;
	ExternalSphereInterface esi = null;
	JoinManager joinmgr;
	DiscoveryManager discmgr;
	AdvertisementManager admgr;
	Thread dmthread;
	PriorityBlockingQueue eventQueue;
	Network isinet;
	public SphereInterface sif;
	boolean configure = true;
	protected String spherename;
	protected String sphereif;
	public boolean esistarted = false;
	public boolean findconnections = true;
	boolean tryingToConnect = false;
	boolean dhcpsuccessful = true;
	long dhcptries = 0;
	static long DHCPTRYTHRESHOLD = 3;
	static long DHCPTIMEOUT = 20000;
	int skippedJoins = 0;
	int adhocSkipThreshold = 5;
    Hashtable joinAttempts = new Hashtable();
    static final int MAX_CONNECTION_ATTEMPTS = 3;
	
	/**
	 * Doorman() starts the Doorman, and associated modules including the
	 * JoinManager and DiscoveryManagers.
	 * 
	 * If the specified network interface in the sphere manager is bound, we
	 * start the ESI on the interface.
	 * 
	 * @param spheremgr
	 *            Reference to the local sphere manager. Used to communicate
	 *            with the sphere.
	 */
	public Doorman(SphereManager spheremgr) {
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				CodeID.P_DOORMAN_CREATE,
				this,		// created object 
				spheremgr,	// creator
				spheremgr,	// causer
				null		// no param
				);
		
		eventQueue = new PriorityBlockingQueue(100); // thread safe event
														// queue
		sm = spheremgr; // setup sphere manager reference
		setOutgoingEventHandler(sm);				// where all outgoing event will be sent to
		Event registryevent = new Event(); // create registry event so we get
											// our events
		registryevent.setType(EventType.EVENT);
		registryevent.setSubType(EventSubType.REGISTER);
		registryevent.setAttachment(this);
		sendMyEvent(registryevent);
		configure = SpherePrefs.getBooleanProperty("ConfigureNetwork", true);
		spherename = sm.spherename;
		sphereif = sm.sphereif;
		sif = sm.netif; // grab a local copy of the SphereInterface
		// TODO: isinet might be null?? coordinate ESI/ISI
		// isinet = sm.getISInet(); // Get the external SphereManager network
		// structure
		// start the discovery and advertisement managers
		discmgr = new DiscoveryManager(this);
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(discmgr, this, this);
		admgr = new AdvertisementManager(this);
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(admgr, this, this);
		// Start the join manager so we don't have to do lots of extra crypto
		// later
		joinmgr = new JoinManager(this, sm);
		if (PanoplyLogger.on) 
			PanoplyLogger.logPanoplyObjectCreated(
					CodeID.P_JOINMAN_CREATED, 
					joinmgr, this, this, null);
		// TODO: this needs better management
		// if the selected network interface for the DM is bound, start the ESI
		if (sm.netif.isBound)// && sm.netif.hasRoute() &&
								// sm.netif.routeAvailable())
			this.startESI();
		dmthread = new Thread(this, "Doorman");
		dmthread.start();
		sm.dmlaunched = true; // set the flag to let apps know the doorman is
								// launched
	}

	/**
	 * startESI() starts the exernal interface
	 * 
	 */
	protected void startESI() {
		esi = new ExternalSphereInterface(this, sm);
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
				CodeID.P_ESI_CREATE,
				esi, this, this, null);
		esistarted = true;
	}

	/**
	 * rebindESI()
	 * 
	 * Rebind to the network interface. Useful if our external address changes.
	 * 
	 */
	public void rebindESI() {
		esi.rebind();
	}

	public void run() {
		Event evt;
		while (true) {
			if (Debug.on)
				Debug.print("Doorman", Debug.DETAIL, "polling queue");
			evt = (Event) eventQueue.poll();
			if (evt == null) {
				try {
					synchronized (eventQueue) {
                        if(eventQueue.peek() == null)
                            eventQueue.wait();
					}
				} catch (InterruptedException e) {
					continue;
				}
				continue;
			} else {				
				if (Debug.on)
					Debug.println("Doorman", Debug.DETAIL, "Processing event "
							+ evt.getType() + "," + evt.getSubType());
				if (evt.getTypeVal() != EventType.DOORMAN) {
					if (Debug.on)
						Debug.println("Doorman", Debug.DETAIL,
								"Passing event up to SphereManager");
					forwardEvent(evt);	// pass the event up
					if (Debug.on)
						Debug.println("Doorman", Debug.DETAIL,
								"Event passed up");
				} else { // DOORMAN
					// events stop
					// here
					if (evt.getSubTypeVal() == EventSubType.REQUEST) {
						if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(
								CodeID.P_DOORMAN_DOORMAN_REQUEST_PROCESS,
								evt, this);
						if (evt instanceof JoinEvent) {
							JoinEvent je = (JoinEvent) evt;
							Network target =  je.getNetwork();
							if (je instanceof MaintainedJoinEvent) {
								sm.addMaintainedConnection(target);	
								if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
										null, target, this, je, null);							
								if (Debug.on)
									Debug.println("Doorman", Debug.INFO,
											"Added maintained connection");
							}
							
                            /* Event could be generated manually through a user command
                             * Ensure that 'joinmgr.isOutstanding(target)' returns 'false'
                             */
                            if(evt.manuallyGenerated && evt.eventproducer.equals(sm.sid) &&
                                    evt.sourcesphere.equals(sm.sid))
                            {
                                if(Debug.on)
                                    Debug.println("Doorman",Debug.MOREINFO,"Manually generated JOIN event");
                                joinmgr.removeOutstandingJoin(target);
                                StringTokenizer st = new StringTokenizer(target.gwString(),"/");
                                String netstr = "";
                                if(st.hasMoreTokens())
                                    netstr = st.nextToken();
                                if(st.hasMoreTokens())
                                    netstr = st.nextToken();
                                joinAttempts.put(netstr,MAX_CONNECTION_ATTEMPTS);
                            }
							
							/*
							 * TODO: if we're disconnected, the Join Event contains 
							 * network configuration information, should we use it to
							 * attempt to regain connectivity, even if we have an
							 * active handle? (presumably, that handle will die shortly.)
							 */
							if (sm.hasActiveHandle(target)
									|| joinmgr.isOutstanding(target)) {
								if (Debug.on)
									Debug.println("Doorman", Debug.DETAIL,
											"Squelching duplicate JOIN request");
								continue;
							}
							if (Debug.on)
								Debug.println("Doorman", Debug.DETAIL,
										" Got join request for "
												+ target);
							// are we connected and configured?
							if ((!target.networkName().equals("none")
									&& !target.networkName().equals(""))) {
								boolean doingConfig = false;
								if (!(sif.hasRoute() && sif.routeAvailable()) || target.getForceConfig()) {
									
									if((skippedJoins<adhocSkipThreshold) && sm.relationmanager.hasActiveConnection()) {
										System.out.println("Skipping config : " + skippedJoins);
										skippedJoins++;
										doingConfig = false;
									} else  {
										System.out.println("Not skipping config : " + skippedJoins + ", hasActiveConn: " + sm.relationmanager.hasActiveConnection());
										doingConfig = true;
										skippedJoins = 0;
									}
								}
								if(doingConfig) {
									tryingToConnect = true;
									if(Debug.on) Debug.println("Doorman", Debug.INFO,
											"Interface not connected.");
									// System.out.println("Pausing discovery in
									// Doorman");
									discmgr.pause(DiscoveryControl.PHY);
									// //pause discovery since we're attempting
									// to join a network
									if(Debug.on) Debug.println("Doorman", Debug.INFO,
											"Configuring interface");
									// configure interface
									PanoplyNetworkInterface nif = sif.getNif();
									if (nif == null) {
										if(Debug.on) {
											Debug.println("Doorman", Debug.INFO,
													"Unpausing discovery in Doorman, interface was null");
											Debug.println("Doorman", Debug.INFO,"Trying to bring interface up.");
										}
										if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
												PanoplyAnalyzerEventTypes.PANOPLY_NET_IF_UP,	// eventtype
												this,											// sender/creator									
												PanoplyNetworkInterface.class,					// receiver
												je												// conditional causer
												);
										PanoplyNetworkInterface.upInterface(sif.ifname);
										// discmgr.unpause(DiscoveryControl.PHY);
										tryingToConnect = false;
										continue;
									}
									// if wireless, config wireless settings
									if (sif.isWireless) {
										if (configure) {
											// System.out.println("Doorman:
											// Setting wireless SSID to " +
											// je.getNetwork().networkName());
											if (Debug.on)
												Debug.println(
														"Doorman",
														Debug.INFO,
														"Setting wireless SSID to "
																+ target.networkName());
											WiFiController wf = new WiFiController(
													nif.getDisplayName());

											
	wf.setMode(WiFiController.MANAGED);
	wf.SetWiFiParameters("foo");
	try { Thread.sleep(200); } catch (InterruptedException ie) {}
										if(target.networkMode()==Network.INFRASTRUCTURE)
												wf.setMode(WiFiController.MANAGED); // 0 is managed
											else {
												wf.setMode(WiFiController.ADHOC);
												wf.setChan(1);
												try { Thread.sleep(300); }catch (InterruptedException ie) {}
												wf.setChan(2);
												//wf.setChan(1);
												
											}
											
											// if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
											// 		PanoplyAnalyzerEventTypes.PANOPLY_WIFI_SETUP_FOO,	// eventtype
											//		this,												// creator/sender
											//		wf,													// receiver
											//		je													// conditional event
											//		);
										
											if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
													CodeID.P_DOORMAN_WIFI_SETUP_FOO, 
													PanoplyAnalyzerEventTypes.PANOPLY_WIFI_SETUP_FOO,	// eventtype
													this, 												// sender
													wf, 												// receiver
													je, 												// conditionEvent
													null												// extraParameter
													);
										
											//if(je.getNetwork()) //set mode appropriately
											if(target.getWepEnabled()) {
												wf.SetWiFiParameters(target.networkName(), new String(target.getKey()));
											} else {
												wf.SetWiFiParameters(target.networkName(),"");
											}
											
											
											
										} else if (Debug.on)
											Debug.println(
													"Doorman",
													Debug.INFO,
													"Would have set wireless SSID to "
															+ target.networkName());
									}
									// get or set address
									IfController ic = IfController.getIfController(nif.getDisplayName());
									
									if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
											CodeID.P_DOORMAN_IFCONTROLLER_CREATED,		// protocol ID
											ic,			// createdObject
											this, 		// creatorObject
											je,			// conditional event
											null		// no param
											);
									

									Measurements.activateVoucher = System.currentTimeMillis();
									if (configure) {
														
										// try to get an address
										if(target.answersDHCP()) {
											if (Debug.on)
												Debug.println("Doorman",
														Debug.INFO, "Starting DHCP");
	
											dhcpsuccessful = false;
											dhcptries++;
											ic.startDHCP(DHCPTIMEOUT + 2000 * dhcptries); // extend time
											if (!sif.hasRoute()) {
												Debug.println("Doorman",
														Debug.WARNING,
														"Can't get DHCP address!");
												if (dhcptries > DHCPTRYTHRESHOLD) 
													discmgr.changeToLessAggressive();
												// TODO: go into adhoc mode, to
												// discovery local peers?
												
												Debug.println("Doorman",
														Debug.WARNING,
														"Trigggering rendezvous mode (prendezvous) on network config failure");
												WiFiController wf = new WiFiController(
														nif.getDisplayName());
												wf.setMode(WiFiController.ADHOC);
												wf.SetWiFiParameters("prendezvous");
												wf.setChan(1);
												try { Thread.sleep(300); }catch (InterruptedException ie) {}
												wf.setChan(2);
												
												if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessed(
														null,
														PanoplyAnalyzerEventTypes.PANOPLY_WIFI_SETUP_PANOPLY,	// analyzerEventInterface
														this, 			// sender
														wf,				// processor
														je,				// condition causer
														null			// no param
														);
												
												discmgr.unpause(DiscoveryControl.PHY);
												tryingToConnect = false;
												continue;
											}
											
											if (Debug.on)
												Debug.println("Doorman",
														Debug.INFO,
														"DHCP succeeded");
											dhcpsuccessful = true;
											dhcptries = 0;
											discmgr.changeToAggressive();
											rebindESI();
											sm.rebind();
											Measurements.addressAcquired = System.currentTimeMillis();
//											 If there is an assocatiated network
											// authenticator, execute it.
											Runnable auth = je.getAuthenticator();
											if (auth != null) {
												if (Debug.on)
													Debug.println("Doorman",
															Debug.INFO, "Starting Authenticator");
												(new Thread(
														auth,
														auth.getClass().getCanonicalName())).start(); //TODO: encapsulate this
											}
											
											
											if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessed(
													CodeID.P_DOORMAN_DHCP_SUCCEED_PROCESSED,		// no protocol ID
													PanoplyAnalyzerEventTypes.PANOPLY_DHCP_SUCCEED,	// analyzerEventInterface
													this, 		// sender
													this, 		// processor
													je,			// conditionEvent
													null		// no param
													);
										} 
										else { //no DHCP, we're going Link Local
											sif.setLinkLocal(nif.getDisplayName());
											rebindESI();
											sm.rebind();
											if(target.networkMode()!=Network.INFRASTRUCTURE) {
												//we're now configured to interact in ad hoc mode, send
												//a connectivity update
												sendMyEvent(new ConnectivityUpdate(new EventSubType(EventSubType.SUCCESS),false));
											}
											//PUBLISH An event to allow interested apps to know
											//we're link local (and ad hoc?)
											
										}//end of if(target.answersDHCP()) block
									} else {
										// System.out.println("Doorman: Would
										// have started DHCP");
										if (Debug.on)
											Debug.println("Doorman",
													Debug.DETAIL,
													"Would have started DHCP");
									} //end of if(configure) block
									discmgr.unpause(DiscoveryControl.PHY);
								}//not connected or forcing connectivity attempt
							} //end of 802.11 connectivity management
							
                            // Send an event to launch applications in the context of the current network
                            Vector appstolaunch = je.getNetwork().getApps();
                            for(int i=0;i<appstolaunch.size();i++)
                            {
                                ApplicationLaunchEvent ale = new ApplicationLaunchEvent(appstolaunch.elementAt(i).toString());
                                if (PanoplyLogger.on)
        							PanoplyLogger.logPanoplyObjectCreated(
        									CodeID.P_COMPONENT_START_CREATE_BY_DOORMAN,
        									ale, this, je, null);
                                
                                sendMyEvent(ale);
                            }
                            
                            // Add group memberships affiliated with current network joined
                            Vector memgroups = je.getNetwork().getGroup();
                            for(int i=0;i<memgroups.size();i++)
                            {
                                SphereMembership smem = SphereMembership.createMembership(memgroups.elementAt(i).toString());
                                sm.membershipmanager.addMembership(smem,true);
                            }
                            
							// System.out.println("Unpausing discovery in
							// Doorman");
							// discmgr.unpause(DiscoveryControl.PHY);
							tryingToConnect = false;
							// attempt to join to the specified sphere
							// TODO: refactor this into a queueEvent call to the
							// join manager
							// if the network is not a sphere supporting
							// network, don't go any further
							if (je.getNetwork().networkType() == Network.IEEE80211)
								continue;
							if(je.getNetwork().getGateway()==null) {
								Debug.print("Doorman",Debug.ERROR,"Join request specified null network gateway!");
							}
							// otherwise, attempt to join the sphere
							joinmgr.addOutstandingJoin(je.getNetwork()); // register
																			// the
																			// join
																			// attempt
							SphereHandle sh = new SphereHandle(je.getNetwork()); 
							if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
									CodeID.P_SPHERE_HANDLE_CREATE,	// protocolID
									sh, 								// createdObject
									this, 								// creatorObject
									je, 								// conditionEvent
									null								// no Parameter
									);
							JoinThread jt = new JoinThread(joinmgr, sh);
							new Thread(jt,"JoinThread " + je.getNetwork().getGateway().getHostAddress()).start();
							if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
									CodeID.P_DOORMAN_JOINTHREAD_CREATE,
									jt, this, je, null);
							
							continue;
						}	// (if evt instance of JoinEvent)
						continue;
					} else if (evt.getSubTypeVal() == EventSubType.DISCOVERY) {
						if (evt instanceof DiscoveryControl) {
							DiscoveryControl dc = (DiscoveryControl) evt;
							if (Debug.on)
								Debug.println(
										"Doorman",
										Debug.DETAIL,
										"Got DISCOVERY event of type "
												+ (EventSubType) evt.getAttachment());
							if (((EventSubType) evt.attachment).val == EventSubType.STOP)
								discmgr.stop(dc.getFlags());
							else if (((EventSubType) evt.attachment).val == EventSubType.START)
								discmgr.start(dc.getFlags());
						}
						continue;
					} else if (evt.getSubTypeVal() == EventSubType.ADVERTISING) {
						if (evt instanceof AdvertisingControl) {
							AdvertisingControl ac = (AdvertisingControl) evt;
							if (((EventSubType) evt.attachment).val == EventSubType.STOP)
								admgr.stop(ac.getFlags());
							else if (((EventSubType) evt.attachment).val == EventSubType.START)
								admgr.start(ac.getFlags(), ac.getGid(),
										ac.getInterval(), ac.isRepeat());
						}
						continue;
					} else if ((evt.getSubTypeVal() == EventSubType.SUCCESS) || (evt.getSubTypeVal() == EventSubType.FAILURE)
                            || (evt.getSubTypeVal() == EventSubType.ERROR)) {
						if (evt instanceof JoinEvent) {
                            Network netjoin = ((JoinEvent) evt).getNetwork();
                            StringTokenizer st = new StringTokenizer(netjoin.gwString(),"/");
                            String netstr = "";
                            if(st.hasMoreTokens())
                                netstr = st.nextToken();
                            if(st.hasMoreTokens())
                                netstr = st.nextToken();
                            if(evt.getSubTypeVal() == EventSubType.ERROR)
                            {
                                int jatt = 1;
                                Object joinatt = joinAttempts.get(netstr);
                                if(joinatt != null)
                                    jatt = (Integer) joinatt;
                                if(jatt >= MAX_CONNECTION_ATTEMPTS)
                                    continue;
                                joinAttempts.put(netstr,jatt+1);
                            }
                            else if((evt.getSubTypeVal() == EventSubType.SUCCESS) ||
                                    (evt.getSubTypeVal() == EventSubType.FAILURE))
                                joinAttempts.remove(netstr);
							joinmgr.removeOutstandingJoin(netjoin);
						}
					}
					continue; // DOORMAN events stop at DOORMAN, do not
					// propagate
				}	// DOORMAN event
			}	// else: evt!=null
		}	// while
	}

	public void discoveredSphere(SphereHandle handle) {
		// we found a sphere
	}

	public void acquiredCandidate(InetAddress ia, JoinEvent je) {
		// alert the sphere manager that we have a new candidate
		sendMyEvent(new CandidateEvent(ia, je));
	}

	public void achievedCandidateStatus(SphereHandle sh, JoinEvent response) {
		sendMyEvent(CodeID.P_ACHIEVE_CAND_DOORMAN_OUT_SENDING, new CandidateEvent(sh), response, false);
	}

	public void queueEvent(Event evt) {
		logEventQueued(evt);		// logging trace for analyzer
		if (Debug.on)
			Debug.println("Doorman", Debug.DETAIL, "queueing event "
					+ evt.getType() + "," + evt.getSubType());
		synchronized (eventQueue) {
			eventQueue.offer(evt);
			eventQueue.notifyAll();
		}
	}

	public boolean hasConnection() {
		return discmgr.hasConnection();
	}

	public int[] getEventInterest() {

		return new int[] { EventType.DOORMAN };
	}

	public String[] getUserInterest() {

		return null;
	}

	/*
	 * public String getISIgwString() { return isinet.gwString(); }
	 */
	public Network getISInet() {
		return sm.getISInet();
	}

	public boolean isLive() {
		// local components will return true
		return true;
	}
}
