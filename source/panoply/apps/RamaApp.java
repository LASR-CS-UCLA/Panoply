package panoply.apps;

import java.util.StringTokenizer;
import java.util.Vector;
import java.io.*;
import org.placelab.core.*;

import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.event.*;
import panoply.sphere.*;
import panoply.utils.debug.Debug;
import panoply.policy.*;

public class RamaApp extends SphereApp
{
    static final int readingsPerEvent = 100;
    static RamaApp ra;
    private static boolean eventReceived = false;
    static int ecount = 0;
    static int totalCount = 0;
    static String checkingLocation;
    static String determinedLocation;
    static Vector locationUpdates = new Vector(0,1);
    static int correctLocation = 0;
    static int maxCount = 0;
    
    public RamaApp()
    {
        super();
        initialize(this);
        setSphereApp(this);
        setAppName("RamaTest");
        Event evt = new Event();
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        EventMatcher ed = EventMatcher.createEventMatcher(ra.getEventInterest(), new String[] {"DoorControl","FlowTest"});            
        evt.attachment = ed;
        System.out.println("Going to deliver REG EVENT");
        sendMyEvent(evt);
    }
    
    public RamaApp(String args[])
    {
        super();
        System.out.println("In RamaApp constructor: " + args.length);
        for(int i=0;i<args.length;i++)
            System.out.println("Arg " + i + ": " + args[i]);
        if(args.length == 0)
            initialize(this);
        else
            initialize(this, Integer.parseInt(args[0]));
        setSphereApp(this);
		setAppName("RamaTest");
    }
    
    int parseBeaconTraceFileAndSendExternalEvent(String filename)
    throws FileNotFoundException, IOException
    {
        BeaconMeasurement bm = new BeaconMeasurement(System.currentTimeMillis());
        FileReader fr = new FileReader(filename);
        BufferedReader br = new BufferedReader(fr);
        int count = 0;
        String arr[] = new String[100];
        int sentCount = 0;
        while(true)
        {
            String readings = br.readLine();
            if(readings == null)
                break;
            readings = readings.trim();
            arr[count] = new String(readings);
            /*StringTokenizer rst = new StringTokenizer(readings," \t");
            if(rst.hasMoreTokens())
            {
                rst.nextToken();
                String bssid = rst.nextToken().trim();
                rst.nextToken();
                int rssi = Integer.parseInt(rst.nextToken().trim());
                String ssid = rst.nextToken().trim();
                WiFiReading wfr = new WiFiReading(bssid,ssid,rssi,false,true);
                bm.addReading(wfr);
            }*/
            count++;
            if(count == readingsPerEvent)
            {
                Event evt = new Event(new EventType(EventType.EXTERNAL),
                        new EventSubType(EventSubType.DISCOVERY));
                //evt.setAttachment(bm);
                evt.setAttachment(arr);
                sendMyEvent(evt);
                sentCount++;
                System.out.println("Sent event #: " + sentCount);
                if(sentCount == 20)
                    break;
                /*try{
                    Thread.sleep(50);
                } catch(InterruptedException ie) {}*/
                count = 0;
            }
        }
        br.close();
        fr.close();
        return sentCount;
    }
    
