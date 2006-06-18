/**
 * 
 */
package panoply.apps.smartparty;

import java.io.DataInputStream;
import java.io.IOException;
import java.text.DateFormat;
import java.util.Date;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventType;
import panoply.event.RegistryEvent;
import panoply.iface.Interface;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;

/**
 * @author vrama
 * This application allows a party host to create a time and location for a party, decide the guest list
 * and send invitations including vouchers to everyone.
 * The only necessary deliverable for this app is currently to present the user with an interface,
 * allow him/her to select start and end date and time and list of spheres representing guests.
 * For each guest, a voucher will be created and written into a file. The transfer of the voucher 
 * to the guest sphere's file system can be done manually for the time being.
 */
public class SmartPartyInitApp extends SphereApp {
    
    PriorityBlockingQueue queue = new PriorityBlockingQueue();

    /**
     * 
     */
    public SmartPartyInitApp() {
        super();
        initialize(this);
        setSphereApp(this);
        setAppName("SmartPartyInitApplication");
        EventMatcher ed = EventMatcher.createEventMatcher(new int[] {EventType.MEMBERSHIP}, new String[] {"MediaControl"});            
        localsphere.queueEvent(new RegistryEvent(ed));
        //localsphere.flushEvents();
    }

    /* (non-Javadoc)
     * @see panoply.event.EventReceiver#queueEvent(panoply.event.Event)
     */
    @Override
    public void queueEvent(Event evt) {
        synchronized(queue) {
            queue.offer(evt);
            queue.notifyAll();
        }
    }

    private static byte[] readLine()
    throws IOException
    {
        DataInputStream dis = new DataInputStream(System.in);
        byte arr[] = new byte[20];
        int count =0;
        while(true)
        {
            byte b = dis.readByte();
            if(b == '\n')
                break;
            arr[count++] = b;
        }
        return arr;
    }
    
    public static void main(String args[])
    throws IOException
    {
        System.out.print("Enter Start Date (mm/dd/yyyy): " );
        String sDate = new String(readLine());
        Date startDate = new Date(); 
        System.out.print("Enter End Date (mm/dd/yyyy): " );
        String endDate = new String(readLine());
        System.out.print("Enter number of guests: ");
        int nguests = Integer.parseInt(new String(readLine()));
        SphereID[] gids = new SphereID[nguests];
        for(int i=0;i<nguests;i++)
        {
            System.out.print("Enter Guest " + i + " Sphere Name: ");
            gids[i] = new SphereID(new String(readLine()));
        }
        
    }
}
