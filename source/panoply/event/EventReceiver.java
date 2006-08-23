/*
 */
package panoply.event;


import java.util.EventListener;

import panoply.apps.analyzer.PanoplyTraceLogger;
import panoply.sphere.SphereID;
import panoply.utils.debug.*;
import analyzer.trace.*;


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
    public void queueEvent(Event evt) {
    	if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventRecved (evt, this, null);
    }
    public abstract int[] getEventInterest();
    public abstract String[] getUserInterest();
    public boolean isActive() { return true; } 
	//public abstract SphereID getSphereID();
}

