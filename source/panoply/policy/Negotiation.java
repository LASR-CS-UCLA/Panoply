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
import java.util.Vector;
import java.util.concurrent.*;

import jpl.Compound;
import jpl.Util;
//import jpl.*;

import panoply.sphere.*;
import panoply.event.*;
import panoply.utils.StringTokenizer;
import panoply.utils.debug.*;

import analyzer.*;
import analyzer.log.AnalyzerEventCausalityCondition;
import analyzer.log.AnalyzerEventCausalityHolder;
import analyzer.log.AnalyzerEventParameter;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectState;
import analyzer.object.AnalyzerObjectType;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.CodeID;
import panoply.apps.analyzer.log.PanoplyLogger;

public class Negotiation extends Thread implements AnalyzerObject
{
    static final String ModuleName = "PolicyManagerNegotiator";
	public boolean TERMINATE_NEG;
	boolean initiatorFlag;
	boolean startedNegotiation = false;
    PriorityBlockingQueue<NegotiationMessage> mQueue;
    PolicyManager localPM;
    ISISession isi;
    FileWriter fw = null;
    NegotiationGUI ngui;
    long startTimestamp;
    Vector negTree = null;
    int numSteps = 0;
	
	int state;
	public Controller controller;
    String negotiator = "";
	
