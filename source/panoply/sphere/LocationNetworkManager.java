
package panoply.sphere;

import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Date;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListSelectionModel;

import panoply.event.*;
import panoply.network.IfController;
import panoply.network.Network;
import panoply.security.UCLAWLANAuthenticator;
import panoply.utils.Measurements;
import panoply.utils.debug.*;
import panoply.vouchers.VoucherManager;

import analyzer.*;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.ProtocolID;

public class LocationNetworkManager extends EventReceiver implements Runnable {
    Thread myThread;
    PriorityBlockingQueue eventQueue;
    boolean shutdown = false;
    boolean joining = false;
    SphereManager sm;

    public int netnum = -1;
    JList jl;
    static JFrame jf;
    Network selectedNetwork = null;
    final long timeFromLastNetworkSelection = 20000;    // Time window within which a user selected network will be active,
                                                        // and the user will not be promted for another choice.
	final long rescueThreshold = 30000; //# of ms to wait for rescue operations
	final long infraJoinThreshold = 30000;
    long lastNetworkSelectionTime = 0;
    
    public LocationNetworkManager(SphereManager sm) {
        this.sm = sm;
        super.setOutgoingEventHandler(sm);
        eventQueue = new PriorityBlockingQueue(100);
        myThread = new Thread(this,"LocationNetworkManager");
        myThread.start();
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
        		ProtocolID.P_LOC_NET_MAN_CREATE,
        		this,		// createdObject
        		sm, 		// creatorObject
        		sm,			// conditionEvent
        		null		// no param
        		);
    }
    
    public int[] getEventInterest() {
        return new int[] {EventType.LOCATION, EventType.CONNECTIVITY}; 
    }
    
    public String[] getUserInterest() {
        return null;
    }
    
    public void queueEvent(Event evt) {
		logEventQueued(evt);		// logging trace for analyzer
		synchronized(eventQueue) {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
		}
    }

    public void run() {
        Event evt;
        sendMyEvent(new RegistryEvent(this));
		boolean triggeredAdhoc = false;
		boolean triggeredRendezvousRescue = false;
		long rescueInitTime = -1;
		long infraJoinTime = -1;
		
        if(Debug.on) Debug.println("LocationNetworkManager",Debug.INFO,"Starting");
        while (!shutdown) {
	            evt = (Event) eventQueue.poll();
	            if (evt == null) {
	                try {
                        synchronized(eventQueue) {
                            if(eventQueue.peek() == null)
                                eventQueue.wait();
                        } //synchronization
	                } catch (InterruptedException e) {
	                
	                }
	                continue;
	            }
	            else {            	
                    if(evt.getTypeVal() == EventType.LOCATION && 
                    		((evt.getSubTypeVal()==EventSubType.UPDATE) || (evt.getSubTypeVal()==EventSubType.REFRESH))) {
                		// ANALYZER
                		if (PanoplyLogger.on){
                			// lower level causal
                			// AnalyzerPreConditionWrapperObject precondwrapper = new AnalyzerPreConditionWrapperObject(evt);				
                			// evt.removeObjectStateLayer();		// going up one layer
                			String protoid = null;
                			if (evt.getSubTypeVal()==EventSubType.REFRESH) protoid = ProtocolID.P_LOC_NET_MAN_REFRESH_PROCESSING;
                			else protoid = ProtocolID.P_LOC_NET_MAN_UPDATE_PROCESSING;
                			PanoplyLogger.logPanoplyEventProcessing(protoid, evt, this);
                		}
                		
                        String locinfo[] = (String []) evt.attachment;
                        boolean defaultdb = (sm!=null) && (sm.semanticlocationmapper!=null)
                    			&& sm.semanticlocationmapper.isDefaultDB(locinfo[2]);
                        if(Debug.on) Debug.println("LocationNetworkManager",Debug.INFO,"Got Location Update: " 
                        		+ locinfo[0]+","+locinfo[1]+","+locinfo[3]+",defaultdb="+defaultdb);
						if(joining && notRescuing(rescueInitTime)) {
							if(Debug.on) Debug.println("LocationNetworkManager",Debug.DETAIL, "Constructing join event");

                            Network net = null;
                            long elapsedTime = (new Date()).getTime() - lastNetworkSelectionTime;
                            if(elapsedTime > timeFromLastNetworkSelection) selectedNetwork = null;
                            if(selectedNetwork == null) {
                                net = checkVouchersForNetwork(((LocationEvent)evt).getObservations(),
                                        ((LocationEvent)evt).getModes());
                                if ((net == null) && defaultdb) net = setMapping(locinfo);
								if(net==null && locinfo.length>1 && locinfo[1] !=null) {
                                    net = new Network(Network.IEEE80211,locinfo[1]);
								}
                                if(net != null)
                                {
									if(Measurements.matchVoucher==0)
										Measurements.matchVoucher = System.currentTimeMillis();
                                    if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
                                    		net,		// createdObject
                                    		this, 		// creatorObject
                                    		evt			// conditionEvent
                                    		);
                                	
                                    selectedNetwork = net;
                                    lastNetworkSelectionTime = (new Date()).getTime();
                                }
                            } else net = selectedNetwork;
                            if(net!=null) { 
								System.out.println("Creating join event for infrastructure network " + net);
								JoinEvent je = new JoinEvent(net);
								if(Debug.on) Debug.println("LocationNetworkManager", Debug.DETAIL, "Generating Join Event for " + net);
								if(locinfo[1] != null && locinfo[1].equals("UCLAWLAN")) 
                                    je.setAuthenticator(new UCLAWLANAuthenticator(sm));
								
								sendMyEvent(ProtocolID.P_LOC_NET_MAN_JOIN_SPHERE, je, evt);
								//	if(locinfo[1].equals("CSD")) new CSDAuthenticator();
								joining = false;
								triggeredRendezvousRescue = false;
								infraJoinTime = System.currentTimeMillis();
								
                            }
                        } else { //not joining
							Hashtable WiFiSSIDs = ((LocationEvent) evt).getObservations();
							Hashtable WiFiModes = ((LocationEvent) evt).getModes();
							//TODO : make sure we aren't in ad hoc mode for some other reason!
							
							if(WiFiSSIDs.containsValue("prendezvous")) {
								for(String k : (Set<String>) WiFiSSIDs.keySet()) {
									if(WiFiSSIDs.get(k).equals("prendezvous")) {
										Boolean isInfra = (Boolean) WiFiModes.get(k);
										//System.out.println("Found network " + WiFiSSIDs.get(k) + " isInfra: " + isInfra);
										if(!triggeredRendezvousRescue) {
											//have we asked apps if we can rescue?
											//NO: ask applications if we can trigger rendezvous rescue mode
											if(mayEnterRescueMode(infraJoinTime)) {
												System.out.println("************************Triggering rescue mode");
												//RescueCoordinator rc = new RescueCoordinator();
												triggerRendezvousMode(evt, true);
												triggeredRendezvousRescue = true;
												rescueInitTime = System.currentTimeMillis();
											}
											//YES: see if applications have agreed to allow rendezvous rescue mode
											//if so, trigger rendezvous rescue mode
												//others may as well?
											//if not, continue
											
										}
									}
								}
							}
							
                        }
                    } else if(evt.getTypeVal() == EventType.CONNECTIVITY && evt.getSubTypeVal() == EventSubType.UPDATE) {
                        //respond to Connectivity Updates

    	            	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(evt, this);
    	            	
                        if(!(evt instanceof ConnectivityUpdate)) continue;
                        
                        //we got a SUCCESS, so stop join attempts
						ConnectivityUpdate cu = (ConnectivityUpdate) evt;
                        if(((EventSubType) evt.attachment).val == EventSubType.SUCCESS && cu.isInfrastructure()) { 
                        	joining = false;
							triggeredAdhoc = false;
                        	if(Debug.on) Debug.println("LocationNetworkManager",Debug.INFO,"Connected to infrastructure!");
							//push forward the infra join time -- we just connected
							infraJoinTime = System.currentTimeMillis();
                        }
                        //we're looking, so find a network
                        else if(((EventSubType)evt.attachment).val == EventSubType.REQUEST) { 
                        	joining = true;
                            if(Debug.on) Debug.println("LocationNetworkManager",Debug.INFO,"Got a REQUEST connectivity update");
							
							int count = cu.getCount();
							if(count>SpherePrefs.getIntProperty("LocativeNetworkManager.ConnectivityRequestsBeforeAdhoc",10)) {
								if(!triggeredAdhoc) { //if we're not in ad hoc mode
										//change to ad hoc mode 
									//IfController
									Debug.println("LocationNetworkManager",Debug.INFO,"Triggering ad hoc mode (prendezvous) from CONNECTIVITY REQUEST, count is : " + count);
									triggeredAdhoc = true;
									triggerRendezvousMode(evt,false);
								}
							}
							
                        }
                    }
	            }//event wasn't null
        } //not killed
    } //end of run

	boolean mayEnterRescueMode(long joinTime) {
		boolean samAllows = sm.sam.mayEnterRescueMode();
		if(!samAllows) return false;
		long time = System.currentTimeMillis();
		if(time-joinTime>infraJoinThreshold) return true;
		return false;
	}
	
	boolean notRescuing(long rescueTime) {
		if(rescueTime==-1) return true;
		long time = System.currentTimeMillis();
		if(time-rescueTime>rescueThreshold) return true;
		return false;
	}
	
	void triggerRendezvousMode(Event evt, boolean force) {
		Network net = new Network(Network.IEEE80211,"prendezvous");
		net.setDHCP(false);
		net.setisInfrastructure(false);
		net.setForceConfig(force);
		JoinEvent je = new JoinEvent(net);
		sendMyEvent(je, evt);
	}
	
    Network checkVouchersForNetwork(Hashtable observations, Hashtable modes) {
        Enumeration macs = observations.keys();//NPE if observations is null
        Vector<Network> nets = new Vector<Network>(0,1);
        Vector<String> usertexts = new Vector<String>(0,1);
        while(macs.hasMoreElements())
        {
            String mac = macs.nextElement().toString();
            String ess = observations.get(mac).toString();
            boolean mode = (Boolean) modes.get(mac);
            Vector netlist = VoucherManager.lookupNetworkInfoFromVoucher(mac.toLowerCase());
            if(netlist == null || netlist.size() == 0)
                netlist = VoucherManager.lookupNetworkInfoFromVoucher(mac.toUpperCase());
            for(int i=0;i<netlist.size();i++)
            {
                Vector netinfo = (Vector)(netlist.elementAt(i));
                String essid = (netinfo.elementAt(0)).toString();
                // Observed essid need not be the one we want to connect to.
                // The intended network SSID is specified in the voucher.
                /*if(!(essid.equals(ess)))
                    continue;*/
                byte[] nkey = (byte[])(netinfo.elementAt(1));
                String joinid = (netinfo.elementAt(2)).toString();
                Vector apps = (Vector)(netinfo.elementAt(3));
                String usertext = (netinfo.elementAt(4)).toString();
                Network n = null;
                if(mode)
                    n = new Network(Network.SPHERE, essid, mac, nkey);
                else
                    // Temporary placeholder; get channel info in the future
                    n = new Network(Network.SPHERE, essid, Network.DEFAULT_CHANNEL, mac, nkey);
				//Dis/en-able WEP
				if(nkey.length>0) n.setwepEnabled(true); 
				else n.setwepEnabled(false);
				
                StringTokenizer st = new StringTokenizer(joinid,":");
                String prefix = st.nextToken();
                if(prefix.equals("I"))
                {
                    try{
                        n.setGateway(InetAddress.getByName(st.nextToken()));
                        n.setPort(Integer.parseInt(st.nextToken()));
                    } catch(UnknownHostException uhe) {uhe.printStackTrace();}
                }
                else if(prefix.equals("G"))
                {
                    n.setNetworkType(Network.IEEE80211);
                    String gname = st.nextToken();
                    while(st.hasMoreTokens())
                        gname = gname + ":" + st.nextToken();
                    n.addGroup(gname);
                }
                n.setApps(apps);
                nets.addElement(n);
                if(usertext.equals(""))
                    usertext = "ESSID=" + essid + " ; MAC=" + mac;
                usertexts.addElement(usertext);
                
                if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
                		n,		// createdObject
                		this, 	// creatorObject
                		null	// conditionEvent
                		);
            }
        }
        if(nets.size() == 0)
            return null;
        else if(nets.size() == 1)
            return nets.elementAt(0);
        else
        {
            jf = new JFrame("Select an Association");
            jf.setLayout(new BorderLayout());
            JPanel choice = new JPanel();
            jl = new JList(usertexts);
            jl.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            choice.add(jl);
            jf.add(choice,BorderLayout.CENTER);
            JPanel select = new JPanel();
            JButton sel = new JButton("Select");
            sel.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent me)
                {
                    netnum = jl.getSelectedIndex();
					jf.setVisible(false);
                    jf.dispose();
                }
            });
            JButton def = new JButton("Default");
            def.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent me)
                {
                    netnum = 0;
					jf.setVisible(false);
                    jf.dispose();
                }
            });
            select.add(sel);
            select.add(def);
            jf.add(select,BorderLayout.PAGE_END);
            jf.pack();
            jf.setVisible(true);
            while(netnum < 0) {
				try {
				Thread.sleep(500);
				} catch (InterruptedException ie) {}
            }
            int retnum = netnum;
            netnum = -1;
            return nets.elementAt(retnum);
        }
    }
   
    Network setMapping(String []locinfo) {
		if(locinfo.length<1  || locinfo[1]==null) return null;
        Network net = new Network(Network.SPHERE, locinfo[1]);
        try {
        	if (locinfo[3]!=null) {
        		StringTokenizer st = new StringTokenizer (locinfo[3]);
        		if (!st.hasMoreTokens()) return null;
        		String ip = st.nextToken(":");
        		String portstr = null;
        		if (st.hasMoreTokens()) portstr = st.nextToken();
        		
                net.setGateway(InetAddress.getByName(ip));
                if (portstr != null) {
                	int port = Integer.parseInt(portstr);
                	net.setPort(port);
                }
                return net;
            } else return null;
        } catch (UnknownHostException uhe) {
            uhe.printStackTrace();
            return null;
        }
    }
    
}
