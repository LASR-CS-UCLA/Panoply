/*
 * Created on Nov 16, 2004
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import panoply.doorman.*;
import panoply.event.*;
import panoply.apps.*;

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
    Doorman myDM = null;
	String args[] = null;
	
	public Sphere(String[] args) {
		this.args = args;
        SphereApp sa = new SphereApp();
        sa.localSetup(args);

        mySM = new SphereManager(args[0], args[1]);
        Thread smThread = new Thread(mySM);
		smThread.start();
		
        myDM = new Doorman(mySM);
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
        Sphere sphere = new Sphere(args);
        //PreferredJoinPolicy pjp = new PreferredJoinPolicy();
        CommunityProbe cb = new CommunityProbe(mySM);
        mySM.queueEvent(new RegistryEvent(cb));
	}
}