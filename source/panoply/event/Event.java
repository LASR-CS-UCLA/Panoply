/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;

import java.io.Serializable;


/**

 */
public class Event implements Comparable, Serializable {
    public enum EventType { SECURITY, DOORMAN, POLICY, MEMBERSHIP, 
        				    EXTERNAL, EVENT, APPLICATION }
    //SECURITY -- security updates, firewall changes, alerts, etc.
    //DOORMAN  -- control events to the doorman
    //POLICY   -- negotiation, policy updates, etc.
    //MEMBERSHIP -- changes in membership structure
    //EXTERNAL -- external observances, mobility events, beacons, etc.
    //EVENT -- event registration, etc
    //APPLICATION -- application-level events

    //MEMBERSHIP
    //SECURITY
    
    public enum EventSubType { START, STOP, UPDATE, REGISTER, REQUEST, RESPONSE, IN, OUT}
    
    public EventType type;
    public EventSubType subType;
    public String supplemental;
    
    long eventID;
    public Object attachment;
    
    private static final long serialVersionUID = 2001L; //Serializable interface
    
    public Event() {
        type = EventType.APPLICATION;
        supplemental = null;
    };
    
    public int compareTo(Object evt) {
        try {
            return type.compareTo(((Event) evt).type);
        } catch (ClassCastException ce) {
            return 0; //objects are incomparable
        }
    }
}
