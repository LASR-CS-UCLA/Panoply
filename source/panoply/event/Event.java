/**
 * Event.java
 * Created on Feb 11, 2005
 *
 * Superclass of all events.
 *
 */
package panoply.event;

import java.io.Serializable;
import java.util.Vector;

import panoply.sphere.SphereID;
import panoply.security.UniqueID;
import panoply.sphere.Sphere;

public class Event implements Comparable, Serializable, Cloneable {
    
    /**
     * Set Serialization UID so we can modify Event w/o causing serialization issues.
     */
    private static final long serialVersionUID = 3835159454009405750L;

   // public enum EventType { SECURITY, DOORMAN, POLICY, MEMBERSHIP, 
      //  				    EXTERNAL, EVENT, APPLICATION, DIRECTED }
    //SECURITY -- security updates, firewall changes, alerts, etc.
    //DOORMAN  -- control events to the doorman
    //POLICY   -- negotiation, policy updates, etc.
    //MEMBERSHIP -- changes in membership structure
    //EXTERNAL -- external observances, mobility events, beacons, etc.
    //EVENT -- event registration, etc
    //APPLICATION -- application-level events

    //MEMBERSHIP
    //SECURITY
    
    //public enum EventSubTypeType { START, STOP, PAUSE, BACK, FORWARD, 
    //                           SET, GET, UPDATE, DISCOVERY, REGISTER,  
    //                           UNREGISTER, REQUEST, RESPONSE, IN, OUT, 
    //                           ERROR, SUCCESS}
   

    EventType type;
    EventSubType subType;
    String userType;
    public SphereID eventproducer; //what sphere created this event?
    public transient Object producingobject = null;
    //EventSignature signature; //signature over the serialized event
    
    long eventID;
    public Object attachment;
    
    protected Vector visitedSpheres = new Vector(5);
    protected UniqueID uid;
    public boolean paired = false;
    public boolean directed = false;
    
    public Event() {
        super();
        eventproducer = new SphereID(Sphere.getSpherename());
        uid = new UniqueID();
        type = new EventType(EventType.UNDEFINED);
        subType = new EventSubType(EventSubType.UNDEFINED);
    };
    
    public Event(EventType et, EventSubType est) {
        super();
		uid = new UniqueID();
        type = new EventType(EventType.UNDEFINED);
        subType = new EventSubType(EventSubType.UNDEFINED);
		eventproducer = new SphereID(Sphere.getSpherename());
        if(et!=null)
			type = et;
        if(est!=null)
			subType = est;        
		userType = null;
		
    };

    public Event(EventType et, String supp) {
        super();
		uid = new UniqueID();
        type = new EventType(EventType.UNDEFINED);
        subType = new EventSubType(EventSubType.UNDEFINED);
        eventproducer = new SphereID(Sphere.getSpherename());
        if(et!=null)
			type = et;
        userType = supp;
    }
    
    public UniqueID getUniqueID() {
        return uid;   
    }

    
    public int compareTo(Object evt) {
        try {
        Event event = (Event) evt;
        if(type.val < event.type.val) return -1;
        if(type.val == event.type.val) return 0;
        else return 1; 
        } catch (ClassCastException ce) {
            return 0; //objects are incomparable
        }
    }

    public Object getAttachment() {
        return attachment;
    }

    public void setAttachment(Object attachment) {
        this.attachment = attachment;
    }

    public int getTypeVal() {
        return type.val;
    }
    
    public int getSubTypeVal() {
        return subType.val;
    }
    public EventSubType getSubType() {
        return subType;
    }

    public void setSubType(int value) {
        this.subType.val = value;
    }

    public String getUserType() {
        if(userType !=null)
			return userType;
        else return "";
    }

    public void setUserType(String usertype) {
        this.userType = usertype;
    }

    public EventType getType() {
        return type;
    }

    public void setType(int value) {
        this.type.val = value;
    }

    public void visitedSphere(SphereID sid) {
        visitedSpheres.add(0,sid);
    }
    
    public boolean checkVisit(SphereID sid) {
        if(visitedSpheres.contains(sid))
            return true;
        else return false;
        
    }
    
    public Vector getPath() {
        return visitedSpheres;
    }
    public void resetVisit() {
        visitedSpheres.remove(0);
    }
    
    public void dumpPath() {
        System.out.println("Path is length: " + visitedSpheres.size());
        for(int i = 0;i < visitedSpheres.size();i++)
            System.out.println("Sphere: " + visitedSpheres.elementAt(i));
    }
    
    public SphereID[] getVisitedSpheres() {
        int vsnum = visitedSpheres.size();
        SphereID [] path = new SphereID[vsnum];
        for(int i = 0; i<vsnum; i++) {
            path[i] = (SphereID) visitedSpheres.elementAt(i);
        }
        return path;
    }
    public String toString() {

		return type.toString() + "," 
		+ subType.toString();
    }
    
    
}
