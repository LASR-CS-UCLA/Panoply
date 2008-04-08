/*
 */
package panoply.event;


import panoply.apps.analyzer.event.EventToDrop;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.apps.analyzer.log.ProtocolID;


/**
 */
public abstract class EventReceiver extends EventSender  {
    
	public static int UNDEFINED_SPHERE = -1;
	public static int LOCATION_SPHERE = 0;
	public static int DEVICE_SPHERE = 1;
	public static int SOCIAL_SPHERE = 2;
	public static int APPLICATION = 3;
	public static int SPHERE_COMPONENT = 4;
	
	public int getType() { return SPHERE_COMPONENT; } 
	
	public boolean logEventQueued(Event evt){
    	if (PanoplyLogger.on){
			if (EventToDrop.match(eventToDropList, evt, null, this)){
				System.out.println("Dropping event " + evt + " per request");
				return false;
			}
			if ((evt.getTypeVal() == EventType.APPLICATION) &&
					(DropEvent.USER_TYPE_DROP_EVENT.equals(evt.getUserType()))){
				super.handleDropEvent((DropEvent) evt);
			}
			
    		PanoplyLogger.logPanoplyEventRecved (ProtocolID.P_EVENT_RECEIVER, evt, null, this, null);    		
    	} 
    	return true;
	}
    public void queueEvent(Event evt) {
    	logEventQueued(evt);
    }
    public abstract int[] getEventInterest();
    public abstract String[] getUserInterest();
    public boolean isActive() { return true; } 
	//public abstract SphereID getSphereID();
}