    // Results of running a test
    int numPoliciesExamined = 0;
    long timeLogProcess = 0;
    long timeLogTransit = 0;
    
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
					null,		// protocolID
					this,		// createdObject
					pm, 		// creatorObject
					null,		// unknown condition
					new AnalyzerEventCausalityHolder(this, ParameterName.NegotiationStart)		// extraParameter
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
					null, 		// protocolID
					this,		// createdObject
					pm, 		// creatorObject
					null,		// unknown condition
					new AnalyzerEventCausalityHolder(this, ParameterName.NegotiationStart)	// extra param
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
			PanoplyLogger.logPanoplyEventRecved(null, nm, null, this, null);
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
			PanoplyLogger.logPanoplyEventRecved(
					CodeID.P_NEGOTIATION_POLICY_EVT_REQ_RECV, 	// protocolID
					nm, null, this, null,
					new AnalyzerEventCausalityHolder(this, ParameterName.NegotiationStart)
					);			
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
		startedNegotiation = true;
		NegotiationMessage outMesg = controller.initNegMesg();
        outMesg.timestamp = startTime();
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyEventRecved(
				null,		// protocolID
				outMesg,	// analyzerEventInterface
				controller,	// sender
				this,		// receiver
				null		// unknown conditionEvent
				);
		state = PolicyManagerState.EXPECT;
        negTree = attachToTree(outMesg,negTree);
        numSteps++;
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
                            EventTimer et = null;
                            if(Sphere.SOCKET_TIMEOUT > 0)
                            {
                                et = new EventTimer(Constants.NEGREMOTETIMEOUT,mQueue,null);
                                et.start();
                            }
                            synchronized(mQueue) {
                                if(mQueue.peek() == null)
                                    mQueue.wait();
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
                    negTree = attachToTree(mrecv,negTree);
                    numSteps++;
                    interruptFlag = false;
	            	PanoplyAnalyzerEvent anaEvent = null;
		            if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventRecved(
		            		null,	// protocolID
		            		mrecv,	// analyzerEventInterface
		            		null,	// unknown sender
		            		this, 	// receiver
		            		msend	// conditional event
		            		);
	                if(Debug.on)
	                   Debug.println(ModuleName,Debug.MOREINFO,"("+this.getName() + ") Message received: " + mrecv);
                    if(fw != null)
                        fw.write("("+this.getName() + ") Message received: " + mrecv);
	    			if(mrecv.getType() == NegotiationMessageType.TERMINATE
	    					|| mrecv.getType() == NegotiationMessageType.TEST_TERMINATE)
	    			{
	    		        String negTest = SpherePrefs.getProperty("NegotiationTesting");
	    		        if(negTest != null && negTest.equals("on"))
	    		        {
	    		            controller.fullPolTreeDepth = controller.computePolicyTreeDepth(controller.reqTreeRoot);
	    		            try{Thread.sleep(4);} catch(InterruptedException ie) {ie.printStackTrace();}
	    		            File mark = new File(controller.localPolicy);
	    		            String dirname = mark.getParent();
	    		            String resultFile = dirname + "/dpr_results_";
	    		            if(startedNegotiation)
	    		                resultFile = resultFile + localPM.localSphereManager.sid.getReadablename();
	    		            else
	    		                resultFile = resultFile + (new SphereID(negotiator,true)).getReadablename() + "_opp";
	    		            try{
	    		                FileWriter fw = new FileWriter(resultFile,true);
	    		                fw.append(numSteps + " " + controller.fullPolTreeDepth + " " + controller.numPolTreeNodesExamined + " " +
	    		                        controller.numAlts + " " +  controller.numAltsExmd + " " + controller.numAltsExmdValid + " " +
	    		                        controller.validAltsCounter + " " + controller.numIntReq + " " + controller.numIntReqSat + " " +
	    		                        timeLogProcess + " " + timeLogTransit + "\n");
	    		                fw.close();
	    		            } catch(IOException ioe) {ioe.printStackTrace();}
    	                    controller.reset();
    	                    negTree = null;
    	                    numSteps = 0;
    	                    timeLogProcess = 0;
    	                    timeLogTransit = 0;
    		    			if(mrecv.getType() == NegotiationMessageType.TERMINATE){
    		    				if (PanoplyLogger.on){
    		    					Object holder = this;
    		    					if (isi!=null) holder = isi;
    		    					PanoplyLogger.logPanoplyEventProcessing(
    		    						null,													// protocolID
    		    						PanoplyAnalyzerEventTypes.PANOPLY_NEGOTIATION_TERMINATED,	// analyzerEventInterface
    		    						this, 													// sender
    		    						this, 													// processor
    		    						mrecv, 													// conditionEvent
    		    						new AnalyzerEventParameter(								// extra Parameter
    		    								new AnalyzerEventCausalityHolder(holder, ParameterName.NegotiationTerminate),	
    		    								new AnalyzerEventCausalityCondition(this, ParameterName.NegotiationStart)
    		    								)
    		    						);
    		    				}
     		    				break;
    		    			}
	    		        	if(!localPM.requests.isEmpty())
	    		        	{
    		        			String req = localPM.requests.remove(0);
    		        			if(req.startsWith("=="))
    		        			{
    		        				req = localPM.requests.remove(0);
    		        				if(startedNegotiation)
    		        				{
    		        					startedNegotiation = false;
    		        					localPM.changeSphereNegotiationProperties(false);
    		        				}
    		        				else
    		        				{
    		        					startedNegotiation = true;
    		        					localPM.changeSphereNegotiationProperties(true);
    		        				}
    		        			}
	    		        		prepareForNegotiation();
	    		        		if(startedNegotiation)
	    		        		{
	    		        			FileWriter fw = new FileWriter("test_req.pl",false);
	    		        			fw.write(req);
	    		        			fw.close();
	    		        			controller.addMemberRequestToFile();
	    		        			msend = startNegotiation();
	    		                    negSend(msend);
	    		                    negTree = attachToTree(msend,negTree);
	    		                    continue;
	    		        		}
	    		        		else
	    		        		{
	    		        			numSteps = 1;
	    		        			mrecv.setType(NegotiationMessageType.REQUEST);
	    		        		}
	    		        	}
	    		        }
	    		        else if(mrecv.getType() == NegotiationMessageType.TERMINATE){
		    				if (PanoplyLogger.on){
		    					Object holder = this;
		    					if (isi!=null) holder = isi;
		    					PanoplyLogger.logPanoplyEventProcessing(
		    						CodeID.P_NEGOTIATION_TERMINATED,						// protocolID
		    						PanoplyAnalyzerEventTypes.PANOPLY_NEGOTIATION_TERMINATED,	// analyzerEventInterface
		    						this, 													// sender
		    						this, 													// processor
		    						mrecv, 													// conditionEvent
		    						new AnalyzerEventParameter(								// extra Parameter
		    								new AnalyzerEventCausalityHolder(holder, ParameterName.NegotiationTerminate),	
		    								new AnalyzerEventCausalityCondition(this, ParameterName.NegotiationStart)
		    								)
		    						);
		    				}
		    				break;
	    		        }
	    			}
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
	                			null,		// protocolID
	                			msend,		// analyzerEventInterface
	                			null,	 	// sender
	                			this, 		// receiver
	                			anaEvent	// conditionEvent
	                			);
	                
                    numSteps++;
	                if(Debug.on)
	                    Debug.println(ModuleName,Debug.MOREINFO,"("+this.getName() + ") Sending Negotiation Message to " + mrecv.getSrc());
                    if(fw != null)
                        fw.write("("+this.getName() + ") Sending Negotiation Message to " + mrecv.getSrc() + "\n");
	    			
