/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;


import panoply.event.*;
import panoply.event.scopes.OnlyOnePathScope;
import panoply.event.scopes.TtlEventScope;
import panoply.iface.*;
import panoply.sphere.SphereApp;
import panoply.sphere.SpherePrefs;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class X10Remote extends SphereApp  {
    String []commands = {"on", "off","dim"};
    SpherePrefs sp;
    
	public X10Remote() {
        super();
        initialize(this);
		System.out.println("Registering X10 controller");
        setAppName("X10Remote");
		sp = SpherePrefs.getInstance();
		sp.registerAppInterface(commands, this);
		
    }
    
	
    public X10Remote(String args[]) {
        super();
        initialize(this);
		System.out.println("Registering X10 controller");
        setAppName("X10Remote");
		sp = SpherePrefs.getInstance();
		sp.registerAppInterface(commands, this);
		if(args.length==1) {
			if(args[0].equals("on")) {
				start(args[1]);
				System.exit(0);
			}
			else if(args[0].equals("off")) {
				stop(args[1]);
				System.exit(0);
			}
		} else if(args.length==2) {
			
		}
    }
    
    
    public void start(String code) {
        Event evt = new Event();
        evt.setType(EventType.APPLICATION);
        evt.setSubType(BottleRocketController.ON);
        evt.setUserType(new String("BottleRocketControl"));
		
		evt.setAttachment(code);
		evt.setScope(new OnlyOnePathScope());
        localsphere.queueEvent(evt);
        
        localsphere.flushEvents();
    }

    public void stop(String code) {
        Event evt = new Event();
        evt.setType(EventType.APPLICATION);
        evt.setSubType(BottleRocketController.OFF);
        evt.setUserType(new String("BottleRocketControl"));
		evt.setAttachment(code);
        localsphere.queueEvent(evt);
        localsphere.flushEvents();
    }

    public void executeCommand(String s) {
        if(s.startsWith("on")) {
            start(s.replaceFirst("on","").trim());
        }
        else if(s.startsWith("off")) {
            stop(s.replaceFirst("off","").trim());
        }
    }
    
    
    public static void main(String args[]) {
        X10Remote ta = new X10Remote(args);
        
        
        Interface.createAndStart();
    }
    
    public void run() {
        //this.initialize(new String[0], this);
        Interface.createAndStart();
    }
    public int [] getEventInterest() { return null; }
    public String[] getUserInterest() { return null; }
    
    public void queueEvent(Event evt) { };    

}
