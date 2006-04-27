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

/**
 * @author vrama
 *
 */
public class EventPolicyMediator extends Thread
{
    static final String ModuleName = "EventPolicyMediator";
    static Event currEvent;
    PolicyManager pm;
    
    /**
     * 
     */
    public EventPolicyMediator(Event evt, PolicyManager polm)
    {
        super();
        currEvent = evt;
        pm = polm;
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
                    evtPermit.put(currEvent.eventproducer,"yes");
                    evtPermit.notifyAll();
                }
            }
            else
            {
                synchronized(evtPermit)
                {
                    evtPermit.put(currEvent.eventproducer,"no");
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
}
