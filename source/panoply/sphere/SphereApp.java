 package panoply.sphere;

import java.util.*;
import analyzer.*;
import analyzer.object.AnalyzerObject;
import panoply.apps.analyzer.event.*;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.CodeID;
import panoply.event.Event;
import panoply.event.EventReceiver;
import panoply.network.Network;

public abstract class SphereApp extends EventReceiver {
	/*
	 * must call setOutgoingEventHandler if change the localsphere
	 */
    private AppSphereHandle localsphere;	// private so that noone can change or use it
    
    public SphereApp sphereapp;
	public String sphereappname = "";
    SpherePrefs sp;
	SphereID appID;
	
	public static Hashtable<String,int[]> limits =new Hashtable<String,int[]>();

	
    public SphereApp() {
		super();
		sp = SpherePrefs.getInstance();
		String name = (this.getClass().getName());
		limits.put(name,new int[] {this.getAppLimit(),this.getNumAppInstances()+1});
		incrementAppInstances();
			
	}
	
	
	/**
	 * Send an event (that IS created by this class) out/up to the sphere and log it
	 * @param event the newly created event to be send out/up
	 */
	public PanoplyAnalyzerEvent sendMyEvent (Event event) {
		// fixing the eventProducer
		if (event!=null) {
			event.setAppName(sphereappname);
		}
		return super.sendMyEvent(CodeID.P_SPHERE_APP_SEND, event, null, false);
	}
	
	public PanoplyAnalyzerEvent sendMyEvent(Event sendEvent, AnalyzerObject condEvent){
		// fixing the eventProducer
		if (sendEvent!=null) {
			sendEvent.setAppName(sphereappname);
		}
		return super.sendMyEvent(CodeID.P_SPHERE_APP_SEND, sendEvent, condEvent, false);		
	}
	
	public PanoplyAnalyzerEvent sendMyEvent(Event sendEvent, 
			AnalyzerObject condEvent, boolean addlayer){
		// fixing the eventProducer
		if (sendEvent!=null) {
			sendEvent.setAppName(sphereappname);
		}
		System.out.println("WARNING: shouldn't call this method directly");
		Thread.dumpStack();
		return super.sendMyEvent(CodeID.P_SPHERE_APP_SEND, sendEvent, condEvent, addlayer);		
	}
	
	public PanoplyAnalyzerEvent sendMyEvent(String protocolID, Event sendEvent, 
			AnalyzerObject condEvent, boolean addlayer){
		return sendMyEvent(sendEvent, condEvent, addlayer);
	}
	
	
	/**
	 * Send an event (that IS created by this class) out/up to the sphere and log it
	 * Right now it acts exactly same way as sendMyEvent since both will flush anyway
	 * @param event the newly created event to be send out/up
	 */
	public void sendMyEventAndFlush (Event event) {
		sendMyEvent(event);
	}
	
	public boolean mayEnterRescueMode() {
		return true;
	}
	
	
	public void shutdownSphere () {
		localsphere.shutdown();
	}
	
    // static method to return the current instance of the SphereApplication
    public SphereApp getSphereApp() {
        return sphereapp;
    }
    
	public void setAppName(String name) {
		sphereappname = name;
		appID = new SphereID(sphereappname);
	}
	
	public String getAppName() {
		return sphereappname;
	}
    
	//set the sphereApp instance
    public void setSphereApp(SphereApp sa) {
        sphereapp = sa;
        SpherePrefs.setSphereApp(sa); //what happens if running in a sphere
									  //and we have multiple sphere applications?
	}
 
	//get the local SphereID
	public SphereID getLocalSphereID() {
			return localsphere.getLocalsphereid();
	}
	
    //initialize the new Sphere Application, setting up the AppSphereHandle and network
    protected void initialize(SphereApp er) {
			setSphereApp(er);       
	        Network localnet = new Network("local", "lo");
	        localnet.setPort(SphereAppInterface.APP_INCOMING_PORT);
	        localsphere = new AppSphereHandle(localnet, er);
	        setOutgoingEventHandler(localsphere);
	        if (PanoplyLogger.on){
	        	PanoplyLogger.logPanoplyObjectAssociated(
	        			CodeID.P_SPHERE_APP_ASSOCIATE_SPHEREID,	// protocolID
						this,										// sourceObject
						localsphere.getLocalsphereid(),				// destObject
						null										// conditionEvent
						);
	        }
    }
    
    //initialize the new Sphere Application, setting up the AppSphereHandle, network, and port
    protected void initialize(SphereApp er, int port) {
            setSphereApp(er);       
            Network localnet = new Network("local", "lo");
            localnet.setPort(port);
            localsphere = new AppSphereHandle(localnet, er);
            setOutgoingEventHandler(localsphere);
	        if (PanoplyLogger.on){
	        	PanoplyLogger.logPanoplyObjectAssociated(
	        			CodeID.P_SPHERE_APP_ASSOCIATE_SPHEREID,	// protocolID
						this,										// sourceObject
						localsphere.getLocalsphereid(),				// destObject
						null										// conditionEvent
						);
	        }
    }
    
    protected void close() {
        localsphere.shutdown();
    }

    //Applications register their interface with SpherePrefs
    //The interface calls executeCommand on the app when a matching command is delivered to the interface.
    public void executeCommand(String cmd) {
        
    }
	
	public SphereID getAppID() {
		assert(sphereappname!=null);
		assert(appID!=null);
		return appID;
	}
	
	
	
	 //provide default implementations to satisfy EventReceiver interface
	 //these should not be called
	 public int [] getEventInterest() { return null; }

	 public String[] getUserInterest() { return null; }
	
	 protected void overrideProducerReset() {
		 localsphere.overrideProducerReset = true;
	 }
	 
	 /*******************
	  * Override this function to limit application creation
	  * @return
	  */
	 public int getAppLimit() {
		 return 1;
	 }
	 
	 /*******************
	  * Override this function to limit application creation
	  * @return
	  */
	 public int getNumAppInstances() {
		 return 0;
	 }
	 
	 /*******************
	  * Override this function to limit application creation
	  * @return
	  */
	 public void incrementAppInstances() { }
}