/*
 * Created on Feb 13, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import java.net.NetworkInterface;

import panoply.doorman.Doorman;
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
    String sphereclass = null;
    Doorman doorman = null;
    public boolean dmlaunched = false;
    
    public SphereManager(String name, String iface, char[] pass) throws SphereConfigurationException{
	    password = pass;
        spherename = name;
	    sphereif = iface;
        netif = new SphereInterface(sphereif);
	    sid = new SphereID(name);
        

        
        
        eventprocessor = new EventProcessor(this);
	    eventprocessorthread = new Thread(eventprocessor);
	    eventprocessorthread.start();
        
        isi = new InternalSphereInterface(this); //ISI launches own listener
        doorman = new Doorman(this); //DM launches own listeners
        
        sphereclass = Sphere.sa.getProperty("SphereClass");
        if(sphereclass == null) throw new SphereConfigurationException("No SphereClass specified!");
        if(sphereclass.equals("device") || sphereclass.equals("physical")) sai = new SphereAppInterface(this);
	    
	    Thread saithread = new Thread(sai);
	    saithread.start();
        
        //Create and start RelationManager
        relationmanager = new RelationManager(this);
        Thread rmthread = new Thread(relationmanager);
        rmthread.start();
        
	    
	}
	
    public String[] selectInverseSphereInterest(SphereHandle sh) {
        return eventprocessor.selectInverseSphereInterest(sh);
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
