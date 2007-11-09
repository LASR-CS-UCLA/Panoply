package panoply.apps;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.net.InetAddress;
import java.rmi.dgc.VMID;
import java.util.Hashtable;
import java.util.StringTokenizer;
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
import panoply.event.MembershipQueryEvent;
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
import panoply.apps.analyzer.log.PanoplyLogger;



public class LocoSocialLock extends panoply.sphere.SphereApp implements Runnable{
	
	static String ModuleName = "LocoSocialLock";
	
	
	//Location change state
	boolean changingLocation = false;
	String currentLocation = "";
	String currentLocationAddr = null;
	String targetLocation = null;
	Vector<String> wrongLocations = new Vector<String>();
	SphereID[] pathToSS = null;
	
	//instance control state
	static int MAXINST = 1;
	static int NUMINST = 0;

	
	LinkedBlockingQueue queue = new LinkedBlockingQueue();
	boolean amILeader = false;
	String mySocToken = null;
	String mySocSphere = null;
	boolean connectedToSS = false;
	String unlockScript = null;
	String lockScript = null;
	String databaseName = null;
	boolean locked = true;
	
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
		}, new String[] {"LockUpdate"});            
        sendMyEvent (new RegistryEvent(ed));
		
		//Grab name of leader from properties
		mySocToken = SpherePrefs.getProperty("LocoSocialLockLeader");
		if(mySocToken==null) {
			System.err.println("LocoSocialLock needs a property for LocoSocialLockLeader");
			System.exit(0);
		}
		
		//Grab address of social sphere from properties
		mySocSphere = SpherePrefs.getProperty("LocoSocialLockSphere");
		if(mySocSphere==null) {
			System.err.println("LocoSocialLock needs a property for LocoSocialLockSphere");
			System.exit(0);
		}
		
		//Request maintained connection to social sphere
		MaintainedJoinEvent mje = new MaintainedJoinEvent(new Network(mySocSphere));
		sendMyEvent(mje);
		
		//Am I the leader? 
		if(sphereapp.getLocalSphereID().getReadablename().equals(mySocToken))
			amILeader = true;
		if(amILeader) System.out.println("I am the leader.");
		else System.out.println("I am not the leader.");
		
		//Get my static location, if there is one
		String staticLoc = SpherePrefs.getProperty("StaticLocation");
		if(staticLoc!=null) currentLocation = staticLoc;
		
		//Grab lock, unlock scripts from prefs
		unlockScript = SpherePrefs.getProperty("LocoSocialLockUnlockScript");
		lockScript = SpherePrefs.getProperty("LocoSocialLockLockScript");
		if(unlockScript == null) System.err.println("No unlock script! continuing...");
		if(lockScript == null) System.err.println("No lock script! continuing...");
		
		databaseName = SpherePrefs.getProperty("LocationMapperDefaultDBName",null);
		if(databaseName ==null) System.err.println("No default Location database name!");
        
        // Read appropriate map based on device type
        if(databaseName != null)
        {
            StringTokenizer dbst = new StringTokenizer(databaseName,",");
            String devType = SpherePrefs.getProperty("DeviceType","Unknown");
            String first = "";
            while(dbst.hasMoreTokens())
            {
                String dtype = dbst.nextToken();
                if(!dbst.hasMoreTokens())
                    break;
                String mapname = dbst.nextToken();
                if(!first.equals(""))
                    first = mapname;
                if(dtype.equals(devType))
                {
                    databaseName = mapname;
                    break;
                }
            }
            if(!first.equals(""))
                databaseName = first;
            if(databaseName ==null) System.err.println("No default Location database name!");
        }

        Thread t = new Thread(this,"LocoSocialLock");
		t.start();
	}
	
	public static void main(String args[]) {
		LocoSocialLock lsl = new LocoSocialLock();
		/*lsl.runLockScript();
		try {Thread.sleep(10000);} catch (Exception e) {}
		lsl.runUnlockScript();*/
		
	}
	
    public int [] getEventInterest() { 
        return new int[] {EventType.APPLICATION};
    }
    public String[] getUserInterest() { 
	     return null;   
    }
	
	public void run() {
		//run a MQE to determine our sphere membership
		MembershipQueryEvent mqe = new MembershipQueryEvent();
        sendMyEvent(mqe);

		//if we're connected to our social sphere, grab a path object to it
		while(true) {
				Event evt = (Event) queue.poll();
				if(evt == null) {
					try {
                        synchronized(queue) {
                            if(queue.peek() == null)
                                queue.wait();
                        }
					} catch(InterruptedException ie) {}
				} else {
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(evt, this);
					
					//watch membership events to determine when we connect/disconnect from
					//our social sphere of interest
					if(evt.getTypeVal() == EventType.MEMBERSHIP) {
						//if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handling membership event");
						handleMembershipRegistryEvent(evt);
						//if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handled membership event");
					}
					//location events determine when we send lock/unlock events
					else if (evt.getTypeVal() == EventType.LOCATION) {
						//if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handling location event");
						handleLocationEvent((LocationEvent) evt);
						//if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Handled location event");
					}
					else if (evt.getTypeVal() == EventType.APPLICATION && evt.getUserType().equals("LockUpdate")) {
						processLockUpdate(evt);
					}
				}
		}
	}

	@Override
	public void queueEvent(Event evt) {
		logEventQueued(evt);		// logging trace for analyzer
		synchronized(queue) {
			queue.offer(evt);
			queue.notifyAll();
		}
	}
	
	public void handleMembershipRegistryEvent(Event evt) {
		
		//Received a response from a MQE
		if(evt.getSubTypeVal() == EventSubType.RESPONSE) {	
			SphereHandle [][]relations = (SphereHandle[][]) evt.attachment;
				for(int j = 0; j<relations[0].length; j++) { 
					if(relations[0][j].getExternal()!=null) {
						InetAddress addr = relations[0][j].getExternal().getGateway();
						int port = relations[0][j].getExternal().getPort();
						
						if((addr.getHostName()+":"+port).equals(mySocSphere)) {
							connectedToSS = true;
							pathToSS = new SphereID[1];
							pathToSS[0] = relations[0][j].getSphereid();
						}
						
					}
				}
				return;
		}
		System.out.println(evt);
		//SphereHandle sh = (SphereHandle) evt.attachment;
		
	} 
	
			
	
	/*
	 * Handle location events sending by the sphere (semantic location mapper)
	 * When location changes, register with new SPLA
	 * 
	 */
	protected void handleLocationEvent(LocationEvent event) {		
		if ((event.getSubTypeVal()==EventSubType.UPDATE) || 
				(event.getSubTypeVal()==EventSubType.REFRESH)) {
			String locinfo[] = (String []) event.attachment;
			
			if (databaseName.equals(locinfo[2])) {
				System.out.println("Event from my DB " + locinfo[2]);	
				// this location event is for my application map
				if(!currentLocation.equals(locinfo[0])) {
					
					System.out.println("New loc  " + locinfo[0] + " doesn't equal old " + currentLocation);
					handleNewLocation (event);
				}
				if (event.getSubTypeVal()==EventSubType.UPDATE) handleNewLocation (event);
			}
		}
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
		
		//TESTING
		//if(pathToSS!=null) sendLockUpdateEvent("SP_LASR_D");
		
		//System.out.println(pathToSS);
		if(locinfo[0]==null || locinfo[0].equals("TheVoid")) {
			currentLocation = "TheVoid";
			return; //NO location
		}
	
		if(amILeader && pathToSS!=null)  {
			System.out.println("Sending lock update event");
			sendLockUpdateEvent(locinfo[0]);
			currentLocation = locinfo[0];
		} else {
			System.out.println(amILeader+","+pathToSS);
		}
		
	}
	
	protected void processLockUpdate(Event evt) {
		LockUpdateEvent lue = (LockUpdateEvent) evt;
		if(currentLocation == null) return;
		
		//TODO :verify that LUE arrived from correct path
		//Only from the correct social sphere
		
		Vector<SphereID> luePath = lue.getPath();
		for(SphereID sid : luePath) {
			System.out.println(sid);
		}
		
		if(lue.relevantLocation.equals(currentLocation)) {
			//Debug.println(ModuleName,Debug.INFO,"Location is relevant, unlocking");
			System.out.println("Location is relevant, unlocking");
			if(locked)
				runUnlockScript();
			//record ID of sender
			//watch for unregister of sender
		}
		else if(!locked) {
			System.out.println("Location is relevant, locking");
			Debug.println(ModuleName,Debug.INFO,"Token is in other location, locking");
			runLockScript();
		}
		
	}
	
	protected void sendLockUpdateEvent(String location) {
		LockUpdateEvent LUE = new LockUpdateEvent(location);
		if (PanoplyLogger.on) {
			PanoplyLogger.logPanoplyObjectCreated(LUE, this, null);
		}
		System.out.println("Sending location "  + location);
		System.out.println(pathToSS);
		DirectedEvent de = new DirectedEvent(LUE,pathToSS);
		if (PanoplyLogger.on) {
			PanoplyLogger.logPanoplyObjectCreated(de, this, LUE);
		}
		sendMyEvent(de);
	}
	
	/**
	 * runUnlockScript
	 */
	
	
	public void runUnlockScript() {
		Runtime rt = Runtime.getRuntime();
		System.out.println("Unlocking");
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
		locked = false;
	}
	
	
	/**
	* runLockScript
	*/
	
	public void runLockScript() {
		Runtime rt = Runtime.getRuntime();
		System.out.println("Locking");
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
		locked = true;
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

class LockUpdateEvent extends Event {
	/**
	 * 
	 */
	private static final long serialVersionUID = 3258416148675899702L;
	String relevantLocation = null;
	public LockUpdateEvent(String location) {
		super(new EventType(EventType.APPLICATION),"LockUpdate");
		relevantLocation = location;
		
	}
}
