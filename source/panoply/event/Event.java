/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;

import java.io.Serializable;
import java.util.Vector;

import panoply.sphere.SphereID;
import panoply.security.UniqueID;
import java.rmi.server.*;
import java.rmi.dgc.*;
import panoply.sphere.Sphere;

public class Event implements Comparable, Serializable {
    
    public enum EventType { SECURITY, DOORMAN, POLICY, MEMBERSHIP, 
        				    EXTERNAL, EVENT, APPLICATION, DIRECTED }
    //SECURITY -- security updates, firewall changes, alerts, etc.
    //DOORMAN  -- control events to the doorman
    //POLICY   -- negotiation, policy updates, etc.
    //MEMBERSHIP -- changes in membership structure
    //EXTERNAL -- external observances, mobility events, beacons, etc.
    //EVENT -- event registration, etc
    //APPLICATION -- application-level events

    //MEMBERSHIP
    //SECURITY
    
    public enum EventSubType { START, STOP, PAUSE, BACK, FORWARD, 
                               SET, GET, UPDATE, DISCOVERY, REGISTER,  
                               UNREGISTER, REQUEST, RESPONSE, IN, OUT, 
                               ERROR, SUCCESS}
   
    //long serialVersionUID = 
    EventType type;
    EventSubType subType;
    String supplemental;
    public SphereID eventproducer; //who created this event?
    //EventSignature signature; //signature over the serialized event
    
    long eventID;
    public Object attachment;
    protected Vector visitedSpheres = new Vector<SphereID>(5);
    protected UniqueID uid;
    public boolean paired = false;
    public boolean directed = false;
    
    public Event() {
        super();
        eventproducer = new SphereID(Sphere.getSpherename());
        uid = new UniqueID();
    };
    
    public Event(EventType et, EventSubType est) {
        super();
        eventproducer = new SphereID(Sphere.getSpherename());
        type = et;
        subType = est;
        supplemental = null;

    };

    public Event(EventType et, String supp) {
        super();
        eventproducer = new SphereID(Sphere.getSpherename());
        type = et;
        supplemental = supp;

    }
    
    public UniqueID getUniqueID() {
        return uid;   
    }

    
    public int compareTo(Object evt) {
        try {
            return type.compareTo(((Event) evt).type);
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

    public EventSubType getSubType() {
        return subType;
    }

    public void setSubType(EventSubType subType) {
        this.subType = subType;
    }

    public String getSupplemental() {
        return supplemental;
    }

    public void setSupplemental(String supplemental) {
        this.supplemental = supplemental;
    }

    public EventType getType() {
        return type;
    }

    public void setType(EventType type) {
        this.type = type;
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
        for(int i = 0;i < visitedSpheres.size();i++)
            System.out.println("Sphere: " + (SphereID) visitedSpheres.elementAt(i));
    }
    
    public SphereID[] getVisitedSpheres() {
        int vsnum = visitedSpheres.size();
        SphereID [] path = new SphereID[vsnum];
        for(int i = 0; i<vsnum; i++) {
            path[i] = (SphereID) visitedSpheres.elementAt(i);
        }
        return path;
    }
}
