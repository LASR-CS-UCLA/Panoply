/*
 * Created on Feb 13, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.net.NetworkInterface;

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
	RelationManager relationmanager;
    SphereAppInterface sai;
    Thread eventprocessorthread;
	Thread saithread;
    Thread rmthread;
	public String spherename; //store the sphere's name
	public String sphereif;   //assuming single interface initially
    
    public SphereInterface netif;
    
    public SphereID sid; //my SphereID
    public char[] password = null;
	public SphereManager(String name, String iface, char[] pass) {
	    password = pass;
        spherename = name;
	    sphereif = iface;
        netif = new SphereInterface(sphereif);
	    sid = new SphereID(name);
        isi = new InternalSphereInterface(this); //ISI launches own listener
        eventprocessor = new EventProcessor(this);
	    eventprocessorthread = new Thread(eventprocessor);
	    eventprocessorthread.start();
	    
	    sai = new SphereAppInterface(this);
	    Thread saithread = new Thread(sai);
	    saithread.start();
        
        //Create and start RelationManager
        relationmanager = new RelationManager(this);
        Thread rmthread = new Thread(relationmanager);
        rmthread.start();
        
	    
	}
	
    public String[] getSphereInterest() {
        return eventprocessor.getAppInterest();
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
