package panoply.event;

import java.util.Vector;

import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;
import panoply.utils.debug.Debug;

public class DirectedEvent extends Event {

    //TerminationCondition
    //Packaged Event
    
    Vector address = null;

    //Simple directed event  - reverse source routing using the visited path of the first event, send the new event
    public DirectedEvent(Event origevent, Event newevent) { 
        super();
        directed = true;
        attachment = newevent;
        setType(Event.EventType.DIRECTED); //mark us as directed
        
        if(origevent.paired) setSupplemental(origevent.getUniqueID().toString());
        
        //if this event is a response, set the supplemental flag to the UID of the original
        
        address = (Vector) origevent.visitedSpheres.clone();
        System.out.println(supplemental);
        //get the return address from the original event
    }
    public DirectedEvent(Event evt, SphereID[] path) {
        super();
        directed = true;
        attachment = evt;
        
        setType(Event.EventType.DIRECTED);
        address = new Vector(path.length);
        if(evt.paired) { this.paired = true;
        this.uid = evt.uid;
        
        }
        this.dumpAddress();
        if(Debug.on)
        for(int i = 0; i<path.length; i++) {
            address.add(i,path[path.length-i-1]);
//            System.out.println("DE: " + path[i]);
//            
        }
//        System.out.println("");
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
    
    public void dumpAddress() {
        if(Debug.on) Debug.println("Address:");
        for(int i = 0;i < address.size();i++)
            System.out.println("Sphere: " + (SphereID) address.elementAt(i));
    }
    
    public Event extractEvent() {
        Event evt = (Event) attachment;
        if(Debug.on) Debug.println("DirectedEvent:  Extracting "  + evt.getType() +"," +evt.getSubType());
        evt.visitedSpheres = this.visitedSpheres; //copy the event path to the extract event
        evt.setSupplemental(supplemental);//set supplemental so we look for supplemental receivers
        return evt;
    }
}
