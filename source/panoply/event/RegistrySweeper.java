package panoply.event;

//The RegistrySweeper maintains the EventReceivers registered with the EventProcessor, looking for disconnected 
//or dead receivers it can remove from the active receivers.
import java.util.Collection;
import java.util.Enumeration;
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
        int numtypes = EventType.values().length;
        Enumeration<EventReceiver> elems;
        EventReceiver er;
        for(int i = 0; i<numtypes;i++) {
            elems = baseReceivers[i].elements();
            while(elems.hasMoreElements()) {
                er = elems.nextElement();
                //if(er.)
            }
        }
        
        //iterate through receivers looking for event recipients that have expired
        
        
        //remove expired receivers
        
        
    }

}
