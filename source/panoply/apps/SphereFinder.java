/**
 * 
 */
package panoply.apps;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Hashtable;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.PolicyEvent;
import panoply.policy.Constants;
import panoply.policy.EventTimer;
import panoply.policy.NegotiationMessage;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;
import panoply.utils.StringTokenizer;
import panoply.utils.debug.Debug;

/**
 * @author vrama
 *
 */
public class SphereFinder extends SphereApp implements Runnable
{
    PriorityBlockingQueue<Event> eventQueue;
    static Vector sphereList = new Vector(0,1);

    /**
     * 
     */
    public SphereFinder() {
        super();
        initialize(this);
        setSphereApp(this);
        setAppName("SphereFinder");
        eventQueue = new PriorityBlockingQueue<Event>(100);
        Event evt = new Event();
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());            
        evt.attachment = ed;
        sendMyEvent(evt);
        Thread t = new Thread(this,"SphereFinder");
        t.start();
    }

    public SphereFinder(int port) {
        super();
        if(port < 0)
            initialize(this);
        else
            initialize(this,port);
        setSphereApp(this);
        setAppName("SphereFinder");
        eventQueue = new PriorityBlockingQueue<Event>(100);
        Event evt = new Event();
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        EventMatcher ed = EventMatcher.createEventMatcher(getEventInterest(), getUserInterest());            
        evt.attachment = ed;
        sendMyEvent(evt);
        Thread t = new Thread(this,"SphereFinder");
        t.start();
    }

    public void queueEvent(Event evt)
    {
        if (logEventQueued(evt)){
            // logging trace for analyzer
            synchronized(eventQueue) {
                eventQueue.offer(evt);
                eventQueue.notifyAll();
            }
        }
    }
    
    public int [] getEventInterest()
    {
        return new int[] {EventType.POLICY, EventType.DIRECTED, EventType.DOORMAN};
    }

    public String[] getUserInterest()
    {
        return new String[] {"SphereFinder"};
    }
    
    /* Obtain a list of all spheres running on the local machine
     */
    static Vector<Integer> probeForLocalSpheres()
    {
        //String psComm = "ps ax | grep Sphere | grep -v grep | cut -d' ' -f 1,2";
        String psComm = "ps ax";
        Runtime rt = Runtime.getRuntime();
        Process p = null;
        try
        {
            p = rt.exec(psComm);
            p.waitFor();
            InputStream is = p.getInputStream();
            BufferedReader br = new BufferedReader(new InputStreamReader(is));
            Vector<Integer> portList = new Vector<Integer>(0,1);
            Vector pidList = new Vector(0,1);
            while(br.ready())
            {
                String pid = br.readLine().trim();
                if(!pid.contains("Sphere"))
                    continue;
                if(pid.contains("grep"))
                    continue;
                pid = (new StringTokenizer(pid," ")).nextToken();
                pidList.addElement(pid);
            }
            int pids = pidList.size();
            for(int i=0;i<pids;i++)
            {
                StringTokenizer pst = new StringTokenizer(pidList.elementAt(i).toString()," ");
                String pid = pst.nextToken();
                p = rt.exec("netstat -ap");
                p.waitFor();
                is = p.getInputStream();
                br = new BufferedReader(new InputStreamReader(is));
                while(br.ready())
                {
                    String netrec = br.readLine().trim();
                    if(!netrec.contains(pid + "/java"))
                        continue;
                    java.util.StringTokenizer st = new java.util.StringTokenizer(netrec," ");
                    st.nextToken();
                    st.nextToken();
                    st.nextToken();
                    String ipPort = st.nextToken();
                    StringTokenizer ipst = new StringTokenizer(ipPort,":");
                    ipst.nextToken();
                    int appPort = Integer.parseInt(ipst.nextToken());
                    // Implicit assumption is that application ports start only from 2010 on higher
                    if(appPort >= 2010)
                        portList.addElement(appPort);
                }
            }
            return portList;
        } catch (InterruptedException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return new Vector<Integer>(0,1);
    }
    
    public void run()
    {
        Event evt;
        while(true)
        {
            evt = eventQueue.poll();
            if(evt == null)
            { //nothing in the queue
                try {
                    synchronized(eventQueue) {
                        if(eventQueue.peek() == null)
                            eventQueue.wait();
                    }
                } catch (InterruptedException e) {} 
                continue; 
            } else
            {
                if(evt.getTypeVal() == EventType.POLICY)
                {
                    NegotiationMessage nm = ((PolicyEvent) evt).coreMessage();
                    if(nm != null)
                    {
                        System.out.println("Negotiation Message sent from " + nm.getSrc() + " to " + nm.getDst());
                    }
                }
                else if(evt.getSubTypeVal() == EventSubType.STOP)
                    break;
            }
        }
    }
    
    /**
     * @param args
     */
    public static void main(String[] args)
    {
        int scount = args.length;
        int sfound = 0;
        Vector<Integer> ports = probeForLocalSpheres();
        SphereFinder[] nmonApp = new SphereFinder[ports.size()];
        int lastPort = 0;
        for(int i=0;i<ports.size();i++)
        {
            if(sfound >= scount)
                break;
            int port = ports.elementAt(i);
            if(i > 0)
                if(port > lastPort+1)
                    break;
            lastPort = port;
            nmonApp[i] = new SphereFinder(port);
            if(nmonApp[i].isActive())
            {
                SphereID sid = nmonApp[i].getLocalSphereID();
                sphereList.addElement(sid);
                boolean flag = false;
                for(int j=0;j<args.length;j++)
                {
                    if(sid.getReadablename().equals(args[j]))
                    {
                        flag = true;
                        break;
                    }
                }
                if(!flag)
                {
                    Event evt = new Event();
                    evt.setType(EventType.EVENT);
                    evt.setSubType(EventSubType.UNREGISTER);
                    nmonApp[i].sendMyEvent(evt);
                    nmonApp[i].close();
                    nmonApp[i].queueEvent(new Event(
                            new EventType(EventType.UNDEFINED),new EventSubType(EventSubType.STOP)));
                }
                else
                    sfound++;
            }
        }
    }
}
