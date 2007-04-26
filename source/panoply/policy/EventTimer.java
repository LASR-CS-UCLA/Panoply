/**
 * 
 */
package panoply.policy;

import panoply.event.Event;
import panoply.event.EventReceiver;
import panoply.sphere.ISISession;
import panoply.utils.debug.Debug;

/**
 * @author vrama
 *
 */
public class EventTimer extends Thread
{
    static final String ModuleName = "EventTimer";
    long time;     // seconds
    Object erobj;
    Event evt;
    
    public EventTimer(long t, Object er, Event e)
    {
        super("EventTimer");
        time = t;
        erobj = er;
        evt = e;
    }
    
    public void run()
    {
        long sleepTime = System.currentTimeMillis();
        if(Debug.on) Debug.println(ModuleName,Debug.INFO,"Must send an Event to " +
                erobj.getClass() + " after " + time + " seconds");
        try{
            sleep(1000*time);
        } catch(InterruptedException ie) {
            if(Debug.on)
                Debug.println(ModuleName,Debug.INFO,"Interrupted after " + 
                        (System.currentTimeMillis() - sleepTime) + " milliseconds!");
            return;
        }
        if(erobj instanceof EventReceiver)
            ((EventReceiver)erobj).queueEvent(evt);
        else
        {
            synchronized(erobj)
            {
                erobj.notifyAll();
            }
        }
    }
}