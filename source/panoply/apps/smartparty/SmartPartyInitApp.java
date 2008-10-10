/**
 * 
 */
package panoply.apps.smartparty;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.Calendar;
import java.util.Date;
import java.util.StringTokenizer;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.RegistryEvent;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;
import panoply.vouchers.VoucherManager;

import panoply.apps.analyzer.log.PanoplyLogger;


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
    
    PriorityBlockingQueue eventQueue = new PriorityBlockingQueue(100);
    static SmartPartyInitApp spia;

    /**
     * 
     */
    public SmartPartyInitApp() {
        super();
        initialize(this);
        setSphereApp(this);
        setAppName("SmartPartyInitApplication");
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
		
        EventMatcher ed = EventMatcher.createEventMatcher(null, null);
        sendMyEvent (new RegistryEvent(ed));
    }

    public SmartPartyInitApp(int port) {
        super();
        if(port < 0)
            initialize(this);
        else
            initialize(this,port);
        setSphereApp(this);
        setAppName("SmartPartyInitApplication");
        if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);
        
        EventMatcher ed = EventMatcher.createEventMatcher(null, null);
        sendMyEvent (new RegistryEvent(ed));
    }

    /* (non-Javadoc)
     * @see panoply.event.EventReceiver#eventQueueEvent(panoply.event.Event)
     */
    @Override
    public void queueEvent(Event evt) {
		logEventQueued(evt);		// logging trace for analyzer
        synchronized(eventQueue) {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
        }
    }

    private void createInvitationVoucher(String mac, String essid, String joinInfo, byte[] key, SphereID destid, Date sdate,
            Date edate, String name)
    {
        //String mac = "00:13:D4:68:D5:A6";
        //String mac = "00:06:25:78:4F:87";
        //String essid = "panoply";
        //String essid = "studboyz";
        //String inetaddr = "I:192.168.1.1:1066";
        //byte key[] = null;
        //key = (new String("A1753FF0C373AC5F2C856B0E7E")).getBytes();
        //String apps = "panoply.apps.smartparty.SmartPartyUserDeviceApplication";
        //Voucher v = null;
        try{
            System.out.print("Enter apps, separated by a '" + VoucherManager.APPDELIM + "' character, or 'None': ");
            String apps = (new String(readLine())).trim();
            if(apps.equals("None"))
                apps = "";
            /*VoucherManager.spherePassword = ("panoply").toCharArray();
            v = VoucherManager.createVoucherWithNetworkInfo( spia.getLocalSphereID(), destid, sdate, edate,
                    spia.getLocalSphereID().getReadablename(), mac, essid, key, joinInfo, apps, name);*/
            System.out.print("Store voucher for local use, or to distribute to other spheres? [L/D]: ");
            String mode = (new String(readLine())).trim();
            Vector vec = new Vector(12,0);
            vec.addElement("true");
            vec.addElement(spia.getLocalSphereID());
            vec.addElement(destid);
            vec.addElement(sdate);
            vec.addElement(edate);
            vec.addElement(spia.getLocalSphereID().getReadablename());
            vec.addElement(mac);
            vec.addElement(essid);
            vec.addElement(key);
            vec.addElement(joinInfo);
            vec.addElement(apps);
            vec.addElement(name);
            if(mode.equals("L"))
            {
                /*VoucherManager.storeVoucher(name, v, true);
                VoucherManager.updateIndex(name,v);*/
                Event credevt = new Event(new EventType(EventType.CREDENTIAL), new EventSubType(EventSubType.IN));
                credevt.setAttachment(vec);
                sendMyEvent(credevt);
            }
            else
            {
                Event credevt = new Event(new EventType(EventType.CREDENTIAL), new EventSubType(EventSubType.OUT));
                credevt.setAttachment(vec);
                sendMyEvent(credevt);
                /*boolean sentEvent = false;
                MembershipQueryEvent mqe = new MembershipQueryEvent();
                sendMyEvent(mqe);
                while(true)
                {
                    Event evt = (Event) eventQueue.poll();
                    if(evt == null)
                    {
                        synchronized(eventQueue)
                        {
                            try {
                                synchronized(eventQueue) {
                                    eventQueue.wait();
                                }
                            } catch (InterruptedException e) {} 
                            continue; 
                        }
                    }
                    else
                    {
                        if(evt.getTypeVal() == EventType.MEMBERSHIP && evt.getSubTypeVal() == EventSubType.RESPONSE)
                        {
                            SphereHandle[][] relatives = (SphereHandle[][])evt.getAttachment();
                            for(int j=0;j<3;j++)
                            {
                                boolean flag = false;
                                for(int i=0;i<relatives[j].length;i++)
                                {
                                    SphereHandle sh = relatives[j][i];
                                    SphereID shsid = sh.getSphereid();
                                    if(destid.equals(shsid) || destid.getReadablename().equals(shsid.getReadablename()))
                                    {
                                        PolicyEvent pe = new PolicyEvent(new EventSubType(EventSubType.REGISTER));
                                        pe.setAttachment(v);
                                        DirectedEvent de = new DirectedEvent(pe,new SphereID[]{shsid});
                                        sendMyEvent(de);
                                        sentEvent = true;
                                        flag = true;
                                        break;
                                    }
                                }
                                if(flag)
                                    break;
                            }
                            break;
                        }
                    }
                }
                if(!sentEvent)
                    VoucherManager.storeVoucher(name, v, false);*/
            }
        } catch(IOException ioe) {ioe.printStackTrace();}
          //catch(ClassNotFoundException cnfe) {cnfe.printStackTrace();}
    }
    
    private static byte[] readLine()
    throws IOException
    {
        DataInputStream dis = new DataInputStream(System.in);
        byte arr[] = new byte[100];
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
        int port = -1;
        if(args.length > 0)
        {
            try{
                port = Integer.parseInt(args[0]);
            } catch(NumberFormatException nfe) {nfe.printStackTrace(); port = -1;}
        }
        Calendar c = Calendar.getInstance();
        if(port < 0)
            spia = new SmartPartyInitApp();
        else
            spia = new SmartPartyInitApp(port);
        System.out.print("Enter Start Date (yyyy/mm/dd/hh/<min><min>): " );
        String sDate = (new String(readLine())).trim();
        StringTokenizer st = new StringTokenizer(sDate,"/");
        int year = Integer.parseInt(st.nextToken());
        int month = Integer.parseInt(st.nextToken()) - 1;
        int day = Integer.parseInt(st.nextToken());
        int hour = Integer.parseInt(st.nextToken());
        int minute = Integer.parseInt(st.nextToken().trim());
        c.set(year,month,day,hour,minute);
        Date startDate = new Date(c.getTimeInMillis()); 
        System.out.print("Enter End Date (yyyy/mm/dd/hh/<min><min>): " );
        String eDate = (new String(readLine())).trim();
        st = new StringTokenizer(eDate,"/");
        year = Integer.parseInt(st.nextToken());
        month = Integer.parseInt(st.nextToken()) - 1;
        day = Integer.parseInt(st.nextToken());
        hour = Integer.parseInt(st.nextToken());
        minute = Integer.parseInt(st.nextToken());
        c.set(year,month,day,hour,minute);
        //Date endDate = new Date(startDate.getTime() + 1000000000); 
        Date endDate = new Date(c.getTimeInMillis());
        System.out.print("Enter local MAC address: ");
        String mac = (new String(readLine())).trim();
        System.out.print("Enter local network ESSID: ");
        String essid = (new String(readLine())).trim();
        System.out.print("Enter Guest join info, IP or sphere group? [I/G]: ");
        String joinChoice = (new String(readLine())).trim();
        String joinInfo = "";
        if(joinChoice.equals("I"))
        {
            System.out.print("Enter IP info [<IP-address>:<Port>]: ");
            joinInfo = "I:" + (new String(readLine())).trim();
        }
        else if(joinChoice.equals("G"))
        {
            System.out.print("Enter Group name: ");
            joinInfo = "G:" + (new String(readLine())).trim();
        }
        System.out.print("Enter network key? [Y/N]: ");
        String keyChoice = (new String(readLine())).trim();
        byte[] key = null;
        if(keyChoice.equals("Y"))
        {
            System.out.print("Enter key: ");
            key = ((new String(readLine())).trim()).getBytes();
        }
        System.out.print("Enter number of guests: ");
        int nguests = Integer.parseInt((new String(readLine())).trim());
        if(nguests > 0)
        {
            SphereID[] gids = new SphereID[nguests];
            for(int i=0;i<nguests;i++)
            {
                System.out.print("Enter Guest " + i + " Sphere Name: ");
                gids[i] = new SphereID((new String(readLine())).trim(),true);
                System.out.print("Enter Voucher Description: ");
                String descString =  (new String(readLine())).trim();
                spia.createInvitationVoucher(mac,essid,joinInfo,key,gids[i],startDate,endDate, descString);
            }
        }
        spia.shutdownSphere();
    }
}
