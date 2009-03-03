/*
 * Created on Feb 13, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.io.IOException;
import java.net.InetAddress;
import java.util.Vector;

import javax.net.ssl.SSLContext;

import panoply.apps.analyzer.log.CodeID;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.doorman.Doorman;
import panoply.doorman.ExternalSphereInterface;
import panoply.event.*;
import panoply.location.*;
import panoply.network.Network;
import panoply.policy.PolicyManager;
import panoply.utils.Measurements;
import panoply.utils.debug.Debug;
import panoply.vouchers.VoucherManager;



/**
 * @author kfe
 */
public class SphereManager extends EventReceiver implements Runnable {
	InternalSphereInterface isi;
	ExternalSphereInterface esi;
	EventProcessor eventprocessor;
	public RelationManager relationmanager;
	PolicyManager policymanager;
    VoucherManager vouchermanager;
    SphereCache spherecache;
	public MembershipManager membershipmanager;
	TimeWarpMonitor twmonitor;
	
    public SemanticLocationMapper semanticlocationmapper;
	LocationNetworkManager lnm;
	ComponentLauncher componentlauncher;
	
    SphereAppInterface sai;
	public SphereState ss;
	public SphereAppManager sam;
    static SphereManager spheremanager; //my handle to myself
	Thread eventprocessorthread;
	Thread saithread;
	Thread smthread; 
	public String spherename; //store the sphere's name
	public String sphereif;   //assuming single interface initially
	
	public SphereInterface netif;
	
	public SphereID sid; //my SphereID
	public char[] password = null;
	String sphereclass = null;
	Doorman doorman = null;
	public boolean dmlaunched = false;
	public boolean esibound = false;
	public SSLContext sslctx = null;
	
	protected Vector maintainedConnections = new Vector(10);

	public SphereManager(String name, String iface, char[] pass) throws SphereConfigurationException{
	    password = pass;
        spherename = name;
	    sphereif = iface;
        netif = new SphereInterface(sphereif);
	    sid = new SphereID(name);
		
        SphereID.setLocalSID(sid);
		
        eventprocessor = new EventProcessor(this);		// this event is logged inside the constructor
		//Start SphereState
		ss = new SphereState(this,SpherePrefs.getMainSphere());	// this event is logged inside the constructor
		
        isi = new InternalSphereInterface(this); //ISI launches own listener (logged in the constructor)
		
		doorman = new Doorman(this); //DM launches own listeners, ESI
		// if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(doorman, this, this);
		
        sphereclass = SpherePrefs.getProperty("SphereType");
        if(sphereclass == null) throw new SphereConfigurationException("No SphereType specified!");
        //if(sphereclass.equals("device") || sphereclass.equals("physical")) {
        
		System.out.println("Starting SphereAppInterface");
		sai = new SphereAppInterface(this);	// this event is logged inside the constructor
	    
	    Thread saithread = new Thread(sai,"SphereAppInterface");
	    saithread.start();
		
        
		while(!esibound) try {Thread.sleep(250); } catch (InterruptedException ie) {}
		sid.ip = netif.ourip;
		sid.port = esi.getPort();
		
		System.out.println("Setting SID IP to " + sid.ip.getHostAddress() +":"+sid.port);
		
		//		Create and start PolicyManager
		System.out.println("Starting Policy Manager");
        
		policymanager = new PolicyManager(this);	// this event is logged inside the constructor
		// if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(policymanager, this, this);

		
		//Create and start RelationManager
		System.out.println("Starting Relation Manager");
		relationmanager = new RelationManager(this);							// this event is logged inside the constructor

		
		//Create and start MembershipManager
		System.out.println("Starting Membership Manager");
		membershipmanager = new MembershipManager(this,relationmanager);		// this event is logged inside the constructor
		
		
        //Create and start VoucherManager
        vouchermanager = new VoucherManager(this,policymanager);		// this event is logged inside the constructor	
        
        //Create and start SphereCache
        spherecache = new SphereCache(this);							// this event is logged inside the constructor
       
		
		if(SemanticLocationMapper.YESTag.equals(
				SpherePrefs.getProperty(SemanticLocationMapper.DefaultLoadLocationModuleTag))) {
			//Create semantic location scanner
			System.out.println("Starting Location Scanner");
			SemanticLocationScanner sls = new SemanticLocationScanner(this);	// this event is logged inside the constructor
	        //Create SemanticLocationMapper
			System.out.println("Starting Location Mapper");
	        semanticlocationmapper = new SemanticLocationMapper(this);			// this event is logged inside the constructor
		    //Create LocationNetwork Manager
			System.out.println("Starting Location Network Manager");
	        lnm = new LocationNetworkManager(this);		// this event is logged inside the constructor
		}
		
		//Create TimeWarpMonitor
		twmonitor = new TimeWarpMonitor(this);	// this event is logged inside the constructor
		
		//Create ComponentLauncher
		componentlauncher = new ComponentLauncher(this);	// this event is logged inside the constructor
		Measurements.sphereUp = System.currentTimeMillis();
		//set up my local handle
		spheremanager = this;
        if(SpherePrefs.getProperty("RunLocalizationMeasurements") != null)
        {
            if(SpherePrefs.getProperty("RunLocalizationMeasurements").equals("yes"))
            {
                System.out.println("Starting Localization Accuracy Measurements");
                semanticlocationmapper.measureLocalization();
            }
        }
        String negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
        {
            java.io.File marker = new java.io.File("semaphore");
            try{if(!marker.exists())
            	marker.createNewFile();} catch(IOException ioe) {ioe.printStackTrace();}
        }
	}
	
