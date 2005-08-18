package panoply.sphere;

import panoply.event.EventReceiver;
import panoply.network.Network;

public abstract class SphereApp extends SpherePrefs {

    public static AppSphereHandle localsphere;
    public static SphereApp sphereapp;
    
    public SphereApp() {
    	
    }
    public SphereApp(String [] args) {
        super(args);
    }
    // static method to return the current instance of the SphereApplication
    public static SphereApp getSphereApp() {
        return sphereapp;
    }
    
    //set the sphereApp instance
    public static void setSphereApp(SphereApp sa) {
        sphereapp = sa;
        SpherePrefs.sphereapp = sa;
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
}