    public static void main(String args[])
    {
        System.out.println("In MAIN");
        ra = new RamaApp(args);
        /*NegotiationMessage nm = new NegotiationMessage(Sphere.getSpherename(),"",0);
        PolicyEvent me = new PolicyEvent(nm);*/
        Event evt = new Event();
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        EventMatcher ed = EventMatcher.createEventMatcher(ra.getEventInterest(), new String[] {"DoorControl","FlowTest"});            
        /*EventMatcher ed = new EventMatcher() {
            public void queueEvent(Event evt) {
                ra.queueEvent(evt);
            }

            public int [] getEventInterest() {
                return ra.getEventInterest();
            }
            
            public String[] getSupplementalEventInterest() {
                String interest[] = new String[1];
                //interest[0] = new String("PolicyEvent");
                //return interest;
                return null;
            }
            
            public String[] getUserInterest()
            {
                return ra.getUserInterest();
            }
        };*/
        evt.attachment = ed;

        //MembershipQueryEvent me = new MembershipQueryEvent();
        
        System.out.println("Going to deliver REG EVENT");
        ra.sendMyEvent(evt);
        while(true) {Thread.yield();if(false) break;};
        
        String path = "/home/vrama/Panoply-localization/";
        File tracedir = new File(path);
        if(tracedir.isDirectory())
        {
            File[] files = tracedir.listFiles();
            int sentCount = 0;
            for(int i=0;i<files.length;i++)
            {
                String fname = files[i].getAbsolutePath();
                if(fname.endsWith(".trace"))
                {
                    String filename = files[i].getName();
                    StringTokenizer st = new StringTokenizer(filename,"-");
                    int x = Integer.parseInt(st.nextToken());
                    int y = Integer.parseInt(st.nextToken());
                    String tok = st.nextToken();
                    StringTokenizer st1 = new StringTokenizer(tok,".");
                    String locID = st1.nextToken();
                    if(!(locID.endsWith("A") || locID.endsWith("D") || locID.endsWith("E")))
                        checkingLocation = "TheVoid";
                    else
                        checkingLocation = locID;
                    try{
                        sentCount = ra.parseBeaconTraceFileAndSendExternalEvent(fname);
                    } catch(FileNotFoundException fnfe) {} catch(IOException ioe) {}
                    //while(!eventReceived)
                    //{
                    //    try{Thread.sleep(100);} catch(InterruptedException ie) {}
                    //}
                    while(true)
                    {
                        //try{Thread.sleep(100);} catch(InterruptedException ie) {}
                        if(ecount == sentCount)
                            break;
                    }
                    Vector newLocs = new Vector(0,1);
                    Vector newLocCounts = new Vector(0,1);
                    for(int j=0;j<locationUpdates.size();j++)
                    {
                        String loc = locationUpdates.elementAt(j).toString();
                        boolean found = false;
                        for(int k=0;k<newLocs.size();k++)
                        {
                            String newloc = newLocs.elementAt(k).toString();
                            if(newloc.equals(loc))
                            {
                                int lc = Integer.parseInt(newLocCounts.elementAt(k).toString());
                                newLocCounts.setElementAt(lc+1,k);
                                found = true;
                                break;
                            }
                        }
                        if(!found)
                        {
                            newLocs.addElement(loc);
                            newLocCounts.addElement(1);
                        }
                    }
                    int max = Integer.parseInt(newLocCounts.elementAt(0).toString());
                    determinedLocation = newLocs.elementAt(0).toString();
                    for(int j=0;j<newLocCounts.size();j++)
                    {
                        int lc = Integer.parseInt(newLocCounts.elementAt(j).toString());
                        if(max < lc)
                        {
                            max = lc;
                            determinedLocation = newLocs.elementAt(j).toString();
                        }
                    }
                    System.out.println(x + " " + y + " " + checkingLocation + " " + 
                            determinedLocation + " " + max + " " + correctLocation + " " +
                            totalCount);
                    try{
                        FileWriter fw = new FileWriter("localization_tests/stats");
                        fw.write(new String(x + " " + y + " " + checkingLocation + " " + 
                                determinedLocation + " " + max + " " + correctLocation + " " +
                                totalCount + "\n"));
                        fw.close();
                    } catch(IOException ioe) {ioe.printStackTrace();}
                    if(i >= 0)
                        break;
                }
            }
        }
        
        //me.setType(EventType.APPLICATION);
        //me.setSupplemental(new String("PolicyEvent"));
//        ra.sendMyEvent(me);
        
        System.out.println("Local SPHERE Name: " + Sphere.getSpherename());
        //while(!eventReceived);
        
        // Code below: just make this wait for events and record them
        //while(true) {Thread.yield();if(false) break;}

        ra.shutdownSphere();
   }
    
    public void queueEvent(Event evt)
    {
        if(evt.getTypeVal() == EventType.LOCATION)
        {
            LocationEvent le = (LocationEvent) evt;
            if(le.getSubTypeVal() == EventSubType.REFRESH || le.getSubTypeVal() == EventSubType.UPDATE)
            {
                ecount++;
                String[] loc = (String[]) le.getAttachment();
                if(loc[0].equals("<init>"))
                    return;
                totalCount++;
                System.out.println("Determined location to be: " + loc[0] + " ; Correct Location is: " + checkingLocation);
                locationUpdates.addElement(new String(loc[0]));
                if(loc[0].endsWith(checkingLocation))
                    correctLocation++;
                System.out.println("Received location event #: " + ecount);
            }
        }
        else
            System.out.println("Received event:\n----------------\n" + evt);
        //eventReceived = true;
        /*if(Debug.on) Debug.println(sphereappname,Debug.INFO,"Event received from: " + evt.eventproducer + " :: " + evt);
		ecount++;
		if(ecount%100 == 0) System.out.println("\r100 Events received: " + ecount);*/
        /*StringTokenizer st = new StringTokenizer(evt.eventproducer.toString(),":");
        String esrc = st.nextToken();
        if(!esrc.equals(Sphere.getSpherename()))
        {
            int num = 0;
            if(ecount == 2)
            {
                num = NegotiationMessageType.TERMINATE;
                eventReceived = true;
            }
	        PolicyEvent me = new PolicyEvent(new NegotiationMessage(Sphere.getSpherename(),st.nextToken(),num));
	        localsphere.deliverEvent(me);
	        localsphere.flushEvents();
	        ecount ++;
        }*/
        return;
    }
    
    public int [] getEventInterest()
    {
        //return new int[] {EventType.POLICY, EventType.APPLICATION};//, EventType.EXTERNAL};
        return new int[] {EventType.APPLICATION,EventType.LOCATION};//, EventType.EXTERNAL};
    }

    public String[] getUserInterest()
    {
        String interest[] = new String[1];
        interest[0] = new String("DoorControl");
        return interest;
    }
}