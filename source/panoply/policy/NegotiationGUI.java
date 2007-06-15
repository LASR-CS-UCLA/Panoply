/**
 * 
 */
package panoply.policy;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.Hashtable;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTextArea;

import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.PolicyEvent;
import panoply.sphere.Sphere;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;
import panoply.utils.debug.Debug;

class NegotiationJFrame extends JFrame
{
    static final long serialVersionUID = 7526472292776147L;
    SphereID source;
    SphereID dest;
    int startpos = 120;
    int endpos = 120;
    boolean flowStart = true;        // Indicates direction of the first arrow
    String directionSet = null;
    Vector<NegotiationMessage> mesgHistory = new Vector<NegotiationMessage>(0,1);
    Vector<String> mesgDescriptions = new Vector<String>(0,1);
    Vector<Vector> mesgTypes = new Vector<Vector>(0,1);
    static final Color colors[] = {Color.BLACK, Color.GREEN, Color.BLUE, new Color(139,69,19), Color.RED};
    Vector lastBoxDrawn = null;
    JPanel protocolDiagram = new JPanel();
    JPanel contents = new JPanel();
    
    public NegotiationJFrame(String name, SphereID s, SphereID d)
    {
        super(name);
        source = s;
        dest = d;
        setLayout(new BorderLayout());
        protocolDiagram.setBorder(BorderFactory.createEtchedBorder());
        add(protocolDiagram,BorderLayout.CENTER);
        contents.setBorder(BorderFactory.createEtchedBorder());
        contents.setSize(getWidth(),100);
        contents.setBackground(new Color(0xFFFFAA));
        add(contents,BorderLayout.SOUTH);
        addMouseMotionListener(new MouseMotionAdapter() {

            public void mouseMoved(MouseEvent me) {
                int x = me.getX();
                int y = me.getY();
                //System.out.println("Mouse over coordinate: " + x + "," + y);
                /*if(lastBoxDrawn != null)
                {
                    int bx = Integer.parseInt(lastBoxDrawn.elementAt(0).toString());
                    int by = Integer.parseInt(lastBoxDrawn.elementAt(1).toString());
                    int bw = Integer.parseInt(lastBoxDrawn.elementAt(2).toString());
                    int bh = Integer.parseInt(lastBoxDrawn.elementAt(3).toString());
                    Graphics g = getGraphics();
                    g.setColor(Color.WHITE);
                    g.clearRect(bx,by,bw,bh);
                    //repaint();
                    //System.out.println("Clearing RECT: " + bx + "," + by + "," + bw + "," + bh);
                }*/
                for(int i=0;i<mesgTypes.size();i++)
                {
                    Vector v = (Vector) mesgTypes.elementAt(i);
                    int bx = Integer.parseInt(v.elementAt(0).toString());
                    int by = Integer.parseInt(v.elementAt(1).toString());
                    int bw = Integer.parseInt(v.elementAt(2).toString());
                    int bh = Integer.parseInt(v.elementAt(3).toString());
                    if(x >= bx && x <= bx+bw && y >= by && y <= by+bh)
                    {
                        String description = mesgDescriptions.elementAt(i);
                        /*Graphics g = getGraphics();
                        g.setColor(Color.BLACK);
                        g.drawRect(x,y,400,20);
                        g.setColor(new Color(0xFFFFAA));
                        g.fillRect(x,y,400,20);
                        g.drawString(description,x+10,y+7);
                        if(lastBoxDrawn == null)
                            lastBoxDrawn = new Vector(4,0);
                        lastBoxDrawn.addElement(x);
                        lastBoxDrawn.addElement(y);
                        lastBoxDrawn.addElement(400);
                        lastBoxDrawn.addElement(20);*/
                        Graphics g = contents.getGraphics();
                        g.setColor(Color.BLACK);
                        g.drawString(description,contents.getX()+20,contents.getY()+20);
                        System.out.println("Mouse over coordinate: " + x + "," + y);
                        break;
                    }
                }
            }

            public void mouseExited(MouseEvent me) {
            }
        });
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
                    int type,subtype;
                    NegotiationMessage mesg = mesgHistory.elementAt(count);
                    count++;
                    if(mesg == null)
                    {
                        type = NegotiationMessageType.UNDEFINED;
                        subtype = NegotiationMessageType.UNDEFINED;
                    }
                    else
                    {
                        type = mesg.getType();
                        subtype = mesg.getSubType();
                    }
                    addArrow(i,flow,type,subtype,mesg);
                    if(flow)
                        flow = false;
                    else
                        flow = true;
                }
            }
        }
    }
    
    public void addArrow(int currpos, boolean in, int type, int subtype, NegotiationMessage currMesg)
    {
        if(currpos < 0)
            return;
        Graphics g = getGraphics();
        if(g != null)
        {
            Font f = new Font("SansSerif",Font.BOLD,12);
            g.setFont(f);
            g.setColor(colors[type]);
            int numEnt = currMesg.numberOfEntries();
            int entryID[] = currMesg.entryIDs();
            String entry[] = currMesg.entries();
            if(!in)
            {
                g.drawLine(150,currpos,450,currpos+40);
                g.fillPolygon(new int[]{450,434,432},new int[]{currpos+40,currpos+28,
                    currpos+48},3);
                String mtype = NegotiationMessageType.toString(type);
                if(subtype != NegotiationMessageType.UNDEFINED)
                    mtype = mtype + " (" + NegotiationMessageType.subTypeString(subtype) + ")";
                double width = 7.8*mtype.length();
                g.draw3DRect(300,currpos-20,(int)width + 16,30,true);
                //g.draw3DRect(300,currpos-20,7+10*mtype.length(),30,true);
                Vector dim = new Vector(4,0);
                dim.addElement(300);
                dim.addElement(currpos-20);
                dim.addElement(7+10*mtype.length());
                dim.addElement(30);
                mesgTypes.addElement(dim);
                g.drawString(mtype,308,currpos);
                int xval = 50;
                int row = currpos;
                String desc = "";
                for(int i=0;i<numEnt;i++)
                {
                    String s = "";
                    s = s + entryID[i] + ": "+ entry[i];
                    /*if(type == NegotiationMessageType.REQUEST)
                        if(currMesg.entryReferral[i] >= 0)
                            s = s + " (Refers to earlier request #" + currMesg.entryReferral[i] + ") ";*/
                    Object op = currMesg.getOption(entryID[i]);
                    String opt = "";
                    if(op instanceof String)
                        opt = ":Option=" + op.toString();
                    if(op instanceof Hashtable[])
                    {
                        Hashtable hta[] = (Hashtable[])op;
                        for(int j=0;j<hta.length;j++)
                            opt = opt + ":Option=" + hta[j];
                    }
                    if(entry[i].equals(""))
                        s = s + ":Option" + opt;
                    Vector vp = currMesg.extras(entryID[i]);
                    String ext = "";
                    for(int j=0;j<vp.size();j++)
                    {
                        Object ob = vp.elementAt(j);
                        if(ob instanceof String)
                        {
                            if(ext.equals(""))
                                ext = ob.toString();
                            else
                                ext = ext + "," + ob.toString();
                        }
                        else
                        {
                            if(ext.equals(""))
                                ext = ob.getClass().toString();
                            else
                                ext = ext + "," + ob.getClass().toString();
                        }
                    }
                    if(entry[i].equals(""))
                        s = s + ":Extras=" + ext;
                    if(desc.equals(""))
                        desc = s;
                    else
                        desc = desc + "\n" + s;
                    //g.drawString(s,xval,row);
                    row = row + 50;
                }
                mesgDescriptions.addElement(desc);
            }
            else
            {
                g.drawLine(450,currpos,150,currpos+40);
                g.fillPolygon(new int[]{150,166,168},new int[]{currpos+40,currpos+28,
                        currpos+48},3);
                String mtype = NegotiationMessageType.toString(type);
                if(subtype != NegotiationMessageType.UNDEFINED)
                    mtype = mtype + " (" + NegotiationMessageType.subTypeString(subtype) + ")";
                double width = 7.8*mtype.length();
                g.draw3DRect(200,currpos-20,(int)width + 16,30,true);
                //g.draw3DRect(200,currpos-20,7+10*mtype.length(),30,true);
                Vector dim = new Vector(4,0);
                dim.addElement(200);
                dim.addElement(currpos-20);
                dim.addElement(7+10*mtype.length());
                dim.addElement(30);
                mesgTypes.addElement(dim);
                g.drawString(mtype,208,currpos);
                int xval = 460;
                int row = currpos;
                String desc = "";
                for(int i=0;i<numEnt;i++)
                {
                    String s = "";
                    if(entry[i].equals(""))
                        s = s + entryID[i];
                    else
                        s = s + entryID[i] + ": "+ entry[i];
                    /*if(type == NegotiationMessageType.REQUEST)
                        if(currMesg.entryReferral[i] >= 0)
                            s = s + " (Refers to earlier request #" + currMesg.entryReferral[i] + ") ";*/
                    Object op = currMesg.getOption(entryID[i]);
                    String opt = "";
                    if(op instanceof String)
                        opt = ":Option=" + op.toString();
                    if(op instanceof Hashtable[])
                    {
                        Hashtable hta[] = (Hashtable[])op;
                        for(int j=0;j<hta.length;j++)
                            opt = opt + ":Option=" + hta[j];
                    }
                    if(entry[i].equals(""))
                        s = s + ":Option" + opt;
                    Vector vp = currMesg.extras(entryID[i]);
                    String ext = "";
                    for(int j=0;j<vp.size();j++)
                    {
                        Object ob = vp.elementAt(j);
                        if(ob instanceof String)
                        {
                            if(ext.equals(""))
                                ext = ob.toString();
                            else
                                ext = ext + "," + ob.toString();
                        }
                        else
                        {
                            if(ext.equals(""))
                                ext = ob.getClass().toString();
                            else
                                ext = ext + "," + ob.getClass().toString();
                        }
                    }
                    if(entry[i].equals(""))
                        s = s + ":Extras=" + ext;
                    if(desc.equals(""))
                        desc = s;
                    else
                        desc = desc + "\n" + s;
                    //g.drawString(s,xval,row);
                    row = row + 50;
                }
                mesgDescriptions.addElement(desc);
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
        frame.setSize(600,1000);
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
                        if(eventQueue.peek() == null)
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
