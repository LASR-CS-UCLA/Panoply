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
public class Event implements Comparable {
    public enum EventType { SECURITY, DOORMAN, POLICY, MEMBERSHIP, 
        				    EXTERNAL, REQUEST, APPLICATION }
    //SECURITY -- security updates, firewall changes, alerts, etc.
    //DOORMAN  -- control events to the doorman
    //POLICY   -- negotiation, policy updates, etc.
    //MEMBERSHIP -- changes in membership structure
    //EXTERNAL -- external observances, mobility events, beacons, etc.
    //REQUEST -- event registration, attestation request, other queries
    //APPLICATION -- application-level events
    public enum EventSubType { START, STOP, UPDATE }
    
    EventType type;
    EventSubType subType;
    String supplemental;
    
    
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
