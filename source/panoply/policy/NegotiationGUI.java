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

/**
 * @author vrama
 *
 */
public class NegotiationGUI extends SphereApp implements Runnable
{
    SphereID source;
    SphereID dest;
    JFrame frame;
    Graphics grap;
    int currpos = 120;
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
        frame = new JFrame(getAppName()) {
            public void paint(Graphics g)
            {
                g = frame.getGraphics();
                if(g != null)
                {
                    Font f = new Font("SansSerif",Font.BOLD,15);
                    g.setFont(f);
                    g.drawString(source.getReadablename(),120,50);
                    g.drawString(dest.getReadablename(),420,50);
                    g.fillRect(140,100,10,700);
                    g.fillRect(450,100,10,700);
                }
                grap = g;
            }
        };
        init();
    }
    
    public NegotiationGUI(SphereID sid, SphereID did)
    {
        super();
        eventQueue = new PriorityBlockingQueue<Event>(100);
        source = sid;
        dest = did;
        setAppName(getAppName());
        frame = new JFrame(getAppName()) {
            public void paint(Graphics g)
            {
                g = frame.getGraphics();
                if(g != null)
                {
                    Font f = new Font("SansSerif",Font.BOLD,15);
                    g.setFont(f);
                    g.drawString(source.getReadablename(),120,50);
                    g.drawString(dest.getReadablename(),420,50);
                    g.fillRect(140,100,10,700);
                    g.fillRect(450,100,10,700);
                }
                grap = g;
            }
        };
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
        grap = frame.getGraphics();
        sendMyEvent(evt);
    }
    
    //EventReceiver interface 
    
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
                        SphereID s = new SphereID(Controller.removeApostrophes(nm.getSrc()), true);
                        SphereID d = new SphereID(Controller.removeApostrophes(nm.getDst()), true);
                        if(s.equals(source) && d.equals(dest))
                        {
                            // Add outgoing arrow
                            grap.drawLine(150,currpos,450,currpos+40);
                            grap.fillPolygon(new int[]{450,434,432},new int[]{currpos+40,currpos+28,
                                    currpos+48},3);
                            currpos = currpos + 60;
                            frame.repaint();
                        }
                        else if(d.equals(source) && s.equals(dest))
                        {
                            // Add incoming arrow
                            grap.drawLine(450,currpos,150,currpos+40);
                            grap.fillPolygon(new int[]{150,166,168},new int[]{currpos+40,currpos+28,
                                    currpos+48},3);
                            currpos = currpos + 60;
                            frame.repaint();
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
