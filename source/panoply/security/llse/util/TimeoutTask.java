package panoply.security.llse.util;

import java.util.*;
import javax.crypto.*;

/**
 * TimeoutTask.java
 * <p>
 * Created on June 18, 2005, 10:47 AM
 * @author glenn glazer
 */

//utility class to run timeout thread
public class TimeoutTask extends TimerTask {
    
    Integer key;
    Map<Integer, String> pMap = null;
    Map<Integer, KeyAgreement> kMap = null;
    Map<Integer, Timer> tMap = null;
    
    /**
     * Creates a new instance of TimeoutTask
     * @param key Key into the keyrings.
     * @param pMap public key keyring
     * @param kMap key args keyring
     * @param transactionTimer timer to timeout
     */
    public TimeoutTask(Object key, Map<Integer, String> pMap, Map<Integer, KeyAgreement> kMap, Map<Integer, Timer> transactionTimer) {
        super();
        this.key = (Integer)key;
        this.pMap = pMap;
        this.kMap = kMap;
        this.tMap = transactionTimer;
    }
    
    /**
     * Thread run method.
     */
    public void run() {
        //if we are called, timeout has occurred.
        //removing the mappings means that further stages of the protocol can't proceed
        //remove is gracefull enough to not do anything if the key is not in the map,
        //  so no conditional logic
        pMap.remove(key);
        kMap.remove(key);
        tMap.remove(key);
        //Terminate the timer thread
        this.cancel(); 
    }
}
