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
import java.util.concurrent.*;
//import jpl.*;

import panoply.sphere.*;
import panoply.event.*;
import panoply.utils.debug.*;

import analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.log.PanoplyLogger;

public class Negotiation extends Thread implements AnalyzerObject
{
    static final String ModuleName = "PolicyManagerNegotiator";
	public boolean TERMINATE_NEG;
	boolean initiatorFlag;
    PriorityBlockingQueue<NegotiationMessage> mQueue;
    PolicyManager localPM;
    ISISession isi;
    FileWriter fw = null;
    NegotiationGUI ngui;
    long startTimestamp;
	
	int state;
	public Controller controller;
    String negotiator = "";
	
    // for AnalyzerObject
	String uniqueIDString = null;
	AnalyzerObjectType objectType = null;
	
	/* Constructors for creating new threads (state machine).
	 */
	public Negotiation(PolicyManager pm)
	throws Exception
	{
		super("Negotiation " + pm.negotiationCounter++);
		
	    localPM = pm;
		controller = new Controller(getName(), localPM.localSphereManager.sid.toString(), localPM.backEndPolicyEngine);
		state = PolicyManagerState.START;
		initiatorFlag = true;
        // Set "don't-tell-me" to false, so that we get bindings of system (underscored) variables in our queries
		//JPL.setDTMMode(false);
        localPM.backEndPolicyEngine.setJPLModeToFalse();
        //create message queue
        mQueue = new PriorityBlockingQueue<NegotiationMessage>(100);
        
		if (PanoplyLogger.on) {
			uniqueIDString = (new java.rmi.dgc.VMID()).toString();
			objectType = new AnalyzerObjectType(this.getClass().getCanonicalName());
			PanoplyLogger.logPanoplyObjectCreated(
					this,		// createdObject
					pm, 		// creatorObject
					null		// unknown condition
					); 
			// must be placed after the controller is set
			PanoplyLogger.logPanoplyObjectCreated(
					controller,		// createdObject
					this, 			// creatorObject
					null			// unknown condition
					); 
		}
        startTimestamp = System.currentTimeMillis();
	}

    public Negotiation(PolicyManager pm, String sid, boolean init)
    throws Exception
    {
		super("Negotiation " + pm.negotiationCounter++);
		
        localPM = pm;
        controller = new Controller(getName(), localPM.localSphereManager.sid.toString(), localPM.backEndPolicyEngine);
        state = PolicyManagerState.START;
        initiatorFlag = init;
        // Set "don't-tell-me" to false, so that we get bindings of system (underscored) variables in our queries
        //JPL.setDTMMode(false);
        localPM.backEndPolicyEngine.setJPLModeToFalse();
        controller.addDstToFile("'" + sid.toString() + "'");
        negotiator = sid;
        PolicyManager.setNegotiationIntent(new SphereID(negotiator,true));
        String startGUI = SpherePrefs.getProperty("ViewNegotiationGUI");
        if(startGUI == null)
            startGUI = "no";
        if(startGUI.equals("yes"))
        {
            ngui = new NegotiationGUI(new SphereID(sid,true));
            (new Thread(ngui, ngui.getAppName())).start();
        }
        //create message queue
        mQueue = new PriorityBlockingQueue<NegotiationMessage>(100);
        
		if (PanoplyLogger.on) {
			uniqueIDString = (new java.rmi.dgc.VMID()).toString();
			objectType = new AnalyzerObjectType(this.getClass().getCanonicalName());
			PanoplyLogger.logPanoplyObjectCreated(
					this,		// createdObject
					pm, 		// creatorObject
					null		// unknown condition
					); 			
			// must be placed after the controller is set
			PanoplyLogger.logPanoplyObjectCreated(
					controller,		// createdObject
					this, 			// creatorObject
					null			// unknown condition
					); 
		}
        startTimestamp = System.currentTimeMillis();
    }
    
