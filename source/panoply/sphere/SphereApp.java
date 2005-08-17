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

    public void setSphereApp(SphereApp sa) {
        sphereapp = sa;
        SpherePrefs.sphereapp = sa;
    }
 

    protected void initialize(EventReceiver er) {
        if(er instanceof SphereApp) setSphereApp((SphereApp) er);
         Network localnet = new Network("local", "lo");
        localnet.setPort(SphereAppInterface.APP_INCOMING_PORT);
        localsphere = new AppSphereHandle(localnet, er);
    }

    protected void close() {
        localsphere.shutdown();
    }

}
