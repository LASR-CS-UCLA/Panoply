/**
 * 
 */
package panoply.policy;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import javax.swing.JFrame;
import javax.swing.JPanel;

import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.PolicyEvent;
import panoply.sphere.Sphere;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;
import panoply.sphere.SphereManager;
import panoply.utils.debug.Debug;

class NegotiationJFrame extends JFrame
{
    SphereID source;
    SphereID dest;
    int startpos = 120;
    int endpos = 120;
    boolean flowStart = true;        // Indicates direction of the first arrow
    String directionSet = null;
    Vector<NegotiationMessage> mesgHistory = new Vector<NegotiationMessage>(0,1);
    static final Color colors[] = {Color.BLACK, Color.GREEN, Color.BLUE, Color.YELLOW, Color.RED};
    
    public NegotiationJFrame(String name, SphereID s, SphereID d)
    {
        super(name);
        source = s;
        dest = d;
    }
    
    public void paint(Graphics g)
    {
        g = getGraphics();
        if(g != null)
        {
            setBackground(Color.WHITE);
            Font f = new Font("SansSerif",Font.BOLD,15);
            g.setFont(f);
            g.setColor(Color.BLACK);
            g.drawString(source.getReadablename(),120,50);
            g.drawString(dest.getReadablename(),420,50);
            g.fillRect(140,100,10,650);
            g.fillRect(450,100,10,650);
            if(endpos > startpos)
            {
                if(directionSet == null)
                    return;
                boolean flow = flowStart;
                int count = 0;
                for(int i=startpos;i<endpos;i+=NegotiationGUI.GAP)
                {
                    int type;
                    NegotiationMessage mesg = mesgHistory.elementAt(count);
                    count++;
                    if(mesg == null)
                        type = NegotiationMessageType.UNDEFINED;
                    else
                        type = mesg.getType();
                    addArrow(i,flow,type,mesg);
                    if(flow)
                        flow = false;
                    else
                        flow = true;
                }
            }
        }
    }
    
    public void addArrow(int currpos, boolean in, int type, NegotiationMessage currMesg)
    {
        if(currpos < 0)
            return;
        Graphics g = getGraphics();
        if(g != null)
        {
            Font f = new Font("SansSerif",Font.BOLD,12);
            g.setFont(f);
            g.setColor(colors[type]);
            if(!in)
            {
                g.drawLine(150,currpos,450,currpos+40);
                g.fillPolygon(new int[]{450,434,432},new int[]{currpos+40,currpos+28,
                    currpos+48},3);
                String mtype = NegotiationMessageType.toString(type);
                g.draw3DRect(300,currpos-20,7+10*mtype.length(),30,true);
                g.drawString(mtype,310,currpos);
                //g.drawString("SENDING:\n" + currMesg.toString(),50,currpos);
            }
            else
            {
                g.drawLine(450,currpos,150,currpos+40);
                g.fillPolygon(new int[]{150,166,168},new int[]{currpos+40,currpos+28,
                        currpos+48},3);
                String mtype = NegotiationMessageType.toString(type);
                g.draw3DRect(200,currpos-20,7+10*mtype.length(),30,true);
                g.drawString(mtype,210,currpos);
                //g.drawString("SENDING:\n" + currMesg.toString(),480,currpos);
            }
        }
    }
}

/**
 * @author vrama
 *
 */
public class NegotiationGUI extends SphereApp implements Runnable
{
    SphereID source;
    SphereID dest;
    NegotiationJFrame frame;
    int currpos = 120;
    static int GAP = 60;
    PriorityBlockingQueue<Event> eventQueue;

    /**
     * 
     */
    public NegotiationGUI(SphereID sid)
    {
        super();
        eventQueue = new PriorityBlockingQueue<Event>(100);
        source = Sphere.getSpheremgr().sid;
        dest = sid;
        setAppName(getAppName());
        frame = new NegotiationJFrame(getAppName(),source,dest);
        init();
    }
    
    public NegotiationGUI(SphereID sid, SphereID did)
    {
        super();
        eventQueue = new PriorityBlockingQueue<Event>(100);
        source = sid;
        dest = did;
        setAppName(getAppName());
        frame = new NegotiationJFrame(getAppName(),source,dest);
        init();
    }
    
    void init()
    {
        initialize(this);
        Event evt = new Event();
        evt.eventproducer = new SphereID(getAppName());
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        evt.setAttachment(EventMatcher.createEventMatcher(getEventInterest(),null));
        if(Debug.on) Debug.println("NegotiationGUI: Sending registry event");
        frame.setSize(600,800);
        frame.setBackground(Color.WHITE);
        frame.setVisible(true);
        sendMyEvent(evt);
    }
    
    // EventReceiver interface 
    public void queueEvent(Event evt)
    {
        super.queueEvent(evt);      // logging
        synchronized(eventQueue) {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
        }
    }
    
    public void run()
    {
        // OFFER event to a queue rather than making the calling object wait
        Event evt;
        while(true)
        {
            evt = eventQueue.poll();
            if(evt == null)
            { //nothing in the queue
                try {
                    synchronized(eventQueue) {
                        eventQueue.wait();
                    }
                } catch (InterruptedException e) {} 
                continue; 
            } else
            {
                if(evt instanceof PolicyEvent)
                {
                    PolicyEvent pe = (PolicyEvent) evt;
                    NegotiationMessage nm = pe.coreMessage();
                    if(nm != null)
                    {
                        frame.mesgHistory.addElement(nm);
                        SphereID s = new SphereID(Controller.removeApostrophes(nm.getSrc()), true);
                        SphereID d = new SphereID(Controller.removeApostrophes(nm.getDst()), true);
                        if(s.equals(source) && d.equals(dest))
                        {
                            // Add outgoing arrow
                            /*grap = frame.getGraphics();
                            grap.drawLine(150,currpos,450,currpos+40);
                            grap.fillPolygon(new int[]{450,434,432},new int[]{currpos+40,currpos+28,
                                    currpos+48},3);*/
                            if(frame.directionSet == null)
                            {
                                frame.directionSet = "out";
                                frame.flowStart = false;
                            }
                            currpos = currpos + GAP;
                            frame.endpos = currpos;
                            frame.paint(null);
                            frame.setBackground(Color.WHITE);
                        }
                        else if(d.equals(source) && s.equals(dest))
                        {
                            // Add incoming arrow
                            /*grap = frame.getGraphics();
                            grap.drawLine(450,currpos,150,currpos+40);
                            grap.fillPolygon(new int[]{150,166,168},new int[]{currpos+40,currpos+28,
                                    currpos+48},3);*/
                            if(frame.directionSet == null)
                            {
                                frame.directionSet = "in";
                                frame.flowStart = true;
                            }
                            currpos = currpos + GAP;
                            frame.endpos = currpos;
                            frame.paint(null);
                            frame.setBackground(Color.WHITE);
                        }
                    }
                }
            }
        }
    }
    
    public int[] getEventInterest()
    {
        return new int[]{EventType.POLICY};
    }
    
    public String getAppName() {
        return "Negotiation Timeline: " + source + "-->" + dest;
    }
    
}
