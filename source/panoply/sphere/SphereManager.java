/*
 * Created on Feb 13, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import panoply.event.*;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class SphereManager implements Runnable {
	public SphereManager() {
	InternalSphereInterface isi = new InternalSphereInterface(this);
	System.out.println("Sphere Manager: initiated");
	}
	
	public void queueEvent(Event evt) {
	
	}

	public void run() {
		//event handling loop
	}
	
}
