/*
 * Created on Feb 13, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import panoply.event.*;
import panoply.network.Network;


/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class SphereManager implements Runnable {
	InternalSphereInterface isi;
	EventProcessor eventprocessor;
	Thread eventprocessorthread;
	Thread saithread;
	SphereAppInterface sai;
	public String spherename; //store the sphere's name
	public String sphereif;   //assuming single interface initially
	
	public SphereManager(String name, String iface) {
	    spherename = name;
	    sphereif = iface;
	    isi = new InternalSphereInterface(this);
	    eventprocessor = new EventProcessor();
	    eventprocessorthread = new Thread(eventprocessor);
	    eventprocessorthread.start();
	    
	    sai = new SphereAppInterface(this);
	    Thread saithread = new Thread(sai);
	    saithread.start();
	    
	    System.out.println("Sphere Manager: initiated");
	}
	
	public void queueEvent(Event evt) {
		eventprocessor.queueEvent(evt);
	}

	public Network getISInet() {
	    return isi.getISInet();
	}
	
	public void run() {
		//event handling loop
	}
	
}
