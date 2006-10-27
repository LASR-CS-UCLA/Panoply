package panoply.apps;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.rmi.dgc.VMID;
import java.util.Hashtable;
import java.util.Vector;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.AddLocationDBEvent;
import panoply.event.DirectedEvent;
import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.JoinEvent;
import panoply.event.LocationEvent;
import panoply.event.MaintainedJoinEvent;
import panoply.event.PairedEvent;
import panoply.event.RegistryEvent;
import panoply.event.scopes.TtlEventScope;
import panoply.location.RawTextDatabase;
import panoply.location.SemanticLocationMapper;
import panoply.network.Network;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.*;

import panoply.apps.analyzer.*;



public class LocoSocialLock extends panoply.sphere.SphereApp implements Runnable{
	
	static String ModuleName = "LocoSocialLock";
	
	
	//Location change state
	boolean changingLocation = false;
	String currentLocation = null;
	String currentLocationAddr = null;
	String targetLocation = null;
	Vector<String> wrongLocations = new Vector<String>();
	
	//instance control state
	static int MAXINST = 1;
	static int NUMINST = 0;

	public static VMID spudaID = new VMID();		// unique ID of this Logger run
	boolean isAttachedWithMaster = false;
	LinkedBlockingQueue queue = new LinkedBlockingQueue();
	boolean amileader = false;
	String mySocToken = null;
	String unlockScript = null;
	String lockScript = null;
	/**
	 * @param args
	 */
	public LocoSocialLock() {
		super();
        initialize(this);
        setSphereApp(this);
        setAppName(ModuleName);
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
		
        //Register for interesting events
		EventMatcher ed = EventMatcher.createEventMatcher(new int[] {
				EventType.LOCATION,EventType.MEMBERSHIP
		}, null);            
        sendMyEvent (new RegistryEvent(ed));
		
		//Grab name of leader from properties
		mySocToken = SpherePrefs.getProperty("LocoSocialLockLeader");
		if(mySocToken==null) {
			System.err.println("LocoSocialLock needs a property for LocoSocialLockLeader");
			System.exit(0);
		}
		
		//Grab address of social sphere from properties
		String mySocSphere = SpherePrefs.getProperty("LocoSocialLockSphere");
		if(mySocSphere==null) {
			System.err.println("LocoSocialLock needs a property for LocoSocialLockSphere");
			System.exit(0);
		}
		
		//Request maintained connection to social sphere
		MaintainedJoinEvent mje = new MaintainedJoinEvent(new Network(mySocSphere));
		sendMyEvent(mje);
		
		//Am I the leader? 
		
		
		//Get my static location, if there is one
		currentLocation = SpherePrefs.getProperty("StaticLocation");
		
		//Grab lock, unlock scripts from prefs
		unlockScript = SpherePrefs.getProperty("LocoSocialLockUnlockScript");
		lockScript = SpherePrefs.getProperty("LocoSocialLockLockScript");
		if(unlockScript == null) System.err.println("No unlock script! continuing...");
		if(lockScript == null) System.err.println("No lock script! continuing...");
		
		Thread t = new Thread(this,"LocoSocialLock");
		t.start();
	}
	
	public static void main(String args[]) {
		LocoSocialLock lsl = new LocoSocialLock();
		lsl.runLockScript();
		try {Thread.sleep(10000);} catch (Exception e) {}
		lsl.runUnlockScript();
		
	}
	
    public int [] getEventInterest() { 
        return new int[] {EventType.APPLICATION};
    }
    public String[] getUserInterest() { 
	     return null;   
    }
	
	public void run() {
		
	}

	@Override
	public void queueEvent(Event evt) {
		super.queueEvent(evt);	// logging trace
		synchronized(queue) {
			queue.offer(evt);
			queue.notifyAll();
		}
	}
	
