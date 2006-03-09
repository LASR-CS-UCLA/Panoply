/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;

import java.util.Vector;




/**
 The EventInterest event registers interest in a set of events.
 Event interest is specified either as application-specific event strings, or in the form:
 event:<base event type> i.e., event:LOCATION
 
 The EventInterest event is handled by the outbound and inbound sphere handle and the attachment is encapsulated 
 inside an EventReceiver.
 */
public class EventInterest extends Event{
	
	public EventInterest(String[] keys) {
        super();
        type.val=EventType.EVENT;
        subType.val=EventSubType.REGISTER;
        this.attachment=keys;
	
    }
    
	public EventInterest(String[] keys, Event evt) {
        super();
        type.val=EventType.EVENT;
        subType.val=EventSubType.REGISTER;
        this.attachment=keys;
		this.visitedSpheres = evt.visitedSpheres;
		
    }
    public static int [] extractEventInterest(String []interest) {
        int evtvals[] = new int[EventType.VALUES];
        
        
        //KFE SHORT CIRCUIT OUT
        if(true) return new int[0];
        //KFE
        
        for(int j = 0; j<interest.length; j++) {
            if(interest[j].startsWith("event:")) {
                int colonidx = interest[j].indexOf(":");
                int evtval = EventType.parseEventType(interest[j].substring(colonidx+1));
                if(evtval>-1) evtvals[evtval] = 1;
            }
        }
        
        //count up how many return vals
        int count = 0;
        for(int i = 0; i < EventType.VALUES;i++) 
            if(evtvals[i]!=0) count++;
        //create the return data structure
        int retvals[] = new int[count];
        //fill it in
        for(int i=0,c=0; i < EventType.VALUES;i++) 
            if(evtvals[i]!=0) retvals[c++] = i;
    
        return retvals;
    }
    
    public static String [] extractSuppInterest(String []interest) {
        //count how many entries
        int count  = 0;
        for(int j = 0; j<interest.length; j++) 
            if(!interest[j].startsWith("event:")) {
                count++;
            }
        //create the data structure
        String retval[] = new String[count];
        //fill it in
        for(int j = 0, k=0; j<interest.length; j++) 
            if(!interest[j].startsWith("event:")) {
                retval[k++] = interest[j];
            }
        return retval;
    }
}
