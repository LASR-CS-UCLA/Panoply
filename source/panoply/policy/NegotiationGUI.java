/**
 * 
 */
package panoply.policy;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.Hashtable;
import java.util.Vector;
import java.util.concurrent.PriorityBlockingQueue;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.BevelBorder;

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
    int startpos = 160;
    int endpos = 160;
    boolean flowStart = true;        // Indicates direction of the first arrow
    String directionSet = null;
    Vector<NegotiationMessage> mesgHistory = new Vector<NegotiationMessage>(0,1);
    Vector<String> mesgDescriptions = new Vector<String>(0,1);
    Vector<Vector> mesgTypes = new Vector<Vector>(0,1);
    Vector<Long> processTimes = new Vector<Long>(0,1);
    Vector<Long> transitTimes = new Vector<Long>(0,1);
    static final Color colors[] = {Color.BLACK, Color.GREEN, Color.BLUE, new Color(139,69,19), Color.RED};
    JPanel protocolDiagram = new JPanel();
    JPanel contents = new JPanel();
    JPanel printer = new JPanel();
    JTextArea jta = new JTextArea(3,1);
    boolean outside = true;
    boolean mouseStarted = false;
    static int maxDiagramLimit;
    
    public NegotiationJFrame(String name, SphereID s, SphereID d)
    {
        super(name);
        source = s;
        dest = d;
        //setLayout(new BorderLayout());
        setLayout(new GridLayout(5,1));
        protocolDiagram.setBackground(Color.WHITE);
        //add(protocolDiagram,BorderLayout.CENTER);
        add(protocolDiagram);
        contents.setBackground(new Color(0xFFFFAA));
        //contents.setLayout(new GridLayout(1,1));
        contents.setLayout(new BorderLayout());
        jta.setBackground(new Color(0xFFFFAA));
        jta.setForeground(Color.BLACK);
        jta.setEditable(false);
        jta.setFont(new Font("Helvetica",Font.BOLD,15));
        jta.setText("");
        JScrollPane jsp = new JScrollPane(jta);
        //contents.add(jta);
        //contents.add(jsp);
        contents.add(jsp,BorderLayout.CENTER);
        contents.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        //add(contents,BorderLayout.PAGE_END);
        add(new JPanel());
        add(new JPanel());
        add(new JPanel());
        add(contents);
        ImageIcon printImg = new ImageIcon("resources/print.jpg");
        JButton printButton = new JButton();
        printButton.setIcon(printImg);
        printButton.addActionListener(new PrintUIWindow(this));
        printer.add(printButton);
        contents.add(printer,BorderLayout.LINE_END);
        pack();
        addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseMoved(MouseEvent me) {
                int x = me.getX();
                int y = me.getY();
                boolean inside = false;
                for(int i=0;i<mesgTypes.size();i++)
                {
                    Vector v = mesgTypes.elementAt(i);
                    int bx = Integer.parseInt(v.elementAt(0).toString());
                    int by = Integer.parseInt(v.elementAt(1).toString());
                    int bw = Integer.parseInt(v.elementAt(2).toString());
                    int bh = Integer.parseInt(v.elementAt(3).toString());
                    if(x >= bx && x <= bx+bw && y >= by && y <= by+bh)
                    {
                        if(outside)
                            paint(null);
                        String description = mesgDescriptions.elementAt(i);
                        jta.setFont(new Font("Helvetica",Font.BOLD,15));
                        jta.setText(description);
                        inside = true;
                        outside = false;
                        break;
                    }
                }
                if(!inside)
                {
                    if(!mouseStarted)
                    {
                        mouseStarted = true;
                        paint(null);
                    }
                    outside = true;
                    jta.setFont(new Font("Helvetica",Font.BOLD,15));
                    //jta.setText("");
                }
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
            g.drawString(source.getReadablename(),getWidth()/2 - 180,50);
            g.drawString(dest.getReadablename(),getWidth()/2 + 120,50);
            int height = endpos - 180;//550
            g.fillRect(getWidth()/2 - 160,100,10,100 + height);
            g.fillRect(getWidth()/2 + 150,100,10,100 + height);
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
                int currpos = startpos;
                if(flowStart)
                    currpos = startpos + NegotiationGUI.GAP;
                for(int i=0;i<transitTimes.size();i++)
                {
                    long time = transitTimes.elementAt(i);
                    if(time >= 0)
                    {
                        g.drawLine(getWidth()/2 - 220,currpos,getWidth()/2 - 160,currpos);
                        g.drawLine(getWidth()/2 - 220,currpos+NegotiationGUI.GAP+40,getWidth()/2 - 160,currpos+NegotiationGUI.GAP+40);
                        g.fillPolygon(new int[]{getWidth()/2-190,getWidth()/2-194,getWidth()/2-186},
                                new int[]{currpos,currpos+8,currpos+8}, 3);
                        g.fillPolygon(new int[]{getWidth()/2-190,getWidth()/2-194,getWidth()/2-186},
                                new int[]{currpos+NegotiationGUI.GAP+40,currpos+NegotiationGUI.GAP+32,currpos+NegotiationGUI.GAP+32}, 3);
                        g.drawLine(getWidth()/2 - 190,currpos,getWidth()/2 - 190,currpos+55);
                        g.drawLine(getWidth()/2 - 190,currpos+NegotiationGUI.GAP-15,getWidth()/2 - 190,currpos+NegotiationGUI.GAP+40);
                        String s = "" + time;
                        double width = 9*s.length();
                        g.drawString(s,getWidth()/2-190-(int)width/2,currpos+70);
                        g.drawString("msec",getWidth()/2-210,currpos+84);
                        currpos = currpos + 2*NegotiationGUI.GAP;
                    }
                }
                currpos = startpos-60;
                if(flowStart)
                    currpos = startpos + 40;
                for(int i=0;i<processTimes.size();i++)
                {
                    long time = processTimes.elementAt(i);
                    if(time >= 0)
                    {
                        g.drawLine(getWidth()/2 - 220,currpos,getWidth()/2 - 160,currpos);
                        g.drawLine(getWidth()/2 - 220,currpos+NegotiationGUI.GAP-40,getWidth()/2 - 160,currpos+NegotiationGUI.GAP-40);
                        g.fillPolygon(new int[]{getWidth()/2-190,getWidth()/2-194,getWidth()/2-186},
                                new int[]{currpos,currpos+8,currpos+8}, 3);
                        g.fillPolygon(new int[]{getWidth()/2-190,getWidth()/2-194,getWidth()/2-186},
                                new int[]{currpos+NegotiationGUI.GAP-40,currpos+NegotiationGUI.GAP-48,currpos+NegotiationGUI.GAP-48}, 3);
                        g.drawLine(getWidth()/2 - 190,currpos,getWidth()/2 - 190,currpos+15);
                        g.drawLine(getWidth()/2 - 190,currpos+NegotiationGUI.GAP-55,getWidth()/2 - 190,currpos+NegotiationGUI.GAP-40);
                        String s = "" + time;
                        double width = 9*s.length();
                        g.drawString(s,getWidth()/2-190-(int)width/2,currpos+30);
                        g.drawString("msec",getWidth()/2-210,currpos+44);
                        currpos = currpos + 2*NegotiationGUI.GAP;
                    }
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
                g.drawLine(getWidth()/2 - 150,currpos,getWidth()/2 + 150,currpos+40);
                g.fillPolygon(new int[]{getWidth()/2 + 150,getWidth()/2 + 134,getWidth()/2 + 132},
                        new int[]{currpos+40,currpos+28,currpos+48},3);
                String mtype = NegotiationMessageType.toString(type);
                if(subtype != NegotiationMessageType.UNDEFINED)
                    mtype = mtype + " (" + NegotiationMessageType.subTypeString(subtype) + ")";
                double width = 7.8*mtype.length();
                g.draw3DRect(getWidth()/2,currpos-20,(int)width + 16,30,true);
                //g.draw3DRect(300,currpos-20,7+10*mtype.length(),30,true);
                Vector dim = new Vector(4,0);
                dim.addElement(getWidth()/2);
                dim.addElement(currpos-20);
                dim.addElement(7+10*mtype.length());
                dim.addElement(30);
                mesgTypes.addElement(dim);
                g.drawString(mtype,getWidth()/2 + 8,currpos);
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
                g.drawLine(getWidth()/2 + 150,currpos,getWidth()/2 - 150,currpos+40);
                g.fillPolygon(new int[]{getWidth()/2 - 150,getWidth()/2 - 134,getWidth()/2 - 132},
                        new int[]{currpos+40,currpos+28,currpos+48},3);
                String mtype = NegotiationMessageType.toString(type);
                if(subtype != NegotiationMessageType.UNDEFINED)
                    mtype = mtype + " (" + NegotiationMessageType.subTypeString(subtype) + ")";
                double width = 7.8*mtype.length();
                g.draw3DRect(getWidth()/2 - 100,currpos-20,(int)width + 16,30,true);
                //g.draw3DRect(200,currpos-20,7+10*mtype.length(),30,true);
                Vector dim = new Vector(4,0);
                dim.addElement(getWidth()/2 - 100);
                dim.addElement(currpos-20);
                dim.addElement(7+10*mtype.length());
                dim.addElement(30);
                mesgTypes.addElement(dim);
                g.drawString(mtype,getWidth()/2 - 92,currpos);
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
    Vector<NegotiationJFrame> frameList = new Vector<NegotiationJFrame>(0,1);
    int currpos = 120;
    static int GAP = 100;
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
        frameList.addElement(frame);
        initialize(this);
        Event evt = new Event();
        evt.eventproducer = new SphereID(getAppName());
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        evt.setAttachment(EventMatcher.createEventMatcher(getEventInterest(),null));
        if(Debug.on) Debug.println("NegotiationGUI: Sending registry event");
        frame.setSize(800,980);
        frame.maxDiagramLimit = frame.contents.getY();
        //frame.setBackground(Color.WHITE);
        frame.setVisible(true);
        sendMyEvent(evt);
    }
    
    // EventReceiver interface 
    public void queueEvent(Event evt)
    {
		logEventQueued(evt);		// logging trace for analyzer
        synchronized(eventQueue) {
            eventQueue.offer(evt);
            eventQueue.notifyAll();
        }
    }
    
    private void spawnNewWindow()
    {
        int messages = frame.mesgHistory.size();
        NegotiationMessage lastNM = frame.mesgHistory.elementAt(messages-1);
        if(lastNM.getType() == NegotiationMessageType.TERMINATE)
            return;
        NegotiationJFrame newJFrame = new NegotiationJFrame(getAppName(),source,dest);
        newJFrame.setSize(800,980);
        newJFrame.setVisible(true);
        frameList.addElement(newJFrame);
        frame = newJFrame;
        currpos = 120;
        SphereID lasts = new SphereID(Controller.removeApostrophes(lastNM.getSrc()), true);
        SphereID lastd = new SphereID(Controller.removeApostrophes(lastNM.getDst()), true);
        frame.mesgHistory.addElement(lastNM);
        if(lasts.equals(source) && lastd.equals(dest))
        {
            // Add outgoing arrow
            if(frame.directionSet == null)
            {
                frame.directionSet = "out";
                frame.flowStart = false;
                Vector ptimes = frameList.elementAt(frameList.size()-2).processTimes;
                frame.processTimes.addElement((Long) ptimes.elementAt(ptimes.size()-1));
            }
        }
        else if(lastd.equals(source) && lasts.equals(dest))
        {
            if(frame.directionSet == null)
            {
                frame.directionSet = "in";
                frame.flowStart = true;
            }
        }
        currpos = currpos + GAP;
        frame.endpos = currpos;
        frame.paint(null);
        frame.protocolDiagram.setBackground(Color.WHITE);
        frame.contents.setBackground(new Color(0xFFFFAA));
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
                    frame.maxDiagramLimit = frame.contents.getY();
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
                            if(frame.directionSet == null)
                            {
                                frame.directionSet = "out";
                                frame.flowStart = false;
                            }
                            currpos = currpos + GAP;
                            frame.endpos = currpos;
                            frame.paint(null);
                            frame.protocolDiagram.setBackground(Color.WHITE);
                            frame.contents.setBackground(new Color(0xFFFFAA));
                        }
                        else if(d.equals(source) && s.equals(dest))
                        {
                            // Add incoming arrow
                            if(frame.directionSet == null)
                            {
                                frame.directionSet = "in";
                                frame.flowStart = true;
                            }
                            currpos = currpos + GAP;
                            frame.endpos = currpos;
                            frame.paint(null);
                            frame.protocolDiagram.setBackground(Color.WHITE);
                            frame.contents.setBackground(new Color(0xFFFFAA));
                        }
                        int msize = frame.mesgHistory.size();
                        int tsize = frame.processTimes.size();
                        if(frame.flowStart)
                            tsize = frame.processTimes.size() + frame.transitTimes.size() + 1;
                        else if(!frame.flowStart)
                            tsize = frame.processTimes.size() + frame.transitTimes.size();
                        if(frame.endpos + NegotiationGUI.GAP > frame.maxDiagramLimit && msize == tsize)
                            spawnNewWindow();
                    }
                    else
                    {
                        Object pea = pe.getAttachment();
                        long time = -1;
                        if(pea != null)
                        {
                            String s = pea.toString();
                            java.util.StringTokenizer st = new java.util.StringTokenizer(s,":");
                            String type = st.nextToken();
                            time = Long.parseLong(st.nextToken());
                            if(type.equals("P"))
                                frame.processTimes.addElement(time);
                            else if(type.equals("T"))
                                frame.transitTimes.addElement(time);
                            frame.paint(null);
                            frame.protocolDiagram.setBackground(Color.WHITE);
                            frame.contents.setBackground(new Color(0xFFFFAA));
                            if(frame.endpos + NegotiationGUI.GAP > frame.maxDiagramLimit)
                                spawnNewWindow();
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
