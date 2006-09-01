/**
 * 
 */
package panoply.policy;

import java.util.Hashtable;

import panoply.event.Event;
import panoply.event.EventSubType;
import panoply.event.EventType;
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
    static Event currEvent;
    static SphereID currEventRecipient;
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
        pm = polm;
        
		if (PanoplyLogger.on) {
			PanoplyLogger.logPanoplyObjectCreated(
				this,		// createdObject
				polm, 		// creatorObject
				evt			// conditionEvent
				); 
			uniqueIDString = (new java.rmi.dgc.VMID()).toString();
			objectType = new AnalyzerObjectType(this.getClass().getCanonicalName());
		}
    }

    public static Event currentEvent()
    {
        return currEvent;
    }
    
    public void run()
    {
        Hashtable<SphereID,String> evtPermit = pm.evtPermit;
        String passQuery = "action(pass,event)";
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
                synchronized(evtPermit)
                {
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
}
