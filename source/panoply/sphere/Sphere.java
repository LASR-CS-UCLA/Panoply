/*
 * Created on Nov 16, 2004
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.io.*;
import panoply.doorman.*;
/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class Sphere {
		Thread smThread;
		Thread dmThread;
	public Sphere() {
		SphereManager mySM = new SphereManager();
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
		Sphere sphere = new Sphere();
	
	}



}