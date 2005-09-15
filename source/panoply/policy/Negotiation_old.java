/* This class is a Thread that serves as a container for a particular session
 * of the PolicyManager that negotiates with exactly one external party (sphere).
 * 
 * @author vrama
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */

package panoply.policy;

import java.io.*;
import java.util.*;
import java.lang.*;
import java.net.*;
import jpl.*;
import jpl.fli.*;

class Negotiation_old extends Thread
{
	Socket conn = null;
	ObjectOutputStream outConn = null;
	ObjectInputStream inConn = null;
	
	public boolean TERMINATE_NEG;
	boolean initiatorFlag;
	
	int state;
	Controller controller;
	
	/* This constructor is used only if the Policy Manager works independent of the Sphere.
	 * Each thread listens on a ServerSocket and establishes a TCP channel to another Policy
	 * Manager.
	 */
	public Negotiation_old(Socket s, boolean initiator)
	throws Exception
	{
		controller = new Controller(getName(), "");
		state = PolicyManagerState.START;
		conn = s;
		initiatorFlag = initiator;
        /*String argv[] = new String[6];
        argv[0] = "pl";
        argv[1] = "-nosignals";
        argv[2] = "-nodebug";
        argv[3] = "-q";
        argv[4] = "-g";
        argv[5] = "true";
		Prolog.set_default_init_args(argv);
		JPL.setDTMMode(false);*/
        controller.reqFile = "database/requests.pl";
		
        if(s == null)
            return;
        
		if(initiator)
		{
			outConn = new ObjectOutputStream(conn.getOutputStream());
			inConn = new ObjectInputStream(conn.getInputStream());
			controller.localPolicy = "database/client_policy.pl";
		}
		else
		{
			inConn = new ObjectInputStream(conn.getInputStream());
			outConn = new ObjectOutputStream(conn.getOutputStream());
			controller.localPolicy = "database/server_policy.pl";
		}
	}
	
	// Temporary placeholder for getting Policy Manager
	// ready for negotiation; only one client at a time.
	public void prepareForNegotiation()
	{
		state = PolicyManagerState.START;
	}

	public NegotiationMessage startNegotiation()
	{
		state = PolicyManagerState.INITIATE;
		NegotiationMessage outMesg = controller.initNegMesg();
        System.out.println(outMesg);
		state = PolicyManagerState.EXPECT;
		return outMesg;
	}

	public void negSend(NegotiationMessage mesg)
	throws IOException
	{
		outConn.writeObject(mesg);
		outConn.flush();
	}
	
	public NegotiationMessage negRecv()
	throws IOException, ClassNotFoundException
	{
		return (NegotiationMessage)inConn.readObject();
	}

	public void run()
	{
		NegotiationMessage msend = null;
		NegotiationMessage mrecv = null;
		
		try{
		prepareForNegotiation();
		if(initiatorFlag)
		{
			msend = startNegotiation();
			negSend(msend);
		}
		while(true)
		{
			mrecv = negRecv();
			System.out.println("RECEIVED:\n---------\n" + mrecv);
			msend = processMessage(mrecv);
			if(mrecv.getType() == NegotiationMessageType.TERMINATE)
				break;
			negSend(msend);
		    System.out.println("SENT:\n----------\n" + msend);
			if(msend.getType() == NegotiationMessageType.TERMINATE)
				break;
		}
		System.out.println("Protocol terminated");
		}catch(Exception e) {System.out.println(e.getMessage());}
	}
	
	public NegotiationMessage processMessage(NegotiationMessage mesg)
	throws Exception
	{
		NegotiationMessage reply = null;
		
		// Check if there's something wrong with the message
		// that makes it's processing impossible or futile
		if(!verifyIntegrity(mesg))
			return null;
	
		switch(state)
		{
			case PolicyManagerState.START:
				if(mesg.getType() == NegotiationMessageType.REQUEST)
				{
					state = PolicyManagerState.SERVICE;
					reply = serviceRequest(mesg);
					return reply;
				}
				else if(mesg.getType() == NegotiationMessageType.OFFER ||
					mesg.getType() == NegotiationMessageType.POLICY)
				{
					state = PolicyManagerState.PROCESS;
					reply = processReply(mesg);
					return reply;
				}
				break;

			case PolicyManagerState.SERVICE:
				// Do this later; if we actually
				// receive a message asynchronously
				// while servicing a request, then
				// queue up the message.
				break;

			case PolicyManagerState.EXPECT:
				if(mesg.getType() == NegotiationMessageType.REQUEST)
				{
					state = PolicyManagerState.SERVICE;
					reply = serviceRequest(mesg);
					return reply;
				}
				else if(mesg.getType() == NegotiationMessageType.OFFER ||
					mesg.getType() == NegotiationMessageType.POLICY)
				{
					state = PolicyManagerState.PROCESS;
					reply = processReply(mesg);
					return reply;
				}
				else if(mesg.getType() == NegotiationMessageType.TERMINATE)
				{
					processFinal(mesg);
					return null;
				}
				break;

			case PolicyManagerState.PROCESS:
				// Do this later; if we actually
				// receive a message asynchronously
				// while servicing a request, then
				// queue up the message.
				break;
			
			case PolicyManagerState.STOP:
				break;

			default:
				break;
		}
		
		return null;
	}

	boolean verifyIntegrity(NegotiationMessage mesg)
	{
		return true;
	}
	
	NegotiationMessage serviceRequest(NegotiationMessage mesg)
	{
		// Add something to preprocess message to extract semantic information like requests and source ID.
		NegotiationMessage reply = controller.serviceRequest(mesg);
		state = PolicyManagerState.EXPECT;
		return reply;
	}

	NegotiationMessage processReply(NegotiationMessage mesg)
	{
		// Add something to preprocess message to extract semantic information like requests and source ID.
		NegotiationMessage reply = null;
		
		if(mesg.getType() == NegotiationMessageType.OFFER)
		{
			// Extract info from message
			// Process offer wrt relevant requests
			// and context
			
			reply = controller.processOffer(mesg);
		}
		else if (mesg.getType() == NegotiationMessageType.POLICY)
		{
			// Extract info from message
			// Process policy in proper
			// context of the negotiation
			
			reply = controller.processPolicy(mesg);
		}
		else if (mesg.getType() == NegotiationMessageType.TERMINATE)
		{
			// Extract info from message
			// Process termination
			
			processFinal(mesg);
			reply = null;
		}
		state = PolicyManagerState.EXPECT;
		return reply;
	}

	void processFinal(NegotiationMessage mesg)
	{
	}
}
