/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;


import panoply.apps.analyzer.log.CodeID;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.event.*;
import panoply.event.scopes.OnlyOnePathScope;
import panoply.iface.*;
import panoply.sphere.SphereApp;
import panoply.sphere.SpherePrefs;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class DoorRemote extends SphereApp  {
    String []commands = {"open", "close"};
    SpherePrefs sp;
    
    public DoorRemote() {
        super();
        initialize(this);
        setAppName("DoorRemote");
        sp =  SpherePrefs.getInstance();
        sp.registerAppInterface(commands, this);
    }

	
	public DoorRemote(String args[]) {
        super();
        initialize(this);
        setAppName("DoorRemote");
        
        sp =  SpherePrefs.getInstance();
        sp.registerAppInterface(commands, this);
		if(args.length==1) {
			if(args[0].equals("open")) {
				start();
				System.exit(0);
			}
			else if(args[0].equals("close")) {
				stop();
				System.exit(0);
			}
		} else if(args.length==2) {
			
		}
    }
    
    
    public void start() {
        Event evt = new Event();
        evt.setType(EventType.APPLICATION);
        evt.setSubType(EventSubType.START);
        evt.setUserType(new String("DoorControl"));
		evt.setScope(new OnlyOnePathScope());
		
		if (PanoplyLogger.on){
			PanoplyLogger.logPanoplyObjectCreated(
					CodeID.DR_DOOR_OPEN,				// protocolID
					evt,								// createdObject
					this, 								// creatorObject
					null,								// conditionEventList
					null								// extraParameter
					);
		}
		
        sendMyEventAndFlush (evt);
    }

    public void stop() {
        Event evt = new Event();
        evt.setType(EventType.APPLICATION);
        evt.setSubType(EventSubType.STOP);
        evt.setUserType(new String("DoorControl"));
		evt.setScope(new OnlyOnePathScope());
		
		if (PanoplyLogger.on){
			PanoplyLogger.logPanoplyObjectCreated(
					CodeID.DR_DOOR_CLOSE,				// protocolID
					evt,								// createdObject
					this, 								// creatorObject
					null,								// conditionEventList
					null								// extraParameter
					);
		}
		
        sendMyEventAndFlush (evt);
    }

    public void executeCommand(String s) {
        if(s.equals("open")) {
            start();
        }
        else if(s.equals("close")) {
            stop();
        }
    }
    
    
    public static void main(String args[]) {
        DoorRemote ta = new DoorRemote(args);
        
        
        Interface.createAndStart();
    }
    
    public void run() {
        //this.initialize(new String[0], this);
        //Interface.createAndStart();
    }
    public int [] getEventInterest() { return null; }
    public String[] getUserInterest() { return null; }
       

}