                    //Testing purposes
                    if(msend.getType() == NegotiationMessageType.TERMINATE)
	    			{
	    		        String negTest = SpherePrefs.getProperty("NegotiationTesting");
	    		        if(negTest != null && negTest.equals("on"))
	    		        {
	    		        	if(!localPM.requests.isEmpty())
    		        			msend.setType(NegotiationMessageType.TEST_TERMINATE);
	    		        }
	    			}

                    negSend(msend);
                    negTree = attachToTree(msend,negTree);
	    			if(msend.getType() == NegotiationMessageType.TERMINATE){
	    				if (PanoplyLogger.on){
	    					Object holder = this;
	    					if (isi!=null) holder = isi;
	    					PanoplyLogger.logPanoplyEventProcessing(
	    						null,													// protocolID
	    						PanoplyAnalyzerEventTypes.PANOPLY_NEGOTIATION_TERMINATED,	// analyzerEventInterface
	    						this, 													// sender
	    						this, 													// processor
	    						msend, 													// conditionEvent
	    						new AnalyzerEventParameter(								// extra Parameter
	    								new AnalyzerEventCausalityHolder(holder, ParameterName.NegotiationTerminate),	
	    								new AnalyzerEventCausalityCondition(this, ParameterName.NegotiationStart)
	    								)
	    						);
	    				}
	    				break;
	    			}
	            }
			}
            PolicyManager.unsetNegotiationIntent(new SphereID(negotiator,true));
	        if(Debug.on)
	            Debug.println(ModuleName,Debug.MOREINFO,"("+this.getName() +
                        ") Policy Manager: Negotiation Protocol terminated in " + numSteps + " steps");
            if(fw != null)
            {
                fw.write("Policy Manager: Negotiation Protocol terminated\n");
                fw.close();
            }
            if(Debug.on)
            {
                Debug.println(ModuleName,Debug.MOREINFO,"Negotiation TREE:\n-----------------");
                negTree = convertNegToPolicyTree(negTree);
                printTree(negTree);
                Debug.println(ModuleName,Debug.MOREINFO,"TREE Printed:\n--------------");
            }
            // Make sure that this particular negotiator assertion is removed when this thread dies
            controller.pEngine.removeStatement("negotiator('" + getName() + "','" + negotiator + "')");
            if(interruptFlag)
            {
            	synchronized(localPM.connectionMap)		// added by NAM NGUYEN to fix bug
            	{
            		localPM.connectionMap.remove(negotiator);
            	}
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
                	synchronized(localPM.connectionMap)		// added by NAM NGUYEN to fix bug
                	{
                		localPM.connectionMap.remove(negotiator);
                	}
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

                    	synchronized(localPM.connectionMap)		// added by NAM NGUYEN to fix bug
                    	{
                    		localPM.connectionMap.remove(negotiator);
                    	}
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

        	synchronized(localPM.connectionMap)		// added by NAM NGUYEN to fix bug
        	{
        		localPM.connectionMap.remove(negotiator);
        	}
            controller.updateRelationship("'" + negotiator + "'", -1, 1);
            return;
		}
	}
	
	public void handleMessage(NegotiationMessage nme)
	{        
        if (PanoplyLogger.on)
        	PanoplyLogger.logPanoplyEventRecved(
        			null,		// protocolID
        			nme,		// analyzerEventInterface
        			null,		// sender
        			this, 		// receiver
        			null		// condition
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
				null,		// protocolID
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
					null,		// protocolID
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
					null,		// protocolID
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
    
    private Vector attachToTree(NegotiationMessage nmesg, Vector negTree)
    {
        if(nmesg.getType() == NegotiationMessageType.OFFER)
        {
            if(negTree == null || negTree.size() == 0)
                return negTree;
            Vector children = (Vector) negTree.elementAt(3);
            int size = children.size();
            if(size == 0)
            {
                int nid = (Integer) negTree.elementAt(0);
                String childID = nmesg.getSrc();
                String parentID = negTree.elementAt(4).toString();
                int nent = nmesg.numberOfEntries();
                String[] ents = nmesg.entries();
                int[] eids = nmesg.entryIDs();
                for(int i=0;i<nent;i++)
                {
                    if(ents[i].equals("false"))
                    {   // Prune tree
                        if(nid == eids[i] && !(childID.equals(parentID)))
                            return null;
                    }
                }
                return negTree;
            }
            else
            {
                for(int i=0;i<children.size();i++)
                {
                    Vector vret = attachToTree(nmesg,(Vector) children.elementAt(i));
                    if(vret == null || vret.size() == 0)
                    {
                        children.remove(i);
                        i--;
                    }
                    else
                        children.set(i,vret);
                }
            }
            return negTree;
        }
        if(!(nmesg.getType() == NegotiationMessageType.REQUEST ||
                nmesg.getType() == NegotiationMessageType.POLICY))
            return negTree;
        if(negTree == null || negTree.size() == 0)
        {
            negTree = new Vector(5,0);
            negTree.addElement(-1);
            negTree.addElement(-1);
            negTree.addElement("");
            int nent = nmesg.numberOfEntries();
            Vector children = new Vector(nent,0);
            String[] ents = nmesg.entries();
            int[] eids = nmesg.entryIDs();
            for(int i=0;i<nent;i++)
            {
                Vector estr = new Vector(5,0);
                estr.addElement(eids[i]);
                estr.addElement(nmesg.getEntryRef(eids[i]));
                //estr.addElement(ents[i]);
                String formattedEntry = controller.generateLocalQuery(nmesg,i);
                Compound cfe = (Compound) Util.textToTerm(formattedEntry);
                formattedEntry = cfe.arg(2).toString();
                estr.addElement(formattedEntry);
                estr.addElement(new Vector(0,1));
                estr.addElement(nmesg.getSrc());
                children.addElement(estr);
            }
            negTree.addElement(children);
            negTree.addElement("");
            return negTree;
        }
        Vector children = (Vector) negTree.elementAt(3);
        int size = children.size();
        int vid = (Integer) negTree.elementAt(0);
        String parentID = negTree.elementAt(4).toString();
        String childID = nmesg.getSrc();
        int nent = nmesg.numberOfEntries();
        int[] eids = nmesg.entryIDs();
        boolean added = false;
        for(int j=0;j<nent;j++)
        {
            int mref = nmesg.getEntryRef(eids[j]);
            if(mref == vid && !(childID.equals(parentID)))
            {
                Vector estr = new Vector(5,0);
                estr.addElement(eids[j]);
                estr.addElement(mref);
                //estr.addElement(nmesg.entries()[j]);
                String formattedEntry = controller.generateLocalQuery(nmesg,j);
                Compound cfe = (Compound) Util.textToTerm(formattedEntry);
                formattedEntry = cfe.arg(2).toString();
                estr.addElement(formattedEntry);
                estr.addElement(new Vector(0,1));
                estr.addElement(nmesg.getSrc());
                Vector parent = (Vector) negTree.elementAt(3);
                parent.addElement(estr);
                negTree.set(3,parent);
                added = true;
            }
        }
        if(added)
            return negTree;
        boolean changed = false;
        for(int i=0;i<size;i++)
        {
            Vector v = (Vector) children.elementAt(i);
            Vector subtree = attachToTree(nmesg,v);
            if(subtree != null)
            {
                children.set(i,subtree);
                changed = true;
                break;
            }
        }
        if(changed)
        {
            negTree.set(3,children);
            return negTree;
        }
        else
            return null;
    }
    
    Vector convertNegToPolicyTree(Vector tree)
    {
        if(tree == null)
            return null;
        if(tree.size() == 0)
            return tree;
        Vector child = (Vector) tree.elementAt(3);
        int cs = child.size();
        if(cs == 0)
            return null;
        String policy = tree.elementAt(2).toString() + " :- ";
        for(int i=0;i<child.size();i++)
        {
            Vector cchild = (Vector) child.elementAt(i);
            String cpred = cchild.elementAt(2).toString();
            if(policy.endsWith(":- "))
                policy = policy + cpred;
            else
                policy = policy + "," + cpred;
            Vector ret = convertNegToPolicyTree(cchild);
            if(ret == null)
            {
                child.remove(i);
                i--;
            }
            else
                child.set(i,ret);
        }
        tree.set(2,policy);
        return tree;
    }
    
    void printTree(Vector tree)
    {
        if(tree == null)
            return;
        if(tree.size() == 0)
            return;
        int id = (Integer) tree.elementAt(0);
        if(id < 0)
            Debug.println(ModuleName,Debug.MOREINFO,"START --> " + tree.elementAt(2));
        else
        {
            String entry = tree.elementAt(2).toString();
            Debug.println(ModuleName,Debug.MOREINFO," --> " + id + ": " + entry);
        }
        Vector child = (Vector) tree.elementAt(3);
        int cs = child.size();
        if(cs == 0)
        {
            Debug.println(ModuleName,Debug.MOREINFO,"");
            return;
        }
        for(int i=0;i<cs;i++)
            printTree((Vector) child.elementAt(i));
    }
}