package panoply.sphere;

import panoply.event.EventReceiver;
import panoply.network.Network;

public abstract class SphereApp extends EventReceiver {

    public static AppSphereHandle localsphere;
    public static SphereApp sphereapp;
	public static String sphereappname = null;
    SpherePrefs sp;
	
    public SphereApp() {
		super();
		sp = SpherePrefs.getInstance();
    }
	
	
    public SphereApp(String [] args) {
    	super();
		sp = SpherePrefs.getInstance();
    }
    // static method to return the current instance of the SphereApplication
    public static SphereApp getSphereApp() {
        return sphereapp;
    }
    
	public static void setAppName(String name) {
		sphereappname = name;
	}
	
	public String getAppName() {
		return sphereappname;
	}
    //set the sphereApp instance
    public static void setSphereApp(SphereApp sa) {
        sphereapp = sa;
        SpherePrefs.setSphereApp(sa);
    }
 
	//get the local SphereID
	
	public SphereID getLocalSphereID() {
		return localsphere.getLocalsphereid();
	}
    //initialize the new Sphere Application, setting up the AppSphereHandle and network
    protected void initialize(EventReceiver er) {
        if(er instanceof SphereApp) setSphereApp((SphereApp) er);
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
	
	 //provide default implementations to satisfy EventReceiver interface
	 //these should not be called
	 public int [] getEventInterest() { return null; }

	 public String[] getUserInterest() { return null; }

}