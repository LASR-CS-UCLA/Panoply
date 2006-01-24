/*
 * Created on Feb 13, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;

import javax.net.ssl.SSLContext;

import panoply.doorman.Doorman;
import panoply.event.*;
import panoply.location.*;
import panoply.network.Network;
import panoply.policy.PolicyManager;


/**
 * @author kfe
 */
public class SphereManager extends EventReceiver implements Runnable {
	InternalSphereInterface isi;
	EventProcessor eventprocessor;
	RelationManager relationmanager;
	PolicyManager policymanager;
    SphereCache spherecache;
    SemanticLocationMapper semanticlocationmapper;
    SphereAppInterface sai;
    static SphereManager spheremanager; //my handle to myself
	Thread eventprocessorthread;
	Thread saithread;
    
	public String spherename; //store the sphere's name
	public String sphereif;   //assuming single interface initially
    
    public SphereInterface netif;
    
    public SphereID sid; //my SphereID
    public char[] password = null;
    String sphereclass = null;
    Doorman doorman = null;
    public boolean dmlaunched = false;
	public SSLContext sslctx = null;
    
    public SphereManager(String name, String iface, char[] pass) throws SphereConfigurationException{
	    password = pass;
        spherename = name;
	    sphereif = iface;
        netif = new SphereInterface(sphereif);
	    sid = new SphereID(name);
        
        eventprocessor = new EventProcessor(this);
	    
        isi = new InternalSphereInterface(this); //ISI launches own listener
        doorman = new Doorman(this); //DM launches own listeners
        
        sphereclass = SpherePrefs.getProperty("SphereClass");
        if(sphereclass == null) throw new SphereConfigurationException("No SphereClass specified!");
        //if(sphereclass.equals("device") || sphereclass.equals("physical")) {
            sai = new SphereAppInterface(this);
	    
	    Thread saithread = new Thread(sai);
	    saithread.start();
        //}
        
        //Create and start RelationManager
        relationmanager = new RelationManager(this);
        
        //Create and start PolicyManager
	    policymanager = new PolicyManager(this);
        
        //Create and start SphereCache
        //spherecache = new SphereCache(this);
       
	//Create semantic location scanner
	SemanticLocationScanner sls = new SemanticLocationScanner(this);

        //Create LocationNetwork Manager
        LocationNetworkManager lnm = new LocationNetworkManager(this);
        
        //Create SemanticLocationMapper
        
        SemanticLocationMapper slm = new SemanticLocationMapper(this);
		
		//set up my local handle
		spheremanager = this;
	}
	
    public String[] extractSphereInterest(SphereHandle sh) {
        return eventprocessor.extractSphereInterest(sh);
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
    
    public boolean hasActiveHandle(Network net) {
        return relationmanager.hasActiveHandle(net);
    }
	
	public void run() {
		
	}

    public void sendNegotiationEvent(Event evt) {
        if(evt.attachment == null)
            relationmanager.negEventQueue.offer(evt);
        else
        {
            ISISession isis = (ISISession)(evt.attachment);
            evt.attachment = null;
            isis.negEventQueue.offer(evt);
        }
    }

	//get a handle to the current sphere manager
	public static SphereManager getSphereManager() {
		return spheremanager;
	}
    @Override
    public int[] getEventInterest() {
        // TODO Auto-generated method stub
        return null;
    }

    @Override
    public String[] getUserInterest() {
        // TODO Auto-generated method stub
        return null;
    }
	
}
