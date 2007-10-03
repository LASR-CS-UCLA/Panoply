package panoply.event;
import java.io.Serializable;

public class EventSubType implements Serializable {
    /**
     * 
     */
    private static final long serialVersionUID = 3257290218804556595L;
    public final static String[] EventSubTypeNames = {"START", 
                                                      "STOP", 
                                                      "PAUSE", 
                                                      "BACK", 
                                                      "FORWARD", 
                                                      "SET", 
                                                      "GET", 
                                                      "UPDATE", 
                                                      "DISCOVERY",
                                                      "ADVERTISING",
                                                      "REGISTER", 
                                                      "UNREGISTER", 
                                                      "REQUEST", 
                                                      "RESPONSE", 
                                                      "IN",
                                                      "OUT",
                                                      "ERROR",
                                                      "SUCCESS",
                                                      "FAILURE",
                                                      "REFRESH",
                                                      "QUERY",
                                                      "ADDLOCDB",
                                                      "RELOADDB",
                                                      "REMOVE",
                                                      "RESCUE",
                                                      "LOCATIONMODE",
                                                      "MANUALLOC"                                                      
                                                        };
    public final static int UNDEFINED = -1;
    public final static int START = 0;
    public final static int STOP = 1;
    public final static int PAUSE = 2;
    public final static int BACK = 3;
    public final static int FORWARD = 4;
    public final static int SET = 5;
    public final static int GET = 6;
    public final static int UPDATE = 7;
    public final static int DISCOVERY = 8;
	public final static int ADVERTISING = 9;
    public final static int REGISTER = 10;
    public final static int UNREGISTER = 11;
    public final static int REQUEST = 12;
    public final static int RESPONSE = 13;
    public final static int IN = 14;
    public final static int OUT = 15;
    public final static int ERROR = 16;
    public final static int SUCCESS = 17;
    public final static int FAILURE = 18;
    public final static int REFRESH = 19;
    public final static int QUERY = 20;
    public final static int ADDLOCDB = 21;
    public final static int RELOADDB = 22;
    public final static int REMOVE = 23;
	public final static int RESCUE = 24;
	public final static int LOCATIONMODE = 25;
	public final static int MANUALLOC = 26;
    
    public final static int VALUES = 27;	// number of subtypes in use -- increment when new values are added
    
    public int val;
    //START, STOP, PAUSE, BACK, FORWARD, 
    //                           SET, GET, UPDATE, DISCOVERY, REGISTER,  
    //                           UNREGISTER, REQUEST, RESPONSE, IN, OUT, 
    //                           ERROR, SUCCESS}
    
    public EventSubType(int value) {
        val = value;
    }

    public static int[] values() {
        int vals[] = new int[VALUES];
        for(int i = 0; i<VALUES;i++) {
            vals[i] = i;
        }
        return vals;
    }
    
    public String toString() {
        if(val < 0) return "UNDEFINED";
        else return EventSubTypeNames[val];
    }
    
    public static int parseEventSubType(String esubtype) {
        for(int i = 0; i<VALUES; i++)
            if(EventSubTypeNames[i].equals(esubtype)) return i;
        return -1;
    }
}
