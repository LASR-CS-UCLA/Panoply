package panoply.event;

import java.util.Collection;
import java.util.Hashtable;
import java.util.Vector;

public class RegistrySweeper implements Runnable {
    Vector<EventReceiver>[] baseReceivers;
    Hashtable<String,Vector<EventReceiver>> suppReceiversHash;
    Collection suppReceivers;
    Thread t;
    
    public RegistrySweeper(Vector<EventReceiver>[] baseReceivers, Hashtable<String,Vector<EventReceiver>> suppReceiversHash) {
        this.baseReceivers = baseReceivers;
        this.suppReceiversHash = suppReceiversHash;
        suppReceivers = suppReceiversHash.values(); //get value collection (backed by hashtable)
        t = new Thread(this);
        t.start();
        t.setPriority(Thread.NORM_PRIORITY-1); //reduce priority of thread
    }
    
    public void run() {
        //iterate through receivers looking for event recipients that have expired
        
        
        //remove expired receivers
        
        
    }

}
