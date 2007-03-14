/**
 * 
 */
package panoply.policy;

import java.util.Hashtable;

import panoply.event.Event;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.PolicyEvent;
import panoply.sphere.SphereID;
import panoply.utils.debug.Debug;

import analyzer.*;
import panoply.apps.analyzer.*;

/**
 * @author vrama
 *
 */
public class EventPolicyMediator extends Thread implements AnalyzerObject
{
    static final String ModuleName = "EventPolicyMediator";
    static Hashtable currEventList = new Hashtable();
    static int eventCount = 0;
    int myEventCount;
    Event currEvent;
    SphereID currEventRecipient;
    //static Event currEvent;
    //static SphereID currEventRecipient;
    PolicyManager pm;
    
    // for AnalyzerObject
	String uniqueIDString = null;
	AnalyzerObjectType objectType = null;
    
    /**
     * 
     */
    public EventPolicyMediator(SphereID id, Event evt, PolicyManager polm)
    {
        super("EventPolicyMediator");
        currEventRecipient = id;
        currEvent = evt;
        currEventList.put(new Integer(eventCount),currEvent);
        myEventCount = eventCount;
        eventCount++;
        pm = polm;
        
		if (PanoplyLogger.on) {
			uniqueIDString = (new java.rmi.dgc.VMID()).toString();
			objectType = new AnalyzerObjectType(this.getClass().getCanonicalName());
			PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				polm, 		// creatorObject
				evt			// conditionEvent
				); 
		}
    }

    public static Event currentEvent(int id)
    {
        return (Event)currEventList.get(new Integer(id));
    }
    
    /*public static Event currentEvent()
    {
        return currEvent;
    }*/
    
    public void run()
    {
        Hashtable<SphereID,String> evtPermit = pm.evtPermit;
        //String passQuery = "action(pass,event)";
        String passQuery = "action(pass,event," + myEventCount + ")";
        try{
            Negotiation nthr = pm.oneNegThread();
            QueryResult pqr = nthr.controller.pEngine.queryResult("",passQuery);
            if(pqr.count >= 0)
            {
                synchronized(evtPermit)
                {
                    evtPermit.put(currEventRecipient,"yes");
                    evtPermit.notifyAll();
                }
            }
            else
            {
                // If the event originated within our own sphere or was started by one of our applications,
                // drop it and reject passage
                if(currEvent.sourcesphere.equals(pm.localSphereManager.sid))
                {
                    synchronized(evtPermit)
                    {
                        evtPermit.put(currEventRecipient,"no");
                        evtPermit.notifyAll();
                    }
                    return;
                }

                // Firt try to negotiate with the source of the event for unsatisfied conditions
                NegotiationMessage nm = new NegotiationMessage("'" + currEvent.sourcesphere + "'",
                        "'" + pm.localSphereManager.sid + "'", NegotiationMessageType.REQUEST);
                nm.sidType = Constants.SPHERE;
                nm.didType = Constants.SPHERE;
                nm.addEntry("action(order,pass,event)",Constants.startUniqueRequestIDCount);
                nm.setOption("r",Constants.startUniqueRequestIDCount);

        		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(
        				nm,	// createdObject
        				this, 	// creatorObject
        				null	// unknown conditionEvent
        				);
        		
                PolicyEvent pe = new PolicyEvent(nm);
                pe.eventproducer = currEvent.sourcesphere;
                pm.queueEvent(pe);
                Negotiation negWait = null;
                while(negWait == null)
                {
                    try{
                        Thread.sleep(1000);     //Yield to other threads
                    }catch(InterruptedException ie) {ie.printStackTrace();}
                    negWait = pm.connectionMap.get(pe.eventproducer.toString());
                }
                while(negWait.isAlive())
                {
                    try{
                        Thread.sleep(1000);     //Yield to other threads
                    }catch(InterruptedException ie) {ie.printStackTrace();}
                }
                synchronized(evtPermit)
                {
                    NegotiationMessage rmesg = pm.localTriggerEventResponse.get(pe.eventproducer.toString()).coreMessage();
                    String result = rmesg.getEntry(Constants.startUniqueRequestIDCount);
                    if(result.equals("true"))
                        evtPermit.put(currEventRecipient,"yes");
                    else
                        evtPermit.put(currEventRecipient,"no");
                    evtPermit.notifyAll();
                }
                return;
            }
        } catch(Exception e) {e.printStackTrace();}
        if(currEvent.getUserType().equals("DoorControl"))
        {
            if(currEvent.getTypeVal() == EventType.APPLICATION)
            {
                if(currEvent.getSubTypeVal() == EventSubType.START)
                {
                    try{
                        Negotiation n = pm.oneNegThread();
                        QueryResult qr = n.controller.pEngine.queryResult("","door(D)");
                        if(qr.count > 0)
                        {
                            if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Door '" + 
                                    qr.result[0].get("D") + "' opened");
                            n.controller.pEngine.addStatement("openD('" + qr.result[0].get("D") + "')");
                        }
                    } catch(Exception e) {e.printStackTrace();}
                }
                else if(currEvent.getSubTypeVal() == EventSubType.STOP)
                {
                    try{
                        Negotiation n = pm.oneNegThread();
                        QueryResult qr = n.controller.pEngine.queryResult("","door(D)");
                        if(qr.count > 0)
                        {
                            if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Door '" + 
                                    qr.result[0].get("D") + "' closed");
                            n.controller.pEngine.addStatement("closeD('" + qr.result[0].get("D") + "')");
                        }
                    } catch(Exception e) {e.printStackTrace();}
                }
            }
        }
    }
	
    // for AnalyzerObject interface
	public String getAnalyzerObjectID(){
		return uniqueIDString;
	}

    // for AnalyzerObject interface
	public AnalyzerObjectType getAnalyzerObjectType(){
		return objectType;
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
