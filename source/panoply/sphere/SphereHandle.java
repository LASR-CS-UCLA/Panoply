package panoply.sphere;

import panoply.network.*;
import java.io.*;
import java.util.*;
import java.net.*;
import panoply.event.*;


public class SphereHandle implements Serializable{
    protected Network net;  
    protected Socket sock;
    protected Vector queuedevents;
    
    
    //public SphereHandle(Sphere caller) {
	//net = caller.getNetwork();
	
 //    }
    public SphereHandle(Network netdesc) {
	net = netdesc;
    }
    
    //Queue an outbound event for this sphere
    public void queueEvent(Event event) {  
	queuedevents.add(event);
    }
    
    //Do we have any current queued events?
    boolean hasQueuedEvents() {
	return !queuedevents.isEmpty();
    }

    //Attempt to deliver event. If we can't, queue it for later
    //delivery.

    public void deliverEvent(Event event, Sphere caller) {
//	try {
//	    sock = new Socket(net.getGateway(), Sphere.EXT_INCOMING_PORT);
//	    ObjectOutputStream oos = new ObjectOutputStream(sock.getOutputStream());
//	    oos.writeObject(event);
//	    oos.flush();
//	    sock.getOutputStream().flush();
//	    Thread.sleep(100);
//	    oos.close();
//
//	    sock.close();
//	} catch (Exception e) {queueEvent(event);}
    }
   
    //Sphere s asserts that it wants to join the sphere this handle
    //represents.

        
    public void join () { };
    public void leave () { }; //Leave this sphere
    public void reconnect () { };
    public void disconnect () { };
    public void getServices () { };
    public void requestService ( ) { };

    public static void main(String args[]) {

//	Network testnet = new Network(0,"test",3);
//	testnet.setManaged(false);
//	testnet.setWEP(false);
//	try {
//	testnet.setGateway(InetAddress.getByName(args[1]));
//	} catch(Exception e) {e.printStackTrace();}
//	SphereHandle sh = new SphereHandle(testnet);
//	Sphere s = new Sphere(args[0]);
//	//s.physical = true;
//	Thread t = new Thread(s);
//	s.start();
//	t.start();
//	System.out.println(sh);
//	sh.join(s);

    }

    public boolean equals(Object o) {
	if(o == null) return false;
	if(!(o instanceof SphereHandle)) return false;
	return (((SphereHandle) o).net.networkEquals(this.net));
    }
    
    public void touch() {
	net.touch();
    }
    
    public Network getNetwork() { 
	return net;
    }
    

    public String toString() {
	return net.toString();
    }


}
