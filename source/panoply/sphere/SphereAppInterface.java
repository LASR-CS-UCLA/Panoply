package panoply.sphere;

import java.net.*;
import java.util.*;
import java.io.*;

import panoply.event.*;
import panoply.network.*;


public class SphereAppInterface implements Runnable, EventReceiver {

    
    static final public int APP_INCOMING_PORT = 2010;

    public boolean physical = false; //do we represent a physical area or group
    static String myname; //local identifier

    Vector children = new Vector(); //my immediate children
    Vector parents = new Vector();  //my parents
    Vector peers = new Vector();    //other spheres with whom I have an active relationship
    Network localnet; //my local network info
    
    private DiscoveryServer ds;
    private String iface = new String("lo"); //read from properties
    static private ServerSocket extSrvSock = null;                           
    
    protected Vector []eventListeners = new Vector[SphereEvent.NUM_EVENTS];
    public SphereManager sm = null;

    public Sphere(String spherename, String ifc) {
	iface = ifc;
	System.out.println("Creating sphere " + spherename);
	myname = spherename;
	initSphere();
	initEventRegistry();
 	}

    public Sphere(String spherename) {
       
	System.out.println("Creating sphere " + spherename);
	myname = spherename;
	initSphere();
	initEventRegistry();
	//identify if sphere already exists, and if so, join it
       	//find the Sphere Manager, if one exists
	//otherwise, start one.
    }
    
    //My local policy
    //Locally offered services
    
    public void registerLocalService() { }; //Service newservice);  
     //register a local service
    
    

    //a new sphere is joining us
    public void addParent(SphereHandle parent) { 
	parents.add(parent);
	System.out.println("Adding parent.");
    } 

    //a new sphere is joining us
    public void addChild(SphereHandle child) { 
	children.add(child);
	System.out.println("Adding child.");
    } 
    
    //is the sphere connected to an external network?
    //note, a parent sphere of any type counts as an external network
    //this does not imply an Internet connection
    public boolean connected() { 
	return true;
	
    }



    //we're joining another sphere
    public void joinParent(SphereHandle parent) { } 
    
    //we're merging with another sphere
    public void mergeSphere(SphereHandle mergingsphere) { }
    
    public Network getNetwork() {
	return localnet;
    }

    public SphereHandle getHandle() {
	return new SphereHandle(this);

    }

    public SphereHandle getLocalHandle() {
	SphereHandle sh = new SphereHandle(this);
	try {
	sh.getNetwork().setGateway(InetAddress.getByName("127.0.0.1"));
	} catch (UnknownHostException uhe) {uhe.printStackTrace();}
	return sh;
	
    }

    public void initSphere() {//call stuff that needs to happen first
	    try {
		NetworkInterface nic = NetworkInterface.getByName(iface);
		Enumeration addresses = nic.getInetAddresses();
		InetAddress localadd = (InetAddress) addresses.nextElement();
		System.out.println("Setting up network for sphere " + myname);
		localnet = new Network(0,myname,3);
		localnet.setManaged(false);
		localnet.setWEP(false);
		localnet.setGateway(localadd);
	    } catch (SocketException se) {se.printStackTrace();}
	    sm = new SphereManager();
    }
    
    public void start() { //We need to start all normal sphere functions
	//SecurityManager sm = new SecurityManager();
	//sm.start();            //start security manager
	//if a physical sphere, start beacon
		if(physical) {
		    System.out.println("Running Beacon");
		    
		    Thread t = new Thread(new DiscoveryServer(localnet.writeOut(),localnet.getGateway()));
		    t.start();
		}
	    

	
	
	//identify other local spheres 
	//attempt to reconnect to past relations
	//and discovery new relations
	//this may imply turning on wifi discovery
	


	//register with other spheres as appropriate
	//wait for incoming connections
	System.out.println((physical == true ? "physical " : "" )+"Sphere " + myname + " started.");
    }
    
    public void run() {
	System.out.println("Sphere running");
	
	//Start a sphere manager
	
	try {
	    (new ExtSphereMgr(this)).start();
	}
	
	catch(Exception e) {
	    e.printStackTrace();
	}
	
    }


/************************************************************************
 ** Event Registration and Notification **
 ************************************************************************
 **/
	

    void initEventRegistry() {
	for(int i=0;i<SphereEvent.NUM_EVENTS; i++) {
	    eventListeners[i] = new Vector();
		}
	    }

    //register an external event handler
    public void registerListener(int eventtype, int frequency, SphereHandle sh, SphereEventListener listener) {
	eventListeners[eventtype].add(new RegisteredListener(sh, listener));
	System.out.println("Event listener registered.");
    }

    public void removeListener(SphereEventListener listener) {
	
	
    }



    //notify listeners who have registered to hear a given
    //event
    public void notifyListeners(SphereEvent event) {
	Enumeration listeners = eventListeners[event.eventtype].elements();
	while(listeners.hasMoreElements()) {
	    ((RegisteredListener) listeners.nextElement()).triggerListener(this, event);
	}
    }

    
    public String toString() { if (localnet!=null) return localnet.writeOut(); else return "null"; }

    public static void main(String args[]) { //boot strap a sphere

	//Process command-line arguments using jgetopt?
	Sphere me = new Sphere(args[0]);
	if(args.length > 1 && args[1].equals("physical")) me.physical = true;
	me.start();
	me.run();
    }

}

/*

Sphere vocabulary:

Sibling--a sphere is a sibling to another if they share at least one parent

Child--Sphere A is a child of sphere B if sphere A claims membership
to sphere B and sphere B accepts.



*/

class ExtSphereMgr extends Thread {
    
    private ServerSocket extSrvSock = null;
    private Sphere localSphere = null;
    
    
    public ExtSphereMgr(Sphere local) { 
	localSphere = local; //get a handle back to the local sphere
    }
    
    public void run() {
	System.out.println("ExtSphereMgr running");
	
	//Open a server socket and wait for incoming connections
	
	try {
	    extSrvSock = new ServerSocket(Sphere.EXT_INCOMING_PORT);
	    while(true) {
		Socket connection = extSrvSock.accept();
	    (new SphereCommMgr(connection,localSphere)).start();
	    }
	}
	
	catch(Exception e) {
	    e.printStackTrace();
	}
	
	
    }

    protected void finalize() {
	if (extSrvSock != null) {
	    try {
		System.out.println("Closing server socket.");
		extSrvSock.close();
	    } catch (Exception e) {
		e.printStackTrace();
	    }
            extSrvSock = null;
	}
	
    }
    
}


class SphereCommMgr extends Thread {
    Socket sock = null;
    SphereEvent event = null;
    Sphere localSphere = null;
    
    SphereCommMgr(Socket s, Sphere caller) {
	sock = s;
	localSphere = caller;
    }
    
    public void run() {
	ObjectInputStream ois = null;
	ObjectOutputStream oos = null;
	try {
	ois = new ObjectInputStream(sock.getInputStream());
	oos = new ObjectOutputStream(sock.getOutputStream());
	} catch (IOException ioe) {ioe.printStackTrace();}
	try {
	    try {
		event = (SphereEvent) ois.readObject();
	    } catch (ClassNotFoundException cnfe) {cnfe.printStackTrace();}
	}	catch (IOException ioe) {ioe.printStackTrace();}
	
	event.handler(localSphere);
	localSphere.notifyListeners(event);
    }
    
}
