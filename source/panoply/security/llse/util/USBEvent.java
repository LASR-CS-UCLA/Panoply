package  panoply.security.llse.util;

import java.util.*;

/**
 * USBEvent.java
 * <p>
 * Created on May 28, 2005, 12:10 PM
 * @author Glenn Glazer
 */
public class USBEvent extends EventObject {  
    
    private int IN=1;
    private int OUT=0;
    private boolean sourceLock = false;
    private boolean stateLock = false;
    private boolean mntLock = false;
    protected int STATE;  
    protected String mntPoint;
    private boolean sourceState = false;
    
    /**
     * Named Constructor
     * @param devName Device whose events are to be watched.
     */
    public USBEvent(String devName) {
        super(devName);
        STATE=OUT;
    }
    /**
     * Anonymous Constructor
     */
    public USBEvent () {
        //hacking around the fact that I want to create an event object, but set source later
        super("null");
        this.STATE = this.OUT;
    }

    //NOTE: the methods in this class are "half" synchronized in order to allow
    //multiple reads after writes (e.g., reader rather than consumer)
    //the lock vars control synchronized access:
    //the *State variables ensure that no reads occur before at least one write
    //and that no reads occur after the drive is removed 
    /**
     * Change device to be watched.
     * @param devName Name of new device to be watched.
     */
    public synchronized void setName (String devName) {
        while (sourceLock == true) {
            try {
                wait();
            } catch (InterruptedException ie) {
                //desired behavior, no handling
            }
        }       
        this.source = devName;
        notifyAll();
    }
    
    /**
     * Get the name of the device this event watches.
     * @return Name of the device being watched.
     */
    public synchronized String getName () {
        sourceLock = true;
        notifyAll();
        sourceLock = false;
        return this.source.toString();
    }
    
    //to write, stateLock false
    /**
     * Sets the state of the device to either IN or OUT
     * @param s Devices can have a state of IN (1) or OUT (2)
     */
    public synchronized void setState(int s) {       
        while (stateLock == true) {
            try {
                wait();
            } catch (InterruptedException ie) {
                //desired behavior, no handling
            }
        }       
        this.STATE=s;
        stateLock = true;
        notifyAll();
    }
    
    /**
     * Gets the state of the device.
     * @return The state of the device as IN (1) or OUT (0)
     */
    public synchronized int getState() {
        stateLock = true;
        int ret = this.STATE;
        notifyAll();
        stateLock = false;
        return ret;
    }
    
    /**
     * Sets the mount point for this device.
     * @param m The new path for this device.
     */
    public synchronized void setMntPoint(String m) {
        while (mntLock == true) {
            try {
                wait();
            } catch (InterruptedException ie) {
                //desired behavior, no handling
            }
        }
        //deliberately being casual about excess file separators
        //OS will resolve ///foo to /foo
        this.mntPoint=m+System.getProperty("file.separator");
        mntLock = true;
        notifyAll();
    }
    
    /**
     * Gets the path to the device.
     * @return The path to the device.
     */
    public synchronized String getMntPoint() {
        mntLock = true;
        String ret = this.mntPoint;
        notifyAll();
        mntLock = false;
        return ret;
    }
          
    /**
     * Debugging function, returns all interesting state of the object.
     * @return A concatentated string of the other getter methods.
     */
    public synchronized String getAll() {
        //no need to double wait, just rely on other get methods' waits
        return this.getName()+" state: "+this.getState()+" mntPoint: "+this.getMntPoint();
    }
    
    /**
     * Resets event object.  Sets members to false/zero.
     */
    public synchronized void reset() {
        this.STATE = 0;
        this.mntPoint = null;
        this.stateLock = false;
        this.mntLock = false;
    }
    
}
