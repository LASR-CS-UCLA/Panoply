/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;



import panoply.event.*;
import panoply.event.scopes.TtlEventScope;
import panoply.event.scopes.TypeSeeking;
import panoply.iface.*;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereHandle;
import panoply.sphere.SpherePrefs;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class MediaRemote extends SphereApp {

    EventReceiver er;
    String []commands = {"play", "pause", "back", "forward" };
    SpherePrefs sp;
    
    public MediaRemote() {
        super();
        initialize(this);
        System.out.println("MediaRemote: registering interface");
		sp = SpherePrefs.getInstance();
        sp.registerAppInterface(commands, this);
		setAppName("MediaRemote");
        
    }
	
	 public MediaRemote(String args[]) {
	        super();
	        initialize(this);
	        System.out.println("MediaRemote: registering interface");
			sp = SpherePrefs.getInstance();
	        sp.registerAppInterface(commands, this);
			setAppName("MediaRemote");
	        
	    }
    public void start() {
        Event evt = new Event();
        evt.setType(EventType.APPLICATION);
        evt.setSubType(EventSubType.START);
        evt.setUserType(new String("MediaControl"));
        sendMyEventAndFlush (evt);
    }

    public void stop() {
        Event evt = new Event();
        evt.setType(EventType.APPLICATION);
        evt.setSubType(EventSubType.STOP);
        evt.setUserType(new String("MediaControl"));
        sendMyEventAndFlush (evt);
    }
    public void back() {
        Event evt = new Event();
        evt.setType(EventType.APPLICATION);
        evt.setSubType(EventSubType.BACK);
        evt.setUserType(new String("MediaControl"));
        sendMyEventAndFlush (evt);
    }

    public void forward() {
        Event evt = new Event();
        evt.setType(EventType.APPLICATION);
        evt.setSubType(EventSubType.FORWARD);
        evt.setUserType(new String("MediaControl"));
		int []transitTypes = new int[] { SphereHandle.LOCATION_SPHERE,SphereHandle.DEVICE_SPHERE} ;
		evt.setScope(new TypeSeeking(SphereHandle.LOCATION_SPHERE,transitTypes));
        sendMyEventAndFlush (evt);
    }

    public void executeCommand(String s) {
        if(s.equals("play")) {
            start();
        }
        else if(s.equals("pause")) {
            stop();
        }
        else if(s.equals("back")) {
            back();
        }
        else if(s.equals("forward")) {
            forward();
        }
    }
    
    public static void main(String args[]) {
        MediaRemote ta = new MediaRemote(args);
        for(int i = 0;i<args.length; i++)
            System.out.println(args[i]);
        Interface.createAndStart();
    }
    public void run() {
        //Interface.createAndStart();
    }

	public void queueEvent(Event evt) { };    
}
