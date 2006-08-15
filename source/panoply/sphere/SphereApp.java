 package panoply.sphere;

import java.util.Hashtable;
import analyzer.event.AnalyzerEvent;
import panoply.apps.analyzer.PanoplyTraceLogger;
import panoply.event.Event;
import panoply.event.EventReceiver;
import panoply.network.Network;

public abstract class SphereApp extends EventReceiver {

    private AppSphereHandle localsphere;	// private so that noone use it to call queueEvent directly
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
	 * Forward an event (that is NOT created by this class) out/up to the sphere and log it
	 * @param event	the event to be sent
	 */
    /*
	public void forwardEvent (Event event) {
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventSend(event, this, localsphere);
		localsphere.queueEvent(event);
	}
	*/
	
	/**
	 * Send an event (that IS created by this class) out/up to the sphere and log it
	 * @param event the newly created event to be send out/up
	 */
	public void sendMyEvent (Event event) {
		// fixing the eventProducer
		if (event!=null) {
			event.setAppName(sphereappname);
		}
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventCreateAndSending(event, this, localsphere);
		localsphere.queueEvent(event);
	}
	
	public void sendMyEventDueToCondition(Event sendEvent, Event condEvent){
		// fixing the eventProducer
		if (sendEvent!=null) {
			sendEvent.setAppName(sphereappname);
		}
		if (PanoplyTraceLogger.on) 
			PanoplyTraceLogger.logPanoplyEventWithPreCondition(sendEvent, 
					this, this, localsphere, AnalyzerEvent.EVENTSTATUS_SENDING, condEvent);
		localsphere.queueEvent(sendEvent);		
	}
	
	/**
	 * Send an event (that IS created by this class) out/up to the sphere and log it
	 * Right now it acts exactly same way as sendMyEvent since both will flush anyway
	 * @param event the newly created event to be send out/up
	 */
	public void sendMyEventAndFlush (Event event) {
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventCreateAndSending(event, this, localsphere);
		localsphere.queueEvent(event);
		localsphere.flushEvents();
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