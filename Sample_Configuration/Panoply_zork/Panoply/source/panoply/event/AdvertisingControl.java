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
public class AdvertisingControl extends DoormanEvent {
	/**
	 * 
	 */

		
	public static final int PHY = 0x00000001;
	public static final int UDPBC  = 0x00000010;
	public static final int UDPMC  = 0x00000100;
	int flags;
	String gid = null;
	long interval;
	boolean repeat = false;
	
	public AdvertisingControl(EventSubType subType) {
        super();
        this.type.val = EventType.DOORMAN;
        this.subType.val = EventSubType.ADVERTISING;
        this.attachment = subType;
	}
	
	public void setGid(String gid) {
		this.gid = gid;
	}
	
	public String getGid() {
		return gid;
	}
	
	public void setFlags(int flags) {
		this.flags = flags;
	}

	public int getFlags() {
		return flags;
	}

	public long getInterval() {
		return interval;
	}

	public void setInterval(long interval) {
		this.interval = interval;
	}

	public boolean isRepeat() {
		return repeat;
	}

	public void setRepeat(boolean repeat) {
		this.repeat = repeat;
	}
        
        }
    
