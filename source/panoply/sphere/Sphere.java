/*
 * Created on Nov 16, 2004
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import panoply.doorman.*;
import panoply.event.*;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */


public class Sphere {

    Thread smThread;
	Thread dmThread;
	static SphereManager mySM = null;
	
	
	public Sphere(String name, String iface) {
		mySM = new SphereManager(name, iface);
		Doorman myDM = new Doorman(mySM);
		Thread smThread = new Thread(mySM);
		smThread.start();
		dmThread = new Thread(myDM);
		dmThread.start();
	}
	
	public static void main(String args[]) {
		//determine if we're an existing sphere?
		//do we have a properties file?
		//if not, get some information
		//name
		//basic capabilities
		//password
		Sphere sphere = new Sphere(args[0], args[1]);
		System.out.println("Injecting Event");
		Event evt  = new Event();
		evt.type = Event.EventType.DOORMAN;
		mySM.queueEvent(evt);
	}
}