	public void handleMembershipRegistryEvent(Event evt) {
		SphereHandle sh = (SphereHandle) evt.attachment;
		
		//TODO: verify that this is a smart party location
		if(sh.getType()==EventReceiver.LOCATION_SPHERE) {
			String candidate = (sh.getExternal().getGateway().getHostName()) +":"+ (sh.getExternal().getPort());
		
			System.out.print(getLocalSphereID() + ": Just attached to location " + candidate);
			System.out.println(", currentLocAddr " + currentLocationAddr);
			isAttachedWithMaster = true;
			
			if(candidate.equals(targetLocation) && !candidate.equals(currentLocationAddr)  ) {
				Event disconnect = new Event();
				disconnect.setType(EventType.MEMBERSHIP);
				disconnect.setSubType(EventSubType.STOP);
				disconnect.setAttachment(currentLocation);
				sendMyEvent(disconnect, evt);
				System.out.println(getLocalSphereID() + ": Requesting disconnect from " + currentLocation);
				currentLocation = sh.getSphereid().getReadablename();
				currentLocationAddr = candidate;
			} else if(wrongLocations.contains(candidate)) {
				Event disconnect = new Event();
				disconnect.setType(EventType.MEMBERSHIP);
				disconnect.setSubType(EventSubType.STOP);
				disconnect.setAttachment(sh.getSphereid().getReadablename());
				sendMyEvent(disconnect, evt);
				System.out.println(getLocalSphereID() + ": Requesting disconnect from " + sh.getSphereid().getReadablename());
			}
		}
		
	}
	
/*	public void requestMap() {
		Event newEvent = new Event ();
		newEvent.setType(EventType.APPLICATION);
		newEvent.setSubType(EventSubType.QUERY);
        newEvent.setUserType(SmartPartyMasterApplication.UPDATEDB_EVENT);
        newEvent.setAttachment(spudaID.toString());
		        
        sendMyEvent (newEvent);
		if(Debug.on) {
			Debug.println(ModuleName, Debug.INFO, "Requesting map from master");
			System.out.println("Requesting map from master "+(System.currentTimeMillis()-lastMapQuerry));
		}
        lastMapQuerry = System.currentTimeMillis();
	}*/
	
	/*
	 * Handle location events sending by the sphere (semantic location mapper)
	 * When location changes, register with new SPLA
	 * 
	 */
	protected void handleLocationEvent(LocationEvent event) {
	/*	if (databaseName==null) return;	// i haven't request for any DB
		
		if ((event.getSubTypeVal()==EventSubType.UPDATE) || 
				(event.getSubTypeVal()==EventSubType.REFRESH)) {
			String locinfo[] = (String []) event.attachment;
			if (databaseName.equals(locinfo[2])) {
				// this location event is for my application map
				//if(!currentLocation.equals(locinfo[3])) handleNewLocation (event);
				if (event.getSubTypeVal()==EventSubType.UPDATE) handleNewLocation (event);
			}
		}*/
	}
	
	//TODO: handle two new locations in quick succession
	
	/*
	 * Detected a new location, register with SPLA
	 * PRE: event is a LOCATION event
	 */
	protected void handleNewLocation (LocationEvent event) {
		// register with SPLA???
		//disconnect from last party location 
		//connect to new party location, as specified by map
		String locinfo[] = (String []) event.attachment;
		if (Debug.on) Debug.print(ModuleName, Debug.DETAIL, "Receiving new location "+locinfo[0]+" "+locinfo[1]+" " +locinfo[2] + " " +locinfo[3]);	
		if(locinfo[3]==null) return; //NO location
		//TODO: fix this to do something more intelligent
		
		if(!locinfo[3].equals(currentLocationAddr) && !locinfo[3].equals(targetLocation)) {
			
			System.out.println(getLocalSphereID() + ": Submitting Join Event " + locinfo[3] + "," + currentLocationAddr + ","+targetLocation);
			sendMyEvent(new JoinEvent(new Network(locinfo[3])), event);
			
			if(currentLocationAddr!=targetLocation) wrongLocations.add(targetLocation);
			targetLocation = locinfo[3];
		}
	}
	
	
	/**
	 * runUnlockScript
	 */
	
	
	public void runUnlockScript() {
		Runtime rt = Runtime.getRuntime();
		//System.out.println("Locking");
		try {
			Process p = rt.exec(unlockScript);
			p.waitFor();
			BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
			while(br.ready()) {
				System.out.println(br.readLine());
			}
		} catch (Exception ie) {
			ie.printStackTrace();
		}
	}
	
	
	/**
	* runLockScript
	*/
	
	public void runLockScript() {
		Runtime rt = Runtime.getRuntime();
		//System.out.println("Locking");
		try {
			Process p = rt.exec(lockScript);
			p.waitFor();
			BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
			while(br.ready()) {
				System.out.println(br.readLine());
			}
		} catch (Exception ie) {
			ie.printStackTrace();
		}
	}
	
	
	/****
	 * Instance control
	 */
	
	@Override
	public int getAppLimit() {
		return MAXINST;
	}
	
	@Override 
	public int getNumAppInstances() {
		return NUMINST;
	}
	
	@Override 
	public void incrementAppInstances() {
		NUMINST++;
	}
	
}
