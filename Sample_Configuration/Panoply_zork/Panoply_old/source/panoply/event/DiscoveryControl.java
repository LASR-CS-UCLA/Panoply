/*
 * Created on Feb 11, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.event;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class DiscoveryControl extends DoormanEvent {
	/**
	 * 
	 */
	private static final long serialVersionUID = 3257853160134423604L;
		
	public static final int PHY = 0x00000001;    //Physical-layer beacon
	public static final int UDPBC  = 0x00000010; //Broadcast UDP
	public static final int UDPMC  = 0x00000100; //Multicast UDP
	
	int flags;
	
	public DiscoveryControl(EventSubType subType) {
        super();
        this.type.val = EventType.DOORMAN;
        this.subType.val = EventSubType.DISCOVERY;
        this.attachment = subType;
	}
	
	public void setFlags(int flags) {
		this.flags = flags;
	}

	public int getFlags() {
		return flags;
	}
        
        }
    
