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
import java.util.concurrent.*;
import java.lang.*;
import java.net.*;
import jpl.*;

import panoply.sphere.*;
import panoply.event.*;
import panoply.utils.debug.*;

class Negotiation extends Thread
{
	public boolean TERMINATE_NEG;
	boolean initiatorFlag;
    PriorityBlockingQueue<NegotiationMessage> mQueue;
    PolicyManager localPM;
    ISISession isi;
	
	int state;
	Controller controller;
    
    private void initDatabase()
    throws Exception
    {
        controller.localPolicy = (String)(Sphere.getProperty("HomeDirectory")) + "source/panoply/policy/database/policy.pl";
        File lp = new File(controller.localPolicy);
        if(!lp.exists())
        {
            if(Debug.on)
                Debug.println("Policy Manager: Initializing Policy Database for Negotiation");
            lp.createNewFile();
        }
        controller.reqFile = (String)(Sphere.getProperty("HomeDirectory")) + "source/panoply/policy/database/requests.pl";
        File lp1 = new File(controller.reqFile);
        if(!lp1.exists())
        {
            if(Debug.on)
                Debug.println("Policy Manager: Initializing Requests for Negotiation");
            lp1.createNewFile();
        }
        controller.addSrcToFile("'" + Sphere.getSpherename() + "'");
    }
	
	/* Starts a new thread (state machine) and starts negotiation.
	 */
	public Negotiation(PolicyManager pm)
	throws Exception
	{
	    localPM = pm;
		controller = new Controller();
		state = PolicyManagerState.START;
		initiatorFlag = true;
		JPL.setDTMMode(false);
        initDatabase();
        //create message queue
        mQueue = new PriorityBlockingQueue<NegotiationMessage>(100);
	}

    /* Starts a new thread (state machine) and starts negotiation.
	 */
	public Negotiation(PolicyManager pm, NegotiationMessage nm)
	throws Exception
	{
	    localPM = pm;
		controller = new Controller();
		state = PolicyManagerState.START;
		initiatorFlag = false;
		JPL.setDTMMode(false);
        initDatabase();
        controller.addDstToFile("'" + nm.getSrc() + "'");
        //create message queue
        mQueue = new PriorityBlockingQueue<NegotiationMessage>(100);
        mQueue.offer(nm);
	}
	
	public Negotiation(PolicyManager pm, NegotiationMessage nm, Object attachment)
    throws Exception
    {
        localPM = pm;
        isi = (ISISession)attachment;
        controller = new Controller();
        state = PolicyManagerState.START;
        initiatorFlag = false;
        JPL.setDTMMode(false);
        initDatabase();
        controller.addDstToFile("'" + nm.getSrc() + "'");
        //create message queue
        mQueue = new PriorityBlockingQueue<NegotiationMessage>(100);
        mQueue.offer(nm);
    }

    // Temporary placeholder for getting Policy Manager
	// ready for negotiation; only one client at a time.
	public void prepareForNegotiation()
	{
		state = PolicyManagerState.START;
        controller.success = false;
	}

	public NegotiationMessage startNegotiation()
	{
		state = PolicyManagerState.INITIATE;
		NegotiationMessage outMesg = controller.initNegMesg();
		state = PolicyManagerState.EXPECT;
		return outMesg;
	}

	public void negSend(NegotiationMessage mesg)
	throws IOException
	{
	    // Do something to verify that the source and destination fields in the parameter are set correctly.
	    PolicyEvent pevt = new PolicyEvent(mesg);
	    localPM.sendEvent(pevt);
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
            mrecv = mQueue.poll();
            if(mrecv == null)
            { //nothing in the queue
                try {
                    Thread.sleep(1000); //yield to other threads
                } catch (InterruptedException e) {} 
                continue; 
            } else
            {
                if(Debug.on)
                    Debug.println("Policy Manager: Processing Negotiation Message from " + mrecv.getSrc());
    			if(mrecv.getType() == NegotiationMessageType.TERMINATE)
    				break;
                msend = processMessage(mrecv);
    			//msend = new NegotiationMessage(Sphere.getSpherename(), mrecv.getSrc(), 0);
                if(Debug.on)
                    Debug.println("Policy Manager: Sending Negotiation Message to " + mrecv.getSrc());
                negSend(msend);
    			if(msend.getType() == NegotiationMessageType.TERMINATE)
    				break;
            }
		}
        if(Debug.on)
            Debug.println("Policy Manager: Negotiation Protocol terminated");
        // If the negotiation was for join, set the argument based on result
        // and communicate result to local ISISession.
        if(isi != null)
            isi.setNegotiationResult(controller.success);
		}catch(Exception e) {System.out.println(e.getMessage());}
	}
	
	public void handleMessage(NegotiationMessage nme)
	{
	    mQueue.offer(nme);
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
	{	// Checks whether the message is malformed. For now a placeholder that always returns true.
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