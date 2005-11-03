package panoply.event;

import java.io.Serializable;

public class EventPropagation implements Serializable {
   
    /**
	 * 
	 */
	private static final long serialVersionUID = 3256728364067729715L;
	//Propagation rules
    public static long NOPROPAGATE = 0x00000000;
    public static long BROADCAST   = 0x00000001;
    
    //Propagation scope
    public static long PHYSICAL = 0x00000000; //local sphere[s] hosting connectivity
    public static long SOCIAL =   0x00000001; //social groups, organizations
    public static long DEVICE =   0x00000010; //the local device
    public static long PERSONAL = 0x00000100; //all of my devices in proximity
    public static long IDENTITY = 0x00001000; //all of my devices
    
    public long propagationRule;
    public long propagationScope;
    
}