	public Negotiation(PolicyManager pm, NegotiationMessage nm)
	throws Exception
	{
		super("Negotiation " + pm.negotiationCounter++);
		
	    localPM = pm;
		controller = new Controller(getName(), localPM.localSphereManager.sid.toString(), localPM.backEndPolicyEngine);
		state = PolicyManagerState.START;
		initiatorFlag = false;
        // Set "don't-tell-me" to false, so that we get bindings of system (underscored) variables in our queries
		//JPL.setDTMMode(false);
        localPM.backEndPolicyEngine.setJPLModeToFalse();
        controller.addDstToFile(nm.getSrc());
        negotiator = controller.removeApostrophes(nm.getSrc());
        PolicyManager.setNegotiationIntent(new SphereID(negotiator,true));
        String startGUI = SpherePrefs.getProperty("ViewNegotiationGUI");
        if(startGUI == null)
            startGUI = "no";
        if(startGUI.equals("yes"))
        {
            ngui = new NegotiationGUI(new SphereID(Controller.removeApostrophes(nm.getSrc()),true));
            (new Thread(ngui, ngui.getAppName())).start();
        }
        //create message queue
        mQueue = new PriorityBlockingQueue<NegotiationMessage>(100);
        
		if (PanoplyLogger.on) {
			uniqueIDString = (new java.rmi.dgc.VMID()).toString();
			objectType = new AnalyzerObjectType(this.getClass().getCanonicalName());
			PanoplyLogger.logPanoplyObjectCreated(
					this,		// createdObject
					pm, 		// creatorObject
					null		// unknown condition
					); 
			// must be placed after the controller is set
			PanoplyLogger.logPanoplyObjectCreated(
					controller,		// createdObject
					this, 			// creatorObject
					null			// unknown condition
					); 
			PanoplyLogger.logPanoplyEventRecved(nm, this);
		}
		
        startTimestamp = nm.timestamp;
        if(ngui != null)
            ngui.queueEvent(new PolicyEvent(nm));
        handleMessage(nm);
	}
	