	public String[] extractSphereInterest(SphereHandle sh) {
		return eventprocessor.extractSphereInterest(sh);
	}
	
	public String[] getSphereInterest() {
		return eventprocessor.getAppInterest();
	}
	
	public void queueEvent(Event evt) {
		if (logEventQueued(evt)){
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
					CodeID.P_SPHERE_MANAGER_02,			// protocolID
					evt,			// analyzerEventInterface
					this, 			// sender
					eventprocessor,	// receiver
					null			// condition
					);
			eventprocessor.queueEvent(evt);
		}
	}

	public Network getESInet() {
		return esi.getEsinet();
	}
	
	public Network getISInet() {
		return isi.getISInet();
	}
	
	public boolean hasActiveHandle(Network net) {
		return relationmanager.hasActiveHandle(net);
	}
	
	public void run() {
		if(Debug.on) Debug.println("SphereManager",Debug.INFO,"running");
		Vector relations;
		Vector implicitMaintained;
		Vector outstandingjoins = new Vector(10);
		while(true) {
			
			//check with the Doorman to see if we have connectivity
			if(doorman.hasConnection()) {
				
				//if so, check our current connections
				//against our "maintained" connections
				
				//first, check explicitly maintained connections
				relations = relationmanager.getParents();
				
				
				
				//special case -- relation size is zero!
				if(relations.size() == 0 && maintainedConnections.size()>0) { //need to add all maintained connections!

					if(Debug.on) Debug.println("SphereManager",Debug.DETAIL," (relations are zero) maintained connection disconnected");
					for(int i = 0;i<maintainedConnections.size();i++)  {
						Network nw = (Network) maintainedConnections.elementAt(i);
						System.out.println("Queuing JE for " + nw);
						JoinEvent je = new JoinEvent(nw);
						if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
								null, je, this, nw, null);
						queueEvent(je);
					
					}
				} else
					for(int i  = 0;i<maintainedConnections.size();i++) {
						for(int j = 0;j<relations.size();j++) {
							SphereHandle sh = (SphereHandle) relations.elementAt(j);
							Network net = (Network) maintainedConnections.elementAt(i);
							if(sh.getExternal()!=null) 
								if(sh.getExternal().equals(net)) {
									break;
								}
							
							if(j == (relations.size()-1)) {
								if(Debug.on) Debug.println("SphereManager",Debug.INFO," maintained connection disconnected, reconnecting " + ((Network) maintainedConnections.elementAt(i)));
								queueEvent(new JoinEvent((Network) maintainedConnections.elementAt(i)));
								for(int k = 0;k<relations.size();k++) {
									SphereHandle sha = (SphereHandle) relations.elementAt(k);
									Network netw = (Network) maintainedConnections.elementAt(i);
									/*
									 if(Debug.on)  { Debug.println("Relation : " + sha.getExternal());
											Debug.println(" 	does not match : " + netw);
									}*/
								}
									

							}
						}
					}
				//and then those corresponding to observables
				//location -- based on maps/beacons/etc			
				{}
				
			} 
			//if not, wait until we have connectivity
			try {
				Thread.sleep(3000); 
			} catch (InterruptedException ie) { ie.printStackTrace(); }
		}
		
	}
	
	public void sendNegotiationEvent(Event evt) {
		if(evt.attachment == null)
        {
            String dest = ((PolicyEvent)evt).coreMessage().getDst();
            dest = dest.substring(1,dest.length()-1);
            SphereID destID = new SphereID(dest.trim(),true);
			relationmanager.queueNegEvent(destID,evt);
        }
		else
		{
			ISISession isis = (ISISession)(evt.attachment);
			evt.attachment = null;
            while(!isis.queueReadyForNegotiation)
                Thread.yield();
            synchronized(isis.negEventQueue)
            {
                isis.negEventQueue.offer(evt);
                isis.negEventQueue.notifyAll();
            }
		}
	}
	
	public boolean hasConnection(InetAddress addr) {
		
		return false;
	}
	
	
	public void addMaintainedConnection(Network net) {
		maintainedConnections.add(net);
		
	}
	
	public void removeMaintainedConnection(Network net) {
		if(maintainedConnections.contains(net)) {
			boolean removed = maintainedConnections.remove(net);
			if(Debug.on) Debug.println("SphereManager",Debug.INFO,"Removing maintained connection " + net + "-->" + removed);
		} else {
			if(Debug.on) Debug.println("SphereManager",Debug.INFO,"Tried to remove maintained connection " + net + ", but not present in vector");
		}
	}
	
	//get a handle to the current sphere manager
	public static SphereManager getSphereManager() {
		return spheremanager;
	}
	@Override
	public int[] getEventInterest() {
		// TODO Auto-generated method stub
		return null;
	}
	
	@Override
	public String[] getUserInterest() {
		// TODO Auto-generated method stub
		return null;
	}

	public boolean hasConnection() {
		return doorman.hasConnection();
	}

	public void rebind() {
		isi.rebind();
	}
	
	public void setEsi(ExternalSphereInterface esi) {
		this.esi = esi;
	}
}
