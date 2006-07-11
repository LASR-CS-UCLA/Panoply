/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;


import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.concurrent.PriorityBlockingQueue;

import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLSocket;

import panoply.event.*;
import panoply.policy.*;
import panoply.utils.debug.Debug;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class ISISession implements Runnable {
	private static String moduleName = "ISISession";
	SSLSocket sock;
	SphereManager sm;
	BufferedReader br;
    BufferedOutputStream bos = null;
    BufferedInputStream bis = null;
	ObjectOutputStream oos = null;
	ObjectInputStream ois = null;
	JoinEvent je_query = null;
	JoinEvent je_resp = null;
    boolean negotiation;        // Flag indicates true when negotiation is going on and is false otherwise
    boolean joinApprove;        // Flag indicates whether or not join request was approved
    PriorityBlockingQueue<Event> negEventQueue;
    
	public ISISession (SSLSocket ss, SphereManager spheremgr) {
	sock = ss;	
	sm = spheremgr;
    
    // create negotiation event queue
    negEventQueue = new PriorityBlockingQueue<Event>(100);
	}
	
	public void run() {
		try {
			sock.startHandshake();
		} catch (SSLHandshakeException she) {
			she.printStackTrace();
		} catch(IOException ie) {
			ie.printStackTrace();
		}
        if(Debug.on) Debug.println(moduleName,Debug.INFO,"SSL handshake completed with " + sock.getInetAddress().getHostAddress());
		
		//sm.deliverEvent(new CandidateEvent(sock.getInetAddress()));
        
        try {
            //bos = new BufferedOutputStream(sock.getOutputStream(),100*1024);
            //oos = new ObjectOutputStream(bos);
            //bis = new BufferedInputStream(sock.getInputStream(),100*1024);
            //ois = new ObjectInputStream(bis);
			oos = new ObjectOutputStream(sock.getOutputStream());
			ois = new ObjectInputStream(sock.getInputStream());
            
        } catch (IOException ioe) {ioe.printStackTrace();}
        try {
            try {
                oos.flush();
                je_query = (JoinEvent) ois.readObject();
                SphereID sid = je_query.eventproducer;
				if(PolicyManager.currentlyNegotiatingWith(sid)) {
					if(Debug.on)
						Debug.println(moduleName,Debug.INFO,"Discontinuing ISI Session with " + sid + " due to competing negotiation session");
					oos.close();
					ois.close();
					sock.close();
					return;
				}
                //SphereID sid = (SphereID) je_query.getAttachment();
                if(Debug.on)
					Debug.println(moduleName,Debug.INFO,"Got Join Event from " + sock.getInetAddress().getHostAddress());                    Debug.println("ISISession: Got join event query");
                //examine query, determine if we want this member

				if(Debug.on) Debug.println(moduleName,Debug.INFO,"Starting negotiation with " + sock.getInetAddress().getHostAddress());
                // Received message triggers NEGOTIATION as the host
                try{
                    joinApprove = negotiate(ois, oos, je_query);
					if(Debug.on) Debug.println(moduleName,Debug.INFO,"Negotiation completed with " + sock.getInetAddress().getHostAddress());    
					//joinApprove = true;
                } catch(Exception e) {e.printStackTrace();}

                if(joinApprove)
                {
					if(Debug.on)
	                    Debug.println("ISISession",Debug.INFO,"Negotiation succeeded with " + sock.getInetAddress().getHostAddress());
                    //create response with embedded ISI info
                    je_resp = new JoinEvent(EventSubType.SUCCESS);
                    je_resp.setAttachment(sm.sid);
                    je_resp.setNetwork(sm.getISInet());
                    
                    //push event out to the supplicant
                    oos.writeObject(je_resp);
                    oos.flush();
                    //generate child message, send SphereHandle over to RelationManager

					if(Debug.on)
	                    Debug.println("ISISession",Debug.INFO,"Sent JoinEvent SUCCESS msg to " + sock.getInetAddress().getHostAddress());

					
                    sm.queueEvent(new MemberEvent(MemberEvent.REGISTER, new SphereHandle(sid, sock, ois, oos), MemberEvent.CHILD));
                    
					if(Debug.on)
	                    Debug.println("ISISession",Debug.INFO,"Updating relation " + sock.getInetAddress().getHostAddress());
					// Signal Policy Manager to update relation info
                    sm.policymanager.updateRelation(sid, MemberEvent.CHILD, 0);
					Debug.println("ISISession",Debug.INFO,"Finished " + sock.getInetAddress().getHostAddress());
                }
                else
                {
					if(Debug.on)
	                    Debug.println(moduleName,Debug.INFO,"Negotiation failed with " + sock.getInetAddress().getHostAddress());
					//TODO: this failure event is different from others, since 
					//it indicates a Policy failure, not a connectivity problem
					//Currently, this does not set a Network, so we won't 
					//reset info that depends on networks elsewhere...
					je_resp = new JoinEvent(EventSubType.FAILURE);
                    je_resp.setAttachment(sm.sid);
                    
                    //push event out to the supplicant
                    oos.writeObject(je_resp);
                    oos.flush();
					if(Debug.on)
	                    Debug.println(moduleName,Debug.INFO,"Sent JoinEvent FAILURE to "  + sock.getInetAddress().getHostAddress());

                }
				Debug.println("ISISession",Debug.INFO,"Finished " + sock.getInetAddress().getHostAddress());

            } catch (ClassNotFoundException cnfe) {cnfe.printStackTrace();}
        }       catch (IOException ioe) {ioe.printStackTrace();}
		
	}
    
    private boolean negotiate(ObjectInputStream ois, ObjectOutputStream oos, JoinEvent je_query)
    throws IOException, ClassNotFoundException
    {
        // Convert join event to a policy event with join info. For now, just assume no extra info in the event.
        SphereID sid = je_query.eventproducer;
        NegotiationMessage nm = (NegotiationMessage) je_query.getAttachment();
        PolicyEvent pev = new PolicyEvent(nm);
        pev.eventproducer = sid;
        pev.attachment = this;
        sm.policymanager.queueEvent(pev);
        
        negotiation = true;
        joinApprove = false;

        // Negotiation loop
        Event evt;
        while(true)
        {
            evt = negEventQueue.poll();
            if(evt == null)
            { //nothing in the queue
                try {
                    Thread.sleep(1000); //yield to other threads
                } catch (InterruptedException e) {} 
                continue; 
            } else
            {
                if(evt instanceof PolicyEvent)
                {
                    PolicyEvent pevt = (PolicyEvent) evt;
                    oos.writeObject(pevt);
                    oos.flush();
                    if(pevt.coreMessage().getType() == NegotiationMessageType.TERMINATE)
                        break;
                    Event obj = (Event) ois.readObject();
                    if(obj instanceof PolicyEvent)
                    {
                        sm.policymanager.queueEvent(obj);
                        if(((PolicyEvent)obj).coreMessage().getType() == NegotiationMessageType.TERMINATE)
                            break;
                    }
                }
            }
        }
        
        // Wait on Negotiation flag: maybe remove statements below and find some other way to get joinApprove
        while(negotiation) {
            try {
                Thread.sleep(1000); //yield to other threads
            } catch (InterruptedException e) {}
        }
        return joinApprove;
    }

    public void setNegotiationResult(boolean result)
    {
        negotiation = false;
        joinApprove = result;
    }
	
}
