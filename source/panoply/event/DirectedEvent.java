package panoply.event;

import java.util.Vector;

import panoply.sphere.SphereID;
import panoply.utils.debug.Debug;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.log.PanoplyLogger;

public class DirectedEvent extends Event {

    //TerminationCondition
    //Packaged Event
    
    Vector address = null;

    //Simple directed event  - reverse source routing using the visited 
	//path of the first event, send the new event
    public DirectedEvent(Event origevent, Event newevent) { 
        super();
        
        directed = true;
        attachment = newevent;
        setType(EventType.DIRECTED); //mark us as directed
        
        if(origevent.paired) newevent.setUserType(origevent.getUniqueID().toString());
        
        //if this event is a response, set the userType flag to the UID of the original
        
        address = (Vector) origevent.visitedSpheres.clone();
        
        //get the return address from the original event
        
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this, null, newevent);
    }
    public DirectedEvent(Event evt, SphereID[] path) {
        super();
        directed = true;
        attachment = evt;
        
        setType(EventType.DIRECTED);
        address = new Vector(path.length);
        if(evt.paired) { this.paired = true;
        this.uid = evt.uid;
        
        }
        //this.dumpAddress();
        //if(Debug.on)
        for(int i = 0; i<path.length; i++) {
            address.add(i,path[path.length-i-1]);
        }
        
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this, null, evt);
    }
    
    public boolean hasNextSphere() {
        if(address.isEmpty()) 
            return false;
        return true;
    }
    
    public SphereID getNextSphere() {
        SphereID next = (SphereID) address.lastElement();
        address.setSize(address.size()-1);
        return next;
    }
    
    public SphereID destination() {
    	if (address.size()==0) return null;
        return (SphereID) address.elementAt(0);
    }
    
    public void dumpAddress() {
        if(Debug.on) Debug.println("DirectedEvent",Debug.DETAIL,"Address is of length " + address.size());
            for(int i = 0;i < address.size();i++)
          Debug.println("DirectedEvent",Debug.DETAIL,"Sphere: " + (SphereID) address.elementAt(i));
    }
    
    public Event extractEvent() {
        Event evt = (Event) attachment;
        //if(Debug.on) Debug.println("DirectedEvent:  Extracting "  + evt.getType() +"," +evt.getSubType());
        evt.visitedSpheres = this.visitedSpheres; //copy the event path to the extract event
        //evt.setUserType(userType);//set userType so we look for userType receivers
        return evt;
    }
    
    public Event getEmbeddedEvent() {
        Event evt = (Event) attachment;
        return evt;
    }
    
    public void embedEvent(Event evt) {
        setAttachment(evt);
    }
}
