/**
 * 
 */
package panoply.apps.smartparty;

import java.io.DataInputStream;
import java.io.IOException;
import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.StringTokenizer;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventType;
import panoply.event.RegistryEvent;
import panoply.iface.Interface;
import panoply.sphere.Sphere;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;
import panoply.vouchers.Voucher;
import panoply.vouchers.VoucherManager;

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
    static SmartPartyInitApp spia;

    /**
     * 
     */
    public SmartPartyInitApp() {
        super();
        initialize(this);
        setSphereApp(this);
        setAppName("SmartPartyInitApplication");
        EventMatcher ed = EventMatcher.createEventMatcher(null, null);            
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

    private void createInvitationVoucher(SphereID destid, Date sdate, Date edate, String name)
    {
        String mac = "00:13:D4:68:D5:A6";
        //String mac = "00:06:25:78:4F:87";
        String essid = "panoply";
        //String essid = "studboyz";
        String inetaddr = "I:192.168.1.1:1066";
        byte b[] = null;
        //b = (new String("A1753FF0C373AC5F2C856B0E7E")).getBytes();
        String apps = "SmartPartyUserDeviceApplication";
        Voucher v = null;
        try{
            VoucherManager.spherePassword = ("panoply").toCharArray();
            v = VoucherManager.createVoucherWithNetworkInfo( spia.getLocalSphereID(), destid, sdate, edate,
                    spia.getLocalSphereID().getReadablename(), mac, essid, b, inetaddr, apps, name);
            VoucherManager.storeVoucher(name, v);
            VoucherManager.updateIndex(name,v);
        } catch(IOException ioe) {ioe.printStackTrace();}
          catch(ClassNotFoundException cnfe) {cnfe.printStackTrace();}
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
        Calendar c = Calendar.getInstance();
        spia = new SmartPartyInitApp();
        System.out.print("Enter Start Date (yyyy/mm/dd/hh/<min><min>): " );
        String sDate = new String(readLine());
        StringTokenizer st = new StringTokenizer(sDate,"/");
        int year = Integer.parseInt(st.nextToken());
        int month = Integer.parseInt(st.nextToken());
        int day = Integer.parseInt(st.nextToken());
        int hour = Integer.parseInt(st.nextToken());
        int minute = Integer.parseInt(st.nextToken());
        c.set(year,month,day,hour,minute);
        Date startDate = new Date(c.getTimeInMillis()); 
        System.out.print("Enter End Date (yyyy/mm/dd/hh/<min><min>): " );
        String eDate = new String(readLine());
        st = new StringTokenizer(sDate,"/");
        year = Integer.parseInt(st.nextToken());
        month = Integer.parseInt(st.nextToken());
        day = Integer.parseInt(st.nextToken());
        hour = Integer.parseInt(st.nextToken());
        minute = Integer.parseInt(st.nextToken());
        c.set(year,month,day,hour,minute);
        //Date endDate = new Date(startDate.getTime() + 1000000000); 
        Date endDate = new Date(c.getTimeInMillis()); 
        System.out.print("Enter number of guests: ");
        int nguests = Integer.parseInt((new String(readLine())).trim());
        if(nguests > 0)
        {
            SphereID[] gids = new SphereID[nguests];
            for(int i=0;i<nguests;i++)
            {
                System.out.print("Enter Guest " + i + " Sphere Name: ");
                gids[i] = new SphereID(new String(readLine()));
                System.out.println("Enter Voucher Description: ");
                String descString =  new String(readLine());
                spia.createInvitationVoucher(gids[i],startDate,endDate, descString);
            }
        }
        spia.localsphere.shutdown();
    }
}
