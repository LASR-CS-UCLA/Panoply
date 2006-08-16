/*
 * Main Doorman class
 *
 */
package panoply.doorman;

import java.net.*;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;
import panoply.apps.analyzer.PanoplyTraceLogger;
import panoply.doorman.discovery.*;
import panoply.doorman.advertising.*;
import panoply.event.*;
import panoply.security.UCLAWLANAuthenticator;
import panoply.sphere.*;
import panoply.network.*;
import panoply.utils.debug.*;

import panoply.apps.analyzer.*;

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
	static long DHCPTRYTHRESHOLD = 4;
	static long DHCPTIMEOUT = 15000;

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
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyObjectCreated(this);
		
		eventQueue = new PriorityBlockingQueue(100); // thread safe event
														// queue
		sm = spheremgr; // setup sphere manager reference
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
		admgr = new AdvertisementManager(this);
		// Start the join manager so we don't have to do lots of extra crypto
		// later
		joinmgr = new JoinManager(this, sm);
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
	 * Forward an event (that is NOT created by this class) out/up
	 * @param event	the event to be sent
	 */
	public void forwardEvent (Event event) {
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventForwarding(event, this, sm);
		sm.queueEvent(event);
	}
	
	/**
	 * Send an event (that IS created by this class) out/up
	 * @param event the newly created event to be send out/up
	 */
	public void sendMyEvent (Event event) {
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventSending(event, this, sm);
		sm.queueEvent(event);
	}
	
	/**
	 * Send an event (that IS created by this class) out/up
	 * @param event the newly created event to be send out/up
	 */
	public void sendMyEvent (Event event, Event conditionEvent) {
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventSending(event, this, sm, conditionEvent);
		sm.queueEvent(event);
	}

	/**
	 * startESI() starts the exernal interface
	 * 
	 */
	protected void startESI() {
		esi = new ExternalSphereInterface(this, sm);
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyObjectCreated(esi, this, null);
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
						eventQueue.wait();
					}
				} catch (InterruptedException e) {
					continue;
				}
				continue;
			} else {
				if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventProcessing(evt, this);
				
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
						if (evt instanceof JoinEvent) {
							JoinEvent je = (JoinEvent) evt;
							if (je instanceof MaintainedJoinEvent) {
								sm.addMaintainedConnection(je.getNetwork());								
								if (Debug.on)
									Debug.println("Doorman", Debug.INFO,
											"Added maintained connection");
							}
							
							
							/*
							 * TODO: if we're disconnected, the Join Event contains 
							 * network configuration information, should we use it to
							 * attempt to regain connectivity, even if we have an
							 * active handle? (presumably, that handle will die shortly.)
							 */
							if (sm.hasActiveHandle(je.getNetwork())
									|| joinmgr.isOutstanding(je.getNetwork())) {
								if (Debug.on)
									Debug.println("Doorman", Debug.DETAIL,
											"Squelching duplicate JOIN request");
								continue;
							}
							if (Debug.on)
								Debug.println("Doorman", Debug.DETAIL,
										" Got join request for "
												+ je.getNetwork());
							// are we connected and configured?
							if (!je.getNetwork().networkName().equals("none")
									&& !je.getNetwork().networkName().equals("")) {
								if (!(sif.hasRoute() && sif.routeAvailable())) {
									tryingToConnect = true;
									Debug.println("Doorman", Debug.INFO,
											"Interface not connected.");
									// System.out.println("Pausing discovery in
									// Doorman");
									// discmgr.pause(DiscoveryControl.PHY);
									// //pause discovery since we're attempting
									// to join a network
									Debug.println("Doorman", Debug.INFO,
											"Configuring interface");
									// configure interface
									PanoplyNetworkInterface nif = sif.getNif();
									if (nif == null) {
										Debug.println("Doorman", Debug.INFO,
												"Unpausing discovery in Doorman, interface was null");
										Debug.println("Doorman", Debug.INFO,"Trying to bring interface up.");
										PanoplyNetworkInterface.upInterface(sif.ifname);
										if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyExtraEvent(
												DefaultPanoplyExtraEventTypes.PANOPLY_NET_IF_UP,
												this,						// creator
												this,						// sender
												PanoplyNetworkInterface.class,	// receiver
												PanoplyAnalyzerEvent.EVENTSTATUS_PROCESSED,
												je
												);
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
																+ je.getNetwork().networkName());
											WiFiController wf = new WiFiController(
													nif.getDisplayName());
											wf.SetWiFiParameters("foo");
											wf.setMode(WiFiController.MANAGED); // 0 is managed
											if(je.getNetwork().getWepEnabled()) {
												wf.SetWiFiParameters(je.getNetwork().networkName(), new String(je.getNetwork().getKey()));
											} else {
												wf.SetWiFiParameters(je.getNetwork().networkName(),"");
											}
											if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyExtraEvent(
													DefaultPanoplyExtraEventTypes.PANOPLY_WIFI_SETUP_FOO,
													this,						// creator
													this,						// sender
													wf,							// receiver
													PanoplyAnalyzerEvent.EVENTSTATUS_PROCESSED,
													je
													);
											
										} else if (Debug.on)
											Debug.println(
													"Doorman",
													Debug.INFO,
													"Would have set wireless SSID to "
															+ je.getNetwork().networkName());
									}
									// get or set address
									IfController ic = new IfController(
											nif.getDisplayName());
									if (configure) {
										if (Debug.on)
											Debug.println("Doorman",
													Debug.INFO, "Starting DHCP");
										// If there is an assocatiated network
										// authenticator, execute it.
										Runnable auth = je.getAuthenticator();
										if (auth != null)
											(new Thread(
													auth,
													auth.getClass().getCanonicalName())).start();
										// try to get an address
										dhcpsuccessful = false;
										dhcptries++;
										ic.startDHCP(DHCPTIMEOUT + 2000
												* dhcptries); // extend time
										if (!sif.hasRoute()) {
											Debug.println("Doorman",
													Debug.WARNING,
													"Can't get DHCP address!");
											if (dhcptries > DHCPTRYTHRESHOLD) 
												discmgr.changeToLessAggressive();
											// TODO: go into adhoc mode, to
											// discovery local peers?
											WiFiController wf = new WiFiController(
													nif.getDisplayName());
											wf.setMode(WiFiController.ADHOC);
											wf.setChan(1);
											wf.SetWiFiParameters("panoply");

											if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyExtraEvent(
													DefaultPanoplyExtraEventTypes.PANOPLY_WIFI_SETUP_PANOPLY,
													this,						// creator
													this,						// sender
													wf,							// receiver
													PanoplyAnalyzerEvent.EVENTSTATUS_PROCESSED,
													je
													);
											
											// discmgr.unpause(DiscoveryControl.PHY);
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
										esi.rebind();
										sm.rebind();
										
										if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyExtraEvent(
												DefaultPanoplyExtraEventTypes.PANOPLY_DHCP_SUCCEED,
												this,						// creator
												this,						// sender
												null,							// receiver
												PanoplyAnalyzerEvent.EVENTSTATUS_PROCESSED,
												je
												);
									} else {
										// System.out.println("Doorman: Would
										// have started DHCP");
										if (Debug.on)
											Debug.println("Doorman",
													Debug.DETAIL,
													"Would have started DHCP");
									}
								
								}
							} //end of 802.11 connectivity management
							
                            // Send an event to launch applications in the context of the current network
                            Vector appstolaunch = je.getNetwork().getApps();
                            for(int i=0;i<appstolaunch.size();i++)
                            {
                                ApplicationLaunchEvent ale = new ApplicationLaunchEvent(appstolaunch.elementAt(i).toString());
                                sendMyEvent(ale, je);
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
							// otherwise, attempt to join the sphere
							joinmgr.addOutstandingJoin(je.getNetwork()); // register
																			// the
																			// join
																			// attempt
							JoinThread jt = new JoinThread(joinmgr,
									new SphereHandle(je.getNetwork()));
							new Thread(jt,"JoinThread " + je.getNetwork().getGateway().getHostAddress()).start();
							if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyObjectCreated(jt, this, je);
							
							continue;
						}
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
					} else if ((evt.getSubTypeVal() == EventSubType.SUCCESS) || (evt.getSubTypeVal() == EventSubType.FAILURE)) {
						if (evt instanceof JoinEvent) {
							joinmgr.removeOutstandingJoin(((JoinEvent) evt).getNetwork());
						}
					}
					continue; // DOORMAN events stop at DOORMAN, do not
					// propagate
				}
			}
		}
	}

	public void discoveredSphere(SphereHandle handle) {
		// we found a sphere
	}

	public void acquiredCandidate(InetAddress ia, JoinEvent je) {
		// alert the sphere manager that we have a new candidate
		sendMyEvent(new CandidateEvent(ia, je));
	}

	public void achievedCandidateStatus(SphereHandle sh, JoinEvent response) {
		sendMyEvent(new CandidateEvent(sh));
	}

	public void queueEvent(Event evt) {
		super.queueEvent(evt);		// logging trace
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