	public Negotiation(PolicyManager pm, NegotiationMessage nm, Object attachment)
    throws Exception
    {
		super("Negotiation " + pm.negotiationCounter++);
		
        localPM = pm;
        controller = new Controller(getName(), localPM.localSphereManager.sid.toString(), localPM.backEndPolicyEngine);
        if(attachment instanceof ISISession)
            isi = (ISISession)attachment;
        else if(attachment instanceof NegotiationMessage)
            controller.initialize((NegotiationMessage) attachment);
        state = PolicyManagerState.START;
        initiatorFlag = false;
        // Set "don't-tell-me" to false, so that we get bindings of system (underscored) variables in our queries
        //JPL.setDTMMode(false);
        localPM.backEndPolicyEngine.setJPLModeToFalse();
        controller.addDstToFile(nm.getSrc());
        negotiator = controller.removeApostrophes(nm.getSrc());
        PolicyManager.setNegotiationIntent(new SphereID(negotiator,true));
        String startGUI = SpherePrefs.getProperty("ViewNegotiationGUI");
        if(startGUI == null)
            startGUI = "no";
        if(startGUI.equals("yes"))
        {
            ngui = new NegotiationGUI(new SphereID(Controller.removeApostrophes(nm.getSrc()),true));
            (new Thread(ngui, ngui.getAppName())).start();
        }
        //create message queue
        mQueue = new PriorityBlockingQueue<NegotiationMessage>(100);
        
		if (PanoplyLogger.on) {
			uniqueIDString = (new java.rmi.dgc.VMID()).toString();
			objectType = new AnalyzerObjectType(this.getClass().getCanonicalName());
			PanoplyLogger.logPanoplyObjectCreated(
					this,		// createdObject
					pm, 		// creatorObject
					null		// unknown condition
					); 
			// must be placed after the controller is set
			PanoplyLogger.logPanoplyObjectCreated(
					controller,		// createdObject
					this, 			// creatorObject
					null			// unknown condition
					); 
			PanoplyLogger.logPanoplyEventRecved(nm, this);
		}
		
        startTimestamp = nm.timestamp;
        if(ngui != null)
            ngui.queueEvent(new PolicyEvent(nm));
        handleMessage(nm);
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
        outMesg.timestamp = startTime();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
				outMesg,	// analyzerEventInterface
				controller,	// sender
				this,		// receiver
				null		// unknown conditionEvent
				);
		state = PolicyManagerState.EXPECT;
		return outMesg;
	}

	public void negSend(NegotiationMessage mesg)
	throws IOException
	{
        mesg.timestamp = startTimestamp;
	    // Do something to verify that the source and destination fields in the parameter are set correctly.
	    PolicyEvent pevt = new PolicyEvent(mesg);
        if(isi == null)
            pevt.setAttachment(null);
        else
            pevt.setAttachment(isi);
        
        try{
        	if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventSending(
        			pevt,		// analyzerEventInterface
        			this, 		// sender
        			localPM, 	// receiver
        			mesg		// conditionEvent
        			);
            if(ngui != null)
                ngui.queueEvent(pevt);
            localPM.sendEvent(this, pevt);
        } catch(Exception e) {e.printStackTrace();}
	}
	
	public void run()
	{
		NegotiationMessage msend = null;
		NegotiationMessage mrecv = null;
		
		try{
			prepareForNegotiation();
            String negMesgLog = SpherePrefs.getProperty("NegotiationMessagesLogFile");
            if(negMesgLog != null && fw == null)
                fw = new FileWriter(negMesgLog);
            boolean interruptFlag = false;
			if(initiatorFlag)
			{
				msend = startNegotiation();

                if (PanoplyLogger.on && msend!=null)
                	PanoplyLogger.logPanoplyObjectCreated(msend);
                
				negSend(msend);                
                
                if(Debug.on)
                    Debug.println(ModuleName,Debug.MOREINFO,"("+this.getName() + ") Sending Negotiation Message to " + msend.getDst());
                if(fw != null)
                    fw.write("("+this.getName() + ") Sending Negotiation Message to " + msend.getDst() + "\n");
			}
			while(true)
			{
	            mrecv = mQueue.poll();
	            if(mrecv == null)
	            {
                    if(interruptFlag)   // Timeout
                    {
                        if(Debug.on)
                            Debug.println(ModuleName, Debug.WARNING, "("+this.getName() + ") Remote message timeout. Quitting negotiation!");
                        break;
                    }
                    //nothing in the queue
	                try {
                            EventTimer et = new EventTimer(Constants.NEGREMOTETIMEOUT,mQueue,null);
                            et.start();
                            synchronized(mQueue) {
                                if(mQueue.peek() == null)
                                    mQueue.wait();
                                et.interrupt();
                                interruptFlag = true;
                            }
	                } catch (InterruptedException e) {}
	                continue; 
	            } else
	            {
                    interruptFlag = false;
	            	PanoplyAnalyzerEvent anaEvent = null;
		            if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventRecved(
		            		mrecv,	// analyzerEventInterface
		            		null,	// unknown sender
		            		this, 	// receiver
		            		msend	// conditional event
		            		);
	                if(Debug.on)
	                   Debug.println(ModuleName,Debug.MOREINFO,"("+this.getName() + ") Message received: " + mrecv);
                    if(fw != null)
                        fw.write("("+this.getName() + ") Message received: " + mrecv);
	    			if(mrecv.getType() == NegotiationMessageType.TERMINATE)
	    				break;
                    try{
                        msend = processMessage(mrecv);
                    } catch(Exception e)
                    {
                        e.printStackTrace();
                        interruptFlag = true;
                        if(Debug.on)
                            Debug.println(ModuleName, Debug.WARNING, "("+this.getName() + ") Policy Engine failure. Quitting negotiation!");
                        break;
                    }
	                
	                if (PanoplyLogger.on && msend!=null)
	                	PanoplyLogger.logPanoplyEventRecved(
	                			msend,		// analyzerEventInterface
	                			null,	 	// sender
	                			this, 		// receiver
	                			anaEvent	// conditionEvent
	                			);
	                
	                if(Debug.on)
	                    Debug.println(ModuleName,Debug.MOREINFO,"("+this.getName() + ") Sending Negotiation Message to " + mrecv.getSrc());
                    if(fw != null)
                        fw.write("("+this.getName() + ") Sending Negotiation Message to " + mrecv.getSrc() + "\n");
	                negSend(msend);
	    			if(msend.getType() == NegotiationMessageType.TERMINATE)
	    				break;
	            }
			}
            PolicyManager.unsetNegotiationIntent(new SphereID(negotiator,true));
	        if(Debug.on)
	            Debug.println(ModuleName,Debug.MOREINFO,"("+this.getName() + ") Policy Manager: Negotiation Protocol terminated");
            if(fw != null)
            {
                fw.write("Policy Manager: Negotiation Protocol terminated\n");
                fw.close();
            }
            // Make sure that this particular negotiator assertion is removed when this thread dies
            controller.pEngine.removeStatement("negotiator('" + getName() + "','" + negotiator + "')");
            if(interruptFlag)
            {
                localPM.connectionMap.remove(negotiator);
                controller.updateRelationship("'" + negotiator + "'", -1, 1);
                return;
            }
	        // If the negotiation was for join, set the argument based on result
	        // and communicate result to local ISISession.
	        if(isi != null)
            {
	            isi.setNegotiationResult(controller.success);
	            if(!(controller.success))
                {
	                localPM.connectionMap.remove(negotiator);
                    controller.updateRelationship("'" + negotiator + "'",-1,1);
                }
            }
            else
            {
                // Check if membership has been revoked through re-negotiation
                if(controller.negotiationForMembership(""))
                {
                    if(!(controller.success))
                    {
                        localPM.connectionMap.remove(negotiator);
                        controller.updateRelationship("'" + negotiator + "'",-1,1);
                        String name = (new SphereID(negotiator,true)).getReadablename();
                        localPM.localSphereManager.relationmanager.disconnectHandle(name);
                    }
                }
            }
		} catch(Exception e) {
            if(Debug.on)
            {
                Debug.println(ModuleName,Debug.WARNING,"("+this.getName() + ")\n"+e.getMessage());
                e.printStackTrace();
            }
            PolicyManager.unsetNegotiationIntent(new SphereID(negotiator,true));
            localPM.connectionMap.remove(negotiator);
            controller.updateRelationship("'" + negotiator + "'", -1, 1);
            return;
		}
	}
	
	public void handleMessage(NegotiationMessage nme)
	{        
        if (PanoplyLogger.on)
        	PanoplyLogger.logPanoplyEventRecved(
        			nme,		// analyzerEventInterface
        			this 		// receiver
        			);
		
        synchronized(mQueue) {
            mQueue.offer(nme);
            mQueue.notifyAll();
        }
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
		
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
				reply,		// analyzerEventInterface
				controller,	// sender
				this,		// receiver
				mesg		// conditionEvent
				);
		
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
			
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
					reply,		// analyzerEventInterface
					controller,	// sender
					this,		// receiver
					mesg		// conditionEvent
					);
		}
		else if(mesg.getType() == NegotiationMessageType.POLICY)
		{
			// Extract info from message
			// Process policy in proper
			// context of the negotiation
			
			reply = controller.processPolicy(mesg);
			
			if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
					reply,		// analyzerEventInterface
					controller,	// sender
					this,		// receiver
					mesg		// conditionEvent
					);
		}
		else if(mesg.getType() == NegotiationMessageType.TERMINATE)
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
	
    long startTime()
    {
        return startTimestamp;
    }
    
    // for AnalyzerObject interface
	public String getAnalyzerObjectID(){
		return uniqueIDString;
	}

    // for AnalyzerObject interface
	public AnalyzerObjectType getAnalyzerObjectType(){
		return objectType;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAttribute()
	 */
	public String getAnalyzerObjectAttribute(){
		return null;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAttribute(java.lang.String)
	 */
	public void setAnalyzerObjectAttribute(String newattr){
	}

	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#isObjectStateAllowed()
	 */
	public boolean isObjectStateAllowed() {
		// TODO Auto-generated method stub
		return false;
	}
	
	/*
	 * (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getAnalyzerObjectState()
	 * implement AnalyzerObject
	 * 
	 * not used now
	 * 
	 */
	public AnalyzerObjectState getAnalyzerObjectState(){
		return null;
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#setAnalyzerObjectState(analyzer.AnalyzerObjectState)
	 * 
	 * not used now
	 * 
	 */
	public void setAnalyzerObjectState(AnalyzerObjectState newState){
		
	}
	
	/* (non-Javadoc)
	 * @see analyzer.AnalyzerObject#getDisplayTitle()
	 */
	public String getDisplayTitle(){
		return toString();
	}
}