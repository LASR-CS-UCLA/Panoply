/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.iface;



import panoply.event.*;
import panoply.iface.*;
import panoply.sphere.*;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class AddMembership extends SphereApp {

    public AddMembership(String args[]) {
        super();
        initialize(this);

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
        //setSphereApp(this);
    }
    
    public void queueEvent(Event evt) {
    }
    
    public int [] getEventInterest() { return null; }
    public String[] getUserInterest() { return null; }
    public static void main(String args[]) {
        AddMembership am = new AddMembership(args);
        Event evt = new Event(new EventType(EventType.MEMBERSHIP), 
							  new EventSubType(EventSubType.SET));
		if(args.length>0) {
			evt.setAttachment(args[0]);
		}
		am.queueEvent(evt);
		System.exit(0);
    }
    
}
