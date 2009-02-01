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
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.concurrent.PriorityBlockingQueue;

import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLSocket;

import panoply.event.*;
import panoply.policy.*;
import panoply.sphere.SphereID;
import panoply.utils.debug.Debug;

import analyzer.*;
import analyzer.log.AnalyzerEventCausalityCondition;
import analyzer.log.AnalyzerEventCausalityHolder;
import analyzer.log.AnalyzerEventParameter;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.CodeID;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class ISISession extends EventSender implements Runnable {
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
	boolean queueReadyForNegotiation;   // Flag indicates whether or not 'negEventQueue' is being waited on
	
	PriorityBlockingQueue<Event> negEventQueue;
	static Object negLock = new Object();
	
	public ISISession (SSLSocket ss, SphereManager spheremgr) {
		sock = ss;	
		try {
			sock.setSoTimeout(Sphere.SOCKET_TIMEOUT); 
		} catch (SocketException se) {se.printStackTrace(); }
		
		sm = spheremgr;
		super.setOutgoingEventHandler(sm);		// handler for outgoing event
		
		// create negotiation event queue
		negEventQueue = new PriorityBlockingQueue<Event>(100);
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
	}
	
	public void run() {
	    // Guard: don't continue unless sm.relationmanager and sm.policymanager are up and running
	    while(sm.relationmanager == null || sm.policymanager == null)
	        Thread.yield();
	    while(!sm.relationmanager.rmthread.isAlive() || !sm.policymanager.pmthread.isAlive())
	        Thread.yield();
		boolean negotiationCompleted = false;
		try {
			//sock.setSoLinger(true,0);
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

			if (PanoplyLogger.on) {
				PanoplyLogger.logPanoplyObjectCreated(
					oos,		// createdObject
					this, 		// creatorObject
					null		// unknown conditionEvent
					);
				PanoplyLogger.logPanoplyObjectCreated(
						ois,		// createdObject
						this, 		// creatorObject
						null		// unknown conditionEvent
						);
			}
		} catch (IOException ioe) {ioe.printStackTrace();}
		SphereID sid = null;
		try {
			try {
				try {
					oos.flush();
					je_query = (JoinEvent) ois.readObject();
					sid = je_query.eventproducer;
					
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
							CodeID.P_CONNECT_DOORMAN_UNDEFINE_RECV,		// protocolID
							je_query,	// analyzerEventInterface
							ois, 		// sender
							this, 		// receiver
							null 		// unknown conditionEvent
							);
					
					if(Debug.on) Debug.println(moduleName,Debug.INFO,"Remote sphere is " + sid);
					
					
					synchronized(negLock) {
						if(PolicyManager.currentlyNegotiatingWith(sid)) {
							if(Debug.on)
								Debug.println(moduleName,Debug.INFO,"Discontinuing ISI Session with " + sid + " due to competing negotiation session");
							
							/*
							if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventIgnored(
									null,
									je_query,	// analyzerEventInterface
									this		// receiver
									);
							*/
							
							JoinEvent errjoinevt = new JoinEvent(EventSubType.ERROR);
							if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
									CodeID.P_ISI_SESS_JOIN_ERR1,	// protocolID
									errjoinevt, 					// analyzerEventInterface
									this, 							// sender 
									oos,							// receiver
									je_query, 						// conditionEvent
									null							// extraParameter
									);
							
                            oos.writeObject(errjoinevt);
                            oos.flush();
							oos.close();
							ois.close();
							sock.close();
							return;
						}
						else
							PolicyManager.setNegotiationIntent(sid);
					} //end of synchronized portion
				} catch (EOFException eof) { 
					if(Debug.on)
						Debug.println(moduleName,Debug.INFO,"Discontinuing ISI Session due to EOF Exception");
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventIgnored(
							CodeID.P_ISI_SESS_JOIN_ERR2,		// protocolID
							je_query, 							// analyzerEventInterface
							this								// receiver
							);
					return;
				} catch (IOException ie) { ie.printStackTrace(); return;}
				
                try{
    				if(sm.relationmanager.isConnected(sid)) {
    					if(Debug.on) Debug.print(moduleName,Debug.INFO,"Already connected to this peer, disconnecting existing handle");
    					sm.relationmanager.disconnectHandle(sid.fullname);
    					Thread.yield();
    					try {Thread.sleep(500); } catch (InterruptedException ie) {}
    				}
                } catch(NullPointerException npe) { // RelationManager may not have been instantiated
                    if(!negotiationCompleted) PolicyManager.unsetNegotiationIntent(sid);
                    npe.printStackTrace();
                }
				
				//SphereID sid = (SphereID) je_query.getAttachment();
				if(Debug.on)
					Debug.println(moduleName,Debug.INFO,"Got Join Event from " + sock.getInetAddress().getHostAddress());                    Debug.println("ISISession: Got join event query");
				//examine query, determine if we want this member
				
				if(Debug.on) Debug.println(moduleName,Debug.INFO,"Starting negotiation with " + sock.getInetAddress().getHostAddress());
				// Received message triggers NEGOTIATION as the host
                int negReturnVal = 0;
				try{
                    PolicyManager.clearRelation(sid);
                    negReturnVal = negotiate(ois, oos, je_query);
					joinApprove = negReturnVal > 0;
					//PolicyManager.unsetNegotiationIntent(sid);
					negotiationCompleted = true;
					if(Debug.on) Debug.println(moduleName,Debug.INFO,"Negotiation completed with " + sock.getInetAddress().getHostAddress());    
					//joinApprove = true;
				} catch(Exception e) {
					if(!negotiationCompleted) PolicyManager.unsetNegotiationIntent(sid);
					e.printStackTrace();
				}
				
				if(joinApprove)
				{
					if(Debug.on)
						Debug.println("ISISession",Debug.INFO,"Negotiation succeeded with " + sock.getInetAddress().getHostAddress());
					//create response with embedded ISI info
					je_resp = new JoinEvent(EventSubType.SUCCESS);
					je_resp.setAttachment(sm.sid);
					je_resp.setNetwork(sm.getISInet());
					
					//push event out to the supplicant
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
							CodeID.P_ISI_SESS_DOORMAN_SUCCESS_SEND,		// protocolID
							je_resp, 				// analyzerEventInterface
							this, 					// sender
							oos, 					// receiver
							je_query, 				// conditionEvent
							new AnalyzerEventCausalityCondition(this, ParameterName.NegotiationTerminate)	// extra parameter
							);
					oos.writeObject(je_resp);
					oos.flush();
					//generate child message, send SphereHandle over to RelationManager
					
					if(Debug.on)
						Debug.println("ISISession",Debug.INFO,"Sent JoinEvent SUCCESS msg to " + sock.getInetAddress().getHostAddress());
					
					sendMyEvent(
							CodeID.SP_MEMBER_REG_SENDING,
							new MemberEvent(MemberEvent.REGISTER, new SphereHandle(sid, sock, ois, oos), MemberEvent.CHILD),
							je_query,		// condition event
							new AnalyzerEventParameter(
									sm.sid.getAnalyzerEventParameter(ParameterName.LocalSphereID),
									new AnalyzerEventCausalityCondition(this, ParameterName.NegotiationTerminate)
									)
							);
					
					if(Debug.on)
						Debug.println("ISISession",Debug.INFO,"Updating relation " + sock.getInetAddress().getHostAddress());
					// Signal Policy Manager to update relation info
					sm.policymanager.updateRelation(sid, MemberEvent.CHILD, 0);
				}
				else
				{
					if(Debug.on)
						Debug.println(moduleName,Debug.INFO,"Negotiation failed with " + sock.getInetAddress().getHostAddress());
					//TODO: this failure event is different from others, since 
					//it indicates a Policy failure, not a connectivity problem
					//Currently, this does not set a Network, so we won't 
					//reset info that depends on networks elsewhere...
                    if(negReturnVal < 0)
                        je_resp = new JoinEvent(EventSubType.ERROR);
                    else
                        je_resp = new JoinEvent(EventSubType.FAILURE);
					je_resp.setAttachment(sm.sid);
					
					//push event out to the supplicant
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
							CodeID.P_ISI_SESS_JOIN_ERR3,	// protocolID
							je_resp,						// analyzerEventInterface
							this, 							// sender
							oos, 							// receiver
							je_query,						// conditionEvent
							null							// no param
							);
					oos.writeObject(je_resp);
					oos.flush();
					if(Debug.on)
                        if(negReturnVal < 0)
                            Debug.println(moduleName,Debug.INFO,"Sent JoinEvent ERROR to "  + sock.getInetAddress().getHostAddress());
                        else
                            Debug.println(moduleName,Debug.INFO,"Sent JoinEvent FAILURE to "  + sock.getInetAddress().getHostAddress());
					
				}
                PolicyManager.unsetNegotiationIntent(sid);
				Debug.println("ISISession",Debug.INFO,"Finished " + sock.getInetAddress().getHostAddress());
				//} //end of synchronized portion
			} catch (ClassNotFoundException cnfe) {
                if(!negotiationCompleted) PolicyManager.unsetNegotiationIntent(sid);
                cnfe.printStackTrace();
                }
		}       catch (IOException ioe) {
			if(!negotiationCompleted) PolicyManager.unsetNegotiationIntent(sid);
			ioe.printStackTrace();}
        String negTest = SpherePrefs.getProperty("NegotiationTesting");
        if(negTest != null && negTest.equals("on"))
	    	System.exit(0);
		
	}
	
	private int negotiate(ObjectInputStream ois, ObjectOutputStream oos, JoinEvent je_query)
	throws IOException, ClassNotFoundException
	{
		// Convert join event to a policy event with join info. For now, just assume no extra info in the event.
		SphereID sid = je_query.eventproducer;
		NegotiationMessage nm = (NegotiationMessage) je_query.getAttachment();
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
				CodeID.P_ISI_SESS_POLICY_EVENT_REQ_RECV,		// protocolID
				nm,			// analyzerEventInterface
				null, 		// sender
				this,		// receiver
				je_query	// conditionEvent
				);
		
		PolicyEvent pev = new PolicyEvent(nm);
		pev.eventproducer = sid;
        pev.sourcesphere = sid;
		pev.attachment = this;

		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
				CodeID.P_ISI_SESS_POLICY_EVENT_UNDEF_SENDING,	// protocolID
				pev,				// analyzerEventInterface
				this,				// sender
				sm.policymanager, 	// receiver
				nm,					// conditionEvent
				null				// no param
				);
		queueReadyForNegotiation = false;
		sm.policymanager.queueEvent(pev);
		
		
		negotiation = true;
		joinApprove = false;
		
		// Negotiation loop
		Event evt;
        int ctr = 0;
        boolean interruptFlag = false;
		while(true)
		{
			evt = negEventQueue.poll();
			if(evt == null)
			{
                if(interruptFlag)   // Timeout
                    break;
                //nothing in the queue
				try {
					if(Debug.on) Debug.println("ISISession",Debug.INFO,"Slept in negotiate(), first loop for " + ctr++ + " seconds");
					//Thread.sleep(1000); //yield to other threads
                    EventTimer et = null;
                    if(Sphere.SOCKET_TIMEOUT > 0)
                    {
                        et = new EventTimer(Constants.NEGLOCALTIMEOUT,negEventQueue,null);
                        et.start();
                    }
                    synchronized(negEventQueue)
                    {
                        if(negEventQueue.peek() == null)
                        {
                            queueReadyForNegotiation = true;
                            negEventQueue.wait();
                        }
                        if(Sphere.SOCKET_TIMEOUT > 0)
                        {
                            et.interrupt();
                            interruptFlag = true;
                        }
                    }
				} catch (InterruptedException e) {} 
				continue; 
			} else
			{
                interruptFlag = false;
				if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventProcessing(evt, this);
				if(evt instanceof PolicyEvent)
				{
                    try {
					PolicyEvent pevt = (PolicyEvent) evt;
					
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
							null,		// protocolID
							pevt,		// analyzerEventInterface
							this, 		// forwarder
							oos, 		// receiver
							null 		// conditionEvent
							);
					
					oos.writeObject(pevt);
					oos.flush();
					if(pevt.coreMessage().getType() == NegotiationMessageType.TERMINATE)
						break;
					Event obj = (Event) ois.readObject();
					
					if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
							null,		// protocolID
							obj,		// analyzerEventInterface
							ois, 		// sender
							this, 		// receiver
							pevt		// conditionEvent
							);
					
					if(obj instanceof PolicyEvent)
					{
						if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventForwarding(
								null,				// protocolID
								obj,				// analyzerEventInterface
								this, 				// forwarder
								sm.policymanager, 	// receiver
								pevt				// conditionEvent
								);
						sm.policymanager.queueEvent(obj);
						if(((PolicyEvent)obj).coreMessage().getType() == NegotiationMessageType.TERMINATE)
							break;
					}
                } catch (SocketTimeoutException ste) {
                    if(Debug.on)
                        Debug.println(moduleName,Debug.WARNING,"Join/Negotiation socket timeout");
                    NegotiationMessage nmesg = new NegotiationMessage(nm.getSrc(), nm.getDst(),
                            NegotiationMessageType.TERMINATE);
                    nmesg.timestamp = nm.timestamp;
                    PolicyEvent pe = new PolicyEvent(nmesg);
                    pe.eventproducer = sid;
                    pe.sourcesphere = sid;
                    sm.policymanager.queueEvent(pe);
                    return -1;
                    //return false;
                }
				}
			}
		}
		
        // Negotiation timeout
        if(interruptFlag)
        {
            if(Debug.on)
                Debug.println(moduleName,Debug.WARNING,"Join/Negotiation local timeout");
            NegotiationMessage tnm = new NegotiationMessage(nm.getDst(),nm.getSrc(),
                    NegotiationMessageType.TERMINATE);
            tnm.timestamp = nm.timestamp;
            oos.writeObject(new PolicyEvent(tnm));
            oos.flush();
            return -1;
            //return false;
        }
        
		// Wait on Negotiation flag: maybe remove statements below and find some other way to get joinApprove
        int ctr2 = 0;
		while(negotiation) {
			try {
				if(Debug.on) Debug.println("ISISession",Debug.INFO,"Slept in negotiate(), second loop for " + ctr2++ + " seconds");
				Thread.sleep(1000); //yield to other threads
			} catch (InterruptedException e) {}
		}
        if(joinApprove)
            return 1;
        else
            return 0;
		//return joinApprove;
	}
	
	public void setNegotiationResult(boolean result)
	{
		negotiation = false;
		joinApprove = result;
	}
}
