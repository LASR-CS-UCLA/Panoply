package panoply.apps;

import java.util.StringTokenizer;

import panoply.event.*;
import panoply.sphere.*;
import panoply.utils.debug.Debug;
import panoply.policy.*;


public class RamaApp extends SphereApp
{
    static RamaApp ra;
    private static boolean eventReceived = false;
    static int ecount = 0;
    
    public RamaApp(String args[])
    {
		
        super();
        System.out.println("In RamaApp constructor: " + args.length);
        for(int i=0;i<args.length;i++)
            System.out.println("Arg " + i + ": " + args[i]);
        initialize(this);
        setSphereApp(this);
		setAppName("RamaTest");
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
        
        //me.setType(EventType.APPLICATION);
        //me.setSupplemental(new String("PolicyEvent"));
//        ra.sendMyEvent(me);
        
        System.out.println("Local SPHERE Name: " + Sphere.getSpherename());
        while(!eventReceived);

        ra.shutdownSphere();
   }
    
    public void queueEvent(Event evt)
    {
        //eventReceived = true;
        if(Debug.on) Debug.println(sphereappname,Debug.INFO,"Event received from: " + evt.eventproducer + " :: " + evt);
		ecount++;
		if(ecount%100 == 0) System.out.println("\r100 Events received: " + ecount);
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
        return new int[] {EventType.APPLICATION};//, EventType.EXTERNAL};
    }

    public String[] getUserInterest()
    {
        String interest[] = new String[1];
        interest[0] = new String("DoorControl");
        return interest;
    }
}