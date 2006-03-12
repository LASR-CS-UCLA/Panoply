/*
 */
package panoply.event;


import java.util.EventListener;

import panoply.sphere.SphereID;


/**
 */
public abstract class EventReceiver  {
    
    public abstract void queueEvent(Event evt);
    public abstract int[] getEventInterest();
    public abstract String[] getUserInterest();
    public boolean isActive() { return true; } 
	//public abstract SphereID getSphereID();
}

