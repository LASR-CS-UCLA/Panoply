package panoply.event;

import java.io.Serializable;

public class EventType implements Serializable{

    /**
     * 
     */
    private static final long serialVersionUID =  -5656743116826990414L;
    public final static String[] EventTypeNames = {"SECURITY",
                                                   "DOORMAN", 
                                                   "POLICY", 
                                                   "MEMBERSHIP", 
                                                   "EXTERNAL", 
                                                   "EVENT", 
                                                   "APPLICATION", 
                                                   "DIRECTED", 
                                                   "STATE", 
                                                   "HEARTBEAT", 
                                                   "CONTEXT",
                                                   "LOCATION",
                                                   "CACHE",
                                                   "TIMEWARP",
                                                   "SPHEREMANAGEMENT",
                                                   "COMPONENT",
                                                   "ANALYZERLOGCOLLECT",
                                                   "CREDENTIAL",
                                                   "CONNECTIVITY",
                                                   "DROPEVENT"
                                                   };
    
    /*
     * If Event types are added here, add the string representation to EventTypeNames
     */
    public final static int UNDEFINED = -1;
    public final static int SECURITY = 0;
    public final static int DOORMAN = 1;
    public final static int POLICY = 2;
    public final static int MEMBERSHIP = 3;
    public final static int EXTERNAL = 4;
    public final static int EVENT = 5;
    public final static int APPLICATION = 6;
    public final static int DIRECTED = 7;
    public final static int STATE = 8;
    public final static int HEARTBEAT = 9;
    public final static int CONTEXT = 10;
    public final static int LOCATION = 11;
    public final static int CACHE = 12;
	public final static int TIMEWARP = 13;
	public final static int SPHEREMANAGEMENT = 14; 
	public final static int COMPONENT = 15;
	public final static int ANALYZERLOGCOLLECT = 16;
    public final static int CREDENTIAL = 17;
	public final static int CONNECTIVITY = 18;
	public final static int DROPEVENT = 19;
    public final static int VALUES = 20; //total number of values -- update when new entries are added
    
    public int val;
    
    public EventType(int value) {
        val = value;
    }
    
    public static int[] values() {
        int vals[] = new int[VALUES];
        for(int i = 0; i<VALUES;i++) {
            vals[i] = i;
        }
        return vals;
    }
    
    public static String getName(int value) {
        if(value<0) return "UNDEFINED";
        else return EventTypeNames[value];
    }
    
    public String toString() {
        if(val<0) return "UNDEFINED";
        else return EventTypeNames[val];
    }
 
    public static int parseEventType(String etype) {
        for(int i = 0; i<VALUES; i++)
            if(EventTypeNames[i].equals(etype)) return i;
        return -1;
    }
}
