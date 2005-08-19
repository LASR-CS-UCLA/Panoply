/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.sphere;


import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.util.StringTokenizer;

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
	SSLSocket sock;
	SphereManager sm;
	BufferedReader br;
	ObjectOutputStream oos = null;
	ObjectInputStream ois = null;
	JoinEvent je_query = null;
	JoinEvent je_resp = null;
    boolean negotiation;        // Flag indicates true when negotiation is going on and is false otherwise
    boolean joinApprove;        // Flag indicates whether or not join request was approved
    
	public ISISession (SSLSocket ss, SphereManager spheremgr) {
	sock = ss;	
	sm = spheremgr;
	}
	
	public void run() {
		try {
			sock.startHandshake();
		} catch (SSLHandshakeException she) {
			she.printStackTrace();
		} catch(IOException ie) {
			ie.printStackTrace();
		}
        if(Debug.on) Debug.println("ISISession: SSL handshake completed.");
		
		//sm.deliverEvent(new CandidateEvent(sock.getInetAddress()));
        
        try {
            oos = new ObjectOutputStream(sock.getOutputStream());
            ois = new ObjectInputStream(sock.getInputStream());
            
        } catch (IOException ioe) {ioe.printStackTrace();}
        try {
            try {
                je_query = (JoinEvent) ois.readObject();
                SphereID sid = je_query.eventproducer;
                //SphereID sid = (SphereID) je_query.getAttachment();
                NegotiationMessage nm = (NegotiationMessage) je_query.getAttachment();
                if(Debug.on)
                    Debug.println("ISISession: Got join event query");
                //examine query, determine if we want this member

                // Received message triggelf/ers NEGOTIATION as the host
                // Convert join event to a policy event with join info. For now, just assume no extra info in the event.
                /*StringTokenizer st = new StringTokenizer(sid.toString(),":");
                String requestor = st.nextToken();
                String localname = Sphere.getSpherename();
                //NegotiationMessage nm = new NegotiationMessage(requestor,localname,NegotiationMessageType.REQUEST);
                PolicyEvent pevt = new PolicyEvent(nm);
                pevt.eventproducer = je_query.eventproducer; //reset the eventproducer to reflect the NegotationMessage's actual creator
                pevt.attachment = this;
                sm.policymanager.queueEvent(pevt);
                
                // Wait on Negotiation flag
                negotiation = true;
                joinApprove = false;
                while(negotiation) {
                }*/
                joinApprove = true;     // Just a placeholder for now. Remove when we fix policy
                if(joinApprove)
                {
                    //assume yes, create response with embedded ISI info
                    je_resp = new JoinEvent();
                    je_resp.setAttachment(sm.sid);
                    je_resp.setNetwork(sm.getISInet());
                    
                    //push event out to the supplicant
                    oos.writeObject(je_resp);
                    //generate child message, send SphereHandle over to RelationManager
                    
                    sm.queueEvent(new MemberEvent(MemberEvent.REGISTER, new SphereHandle(sid, sock, ois, oos), MemberEvent.CHILD));
                }

            } catch (ClassNotFoundException cnfe) {cnfe.printStackTrace();}
        }       catch (IOException ioe) {ioe.printStackTrace();}
		
	}
    
    public void setNegotiationResult(boolean result)
    {
        negotiation = false;
        joinApprove = result;
    }
	
}
