package panoply.event;

import java.util.Vector;

import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;

public class DirectedEvent extends Event {

    //TerminationCondition
    //Packaged Event
    
    Vector returnAddress = null;
    public DirectedEvent(Event event) { 
        super();
        directed = true;
        attachment = event;
        setType(Event.EventType.DIRECTED);
        if(event.paired) setSupplemental(event.getUniqueID().toString());
        returnAddress = (Vector) event.visitedSpheres.clone();
    }
    
    public boolean hasNextSphere() {
        if(returnAddress.isEmpty()) 
            return true;
        return false;
    }
    
    public SphereID getNextSphere() {
        SphereID next = (SphereID) returnAddress.lastElement();
        returnAddress.setSize(returnAddress.size()-1);
        return next;
    }
    
    public Event extractEvent() {
        Event evt = (Event) attachment;
        evt.visitedSpheres = this.visitedSpheres; //copy the event path to the extract event
        return evt;
    }
}
