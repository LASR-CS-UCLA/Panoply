/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Rectangle;
import java.awt.Toolkit;

import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.util.AbstractList;
import java.util.Hashtable;
import java.util.Random;
import java.util.StringTokenizer;
import java.util.Vector;

import panoply.event.*;
import panoply.network.Network;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;
import panoply.sphere.SphereMembership;
import panoply.sphere.SpherePrefs;
import panoply.utils.ColorUtils;
import panoply.utils.debug.Debug;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.text.BadLocationException;
import javax.swing.text.StyleContext;
import javax.swing.text.StyledDocument;
import javax.swing.text.html.HTMLDocument;
import javax.swing.text.html.HTMLEditorKit;
import javax.xml.parsers.*;

import org.w3c.dom.Document;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/**
 * Main LocativeMedia application
 * 
 * App Logic: -Register with device sphere for membership events -Connect to
 * configured social spheres, maintain connection -As we receive membership
 * events -extract tags -process through social spheres for relevant content
 * -Display content/actions
 */
public class LocativeMedia extends SphereApp implements Runnable {
    Vector<SphereID> knownspheres = new Vector<SphereID>();
	Hashtable<SphereID,String> localPeers = new Hashtable<SphereID,String>();
    Vector mediasphere = new Vector(5);
    SphereID currloc = null; // our current location -- currently only
                                // supports one location
    SphereID localdevice = null; // ID of the local device, used to construct
                                    // routes
    String locationame = null; // The current location name (according to
                                // markup)
    String priorlocationame = null; // The previous location name
    String physlocationname = null; // Current location name (from
                                    // LocationEvent)
    boolean haslocinfo = false;
    boolean hasmediaserver = false;
    boolean hasinit = false;
    boolean killed = false;
	boolean justgotmediaserver = false;
	
    static LocativeMedia lm;
    int lastindex = 0;
    org.w3c.dom.Document currlocdoc = null; // The current XML location document
    HTMLDocument locdescdoc; // the HTML document we're displaying
    DocumentBuilder xmlparser; // Our XML parser

	
    // Graphical components
    JScrollPane locdescpanel;
    JEditorPane locdesctext;
    JPanel actionpanel;
    JPanel logpanel;
    JPanel mainpanel;
    JPanel charloc;
    JLabel locationlabel;
    JFrame frame;
	JMenuBar menuBar;
    JScrollPane logscrollpane;
    JTextPane eventlog;
    String eventlogstring = "";
    JTextPane character;
    int maxDefaultHeight;
    int maxDefaultWidth;
    int oldHeight;
    int oldWidth;
    private boolean framePacked = false;

    // Color array for colorizing text
    Color[] colors = new Color[] { Color.BLACK, Color.BLUE, Color.RED,
            Color.GREEN, Color.MAGENTA, Color.YELLOW, Color.CYAN,
            Color.DARK_GRAY };

    // TEMP set the path as narrative
    static String path = "narrative-";
    
    // Story Log
    static FileWriter fw = null;
    static String storyLog = null;

    Hashtable variables = new Hashtable(); // in scope varaibles
    Hashtable present = new Hashtable(); // in scope user entities
    private String currentlyInLocation;
    public LocativeMedia(String args[]) {
        super();
        initialize(this);
		setAppName(getAppName()+new Random().nextDouble());

		localdevice = getLocalSphereID();
        localdevice.setPath(new SphereID[] { localdevice });
        knownspheres.add(localdevice);
		
        // TEMP set our name
		for(int i = 0; i<args.length;i++) {
			if(args[i].equals("-n") && i+1<args.length) {
				variables.put(new String("actor.name"), args[i+1]);
			}
				if(args[i].equals("-p") && i+1<args.length) {
					path = args[i+1]+'-';
				}

			
			}
        // setup the Document factory
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        try {
            // setup the XML parser
            xmlparser = dbf.newDocumentBuilder();
        } catch (ParserConfigurationException e) {
            e.printStackTrace();
        }

        // setup graphical components
        setupWidgets();

        // register for membership, location events
        Event evt = new Event();
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        evt.setAttachment(EventMatcher.createEventMatcher(new int[] {
                EventType.MEMBERSHIP, EventType.LOCATION }, null));
        sendMyEventAndFlush (evt);
        
        // Setting up a log for the story
        try{
        storyLog = SpherePrefs.getProperty("ApplicationLogFile","storylog.html");
        if(storyLog != null)
        {
            //fw = new FileWriter(storyLog);
            fw = new FileWriter(storyLog);
            fw.write("");
            fw.close();
            fw = new FileWriter(storyLog,true);
        }
        //fw.append("<html><head><title>" + variables.get("actor.name") + "'s Story</title></head>");
        fw.write("<html><head><title>" + variables.get("actor.name") + "'s Story</title></head>");
        }catch(IOException ioe) {ioe.printStackTrace();}

        // Query the local device sphere for current membership info
        MembershipQueryEvent mqe = new MembershipQueryEvent();
        sendMyEventAndFlush (mqe);
        Thread lmthread = new Thread(this);
        lmthread.start();

    }

    public LocativeMedia(String filename) {
        super();
        // setup the Document factory
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        try {
            // setup the XML parser
            xmlparser = dbf.newDocumentBuilder();
        } catch (ParserConfigurationException e) {
            e.printStackTrace();
        }
        // setup graphical
        setupWidgets();

    }

    /**
     * The main, creates the LocativeMedia applicaiton and registers for events
     * of interest.
     * 
     * @param args
     */
    public static void main(String args[]) {
		File fp = null;
		LocativeMedia lm = null;
        if (args.length > 0) {
            
			for(int i = 0; i<args.length;i++)
				if(args[i].equals("-f") && i+1<args.length) {
					 lm = new LocativeMedia(args[0]);
					  fp = new File(args[i+1]);
				}
            if(fp!=null) {
			StringBuffer sb = new StringBuffer();
            FileInputStream fis = null;
            try {
                fis = new FileInputStream(fp);
            } catch (FileNotFoundException fnfe) {
                System.err.println("XML file " + args[0] + " not found.");
                System.exit(1);
            }
            BufferedReader br = (new BufferedReader(new InputStreamReader(fis)));
            try {
                while (br.ready())
                    sb.append(br.readLine());
            } catch (IOException ioe) {
                ioe.printStackTrace();
            }
            StateEvent fileevent = new StateEvent(new String[] { "loc:",
                    sb.toString() });
            fileevent.eventproducer = new SphereID("test");
            lm.queueEvent(fileevent);
            } else lm = new LocativeMedia(args);
        } else {
            // start the application and connect to the local sphere

            lm = new LocativeMedia(args);
			 
        }

    }

    /**
     * queueEvent(Event evt)
     * 
     * This is called by the AppSphereHandle in SphereApp when we receive an
     * event. These events are farmed out to the appropriate handlers based on
     * event type.
     * 
     */

    public void queueEvent(Event evt) {

        if (evt instanceof DirectedEvent)
            queueEvent(((DirectedEvent) evt).extractEvent());

        else if (evt.getType().val == EventType.LOCATION) {
			System.out.println(evt);
            processLocationEvent((LocationEvent) evt);

        }
        else if (evt instanceof MemberEvent) {
            processMemberEvent((MemberEvent) evt);
        }

        else if (evt instanceof StateEvent) {
            try{
            processStateEvent((StateEvent) evt);
            } catch(IOException ioe) {ioe.printStackTrace();}
        }

        else if (evt instanceof MembershipQueryResponse) {
            processMQREvent((MembershipQueryResponse) evt);
        }

    }

    boolean checkCondition(Node cond) {

        String val = null;
        String var = null;
        String op = null;
        int opidx = 0;
        boolean temp = false;

        // parse ANDs
        if (cond.getNodeName().equals("and")) {
            NodeList andchildren = cond.getChildNodes();
            int andchildrenlen = andchildren.getLength();
            if (andchildrenlen < 1) {
                if (Debug.on)
                    Debug
                            .println("LocativeMedia: AND conditional has no variables");
                return false;
            }
            for (opidx = 0; opidx < andchildrenlen; opidx++)
                if (!andchildren.item(opidx).getNodeName().equals("#text"))
                    break;
            if (null == andchildren.item(opidx))
                return true; // FIX: empty and is true?
            temp = checkCondition(andchildren.item(opidx));
            System.out.println("Cond and check temp: " + temp);
            for (opidx++; opidx < andchildrenlen; opidx++) {
                if (!temp)
                    return false;
                if (andchildren.item(opidx).getNodeName().equals("#text"))
                    continue;
                if (andchildren.item(opidx).getNodeName().equals("#comment"))
                    continue;
                temp = temp && checkCondition(andchildren.item(opidx));
            }
            return temp;
        }

        // parse ORs
        else if (cond.getNodeName().equals("or")) {
            NodeList orchildren = cond.getChildNodes();
            int orchildrenlen = orchildren.getLength();
            if (orchildrenlen < 1) {
                if (Debug.on)
                    Debug
                            .println("LocativeMedia: OR conditional has no variables");
                return false;
            }
            for (opidx = 0; opidx < orchildrenlen; opidx++)
                if (!orchildren.item(opidx).getNodeName().equals("#text"))
                    break;

            temp = checkCondition(orchildren.item(opidx));

            for (int i = opidx + 1; i < orchildrenlen; i++) {
                if (orchildren.item(i).getNodeName().equals("#text"))
                    continue;
                temp = temp || checkCondition(orchildren.item(i));
            }
            return temp;
        }

        // parse NOTs
        else if (cond.getNodeName().equals("not")) {
            NodeList notchildren = cond.getChildNodes();
            // should only have one child
            int notchildrenlen = notchildren.getLength();
            for (opidx = 0; opidx < notchildrenlen; opidx++)
                if (!notchildren.item(opidx).getNodeName().equals("#text"))
                    break;

            return !checkCondition(notchildren.item(opidx));
        }

        // parse valcond
        else if (cond.getNodeName().equals("valcond")) {
            NamedNodeMap attrs = cond.getAttributes();
            for (int i = 0; i < attrs.getLength(); i++) {
                if (attrs.item(i).getNodeName().equals("val"))
                    val = attrs.item(i).getNodeValue();
                else if (attrs.item(i).getNodeName().equals("var"))
                    var = attrs.item(i).getNodeValue();
                else if (attrs.item(i).getNodeName().equals("op"))
                    op = attrs.item(i).getNodeValue();
            }
            System.out.println("in valcond");
			if(op == null) op = "eq";
            if (val != null && var != null && op != null) { // we can evaluate
                String tempval = (String) variables.get(var);
                System.out.println("checking var op val: " + var + "," + op
                        + "," + val);
                if (Debug.on)
                    Debug.println("LocativeMedia: val is " + tempval);
                if (tempval == null) {
                    tempval = "";
                    // if(Debug.on) Debug.println("LocativeMedia: variable is
                    // undefined");
                    // return false; //variable is undefined
                }
				//KFE -- assume no entry for a boolean is false
				if(val.equals("false") && tempval.equals("")) return true;
				if (op.equals("eq"))
                    return tempval.equals(val);
                if (op.equals("ne"))
                    return !tempval.equals(val);
                // if(op.equals("gt"))
                // if(op.equals("lt"))
                // if(op.equals("ge"))
                // if(op.equals("le"))
            } else
                return false;

        }
        // parse varcond -- NOT YET IMPLEMENTED
        else if (cond.getNodeName().equals("varcond")) {

            NamedNodeMap attrs = cond.getAttributes();

        }

        // parse prescond
        else if (cond.getNodeName().equals("prescond")) {
            String name = null;
            NamedNodeMap attrs = cond.getAttributes();
            for (int i = 0; i < attrs.getLength(); i++) {
                if (attrs.item(i).getNodeName().equals("name"))
                    name = attrs.item(i).getNodeValue();
            }
            if (name != null) {
                if (present.contains(name) || localPeers.values().contains(name))
                    return true;
            }

            return false;

        }

        // parse invencond - NOT YET IMPLEMENTED
        else if (cond.getNodeName().equals("invencond")) {

            NamedNodeMap attrs = cond.getAttributes();

        }

        // parse actorcond
        else if (cond.getNodeName().equals("actorcond")) {

            NamedNodeMap attrs = cond.getAttributes();
            for (int i = 0; i < attrs.getLength(); i++) {
                if (attrs.item(i).getNodeName().equals("val"))
                    val = attrs.item(i).getNodeValue();
                else if (attrs.item(i).getNodeName().equals("var"))
                    var = attrs.item(i).getNodeValue();
            }
            if (val != null && var != null) {
                String tempval = (String) variables.get("actor." + var);
                if(tempval == null) { 
					System.out.println("actor."+var+" is not defined.");
					return false;
                }
				if (tempval.equals(val))
                    return true;
            }
            return false;

        }
        return false;
    }

    /**
     * 
     * Parse, interpret and display location text in the location window.
     * 
     * 
     * @param loc
     *            A node in an XML document that contains location information.
     * @param evt
     *            The event that contained the location information.
     * @param reevaluate
     *            Boolean indicating whether or not we're re-evaluating this
     *            location. If so, we leave out the base description and only
     *            re-check actions and scenarios.
     */
    public void displayLocation(Node loc, Event evt, boolean reevaluate) {
        Node item;
        int idx = -1;
		if(loc == null) {
			Debug.println("displayLocation passed null XML node.");
			return;
		}
        NodeList nlist = loc.getChildNodes();
        int colorindex = mediasphere.indexOf(evt.eventproducer) % 8;
        if (colorindex < 0)
            colorindex = 0;
        StringBuffer buff = new StringBuffer();
        String scentext = null;
        if (evt == null)
            evt = new Event();

        if (!reevaluate) {
            // get location description
            item = findItem(nlist, "loctext");

            if (item != null && null == item.getUserData("viewed")) {
                buff.append(processLocText(item));
                setLocationText(buff.toString(), colors[colorindex]);
                item.setUserData("viewed", true, null);
            }

            // get whispertext
            item = findItem(nlist, "whispertext");

            if (item != null && null == item.getUserData("viewed")) {
                buff = new StringBuffer();
                buff.append(processLocText(item));
                setLocationText(buff.toString(), colors[colorindex].brighter());
                item.setUserData("viewed", true, null);
            }

            // get and set variables
            idx = -1;
            while ((idx = findItemIndex(nlist, "setval", idx + 1)) > 0) {
                Node setval = nlist.item(idx);
                if (null == setval.getUserData("set")) {
                    setVariableValue(setval);
                    setval.setUserData("set", true, null);
                }

            }

            // get and set presence
            idx = -1;
            while ((idx = findItemIndex(nlist, "setpresence", idx + 1)) > 0) {
                Node setpres = nlist.item(idx);
                if (null == setpres.getUserData("set")) {
                    setpres.setUserData("set", true, null);
                    setPresence(setpres);
                }
            }

        }
        // get actions and add to action panel
        idx = -1;
        // cleanup actions
        //if (reevaluate == true) {
            actionpanel.removeAll();
            actionpanel.repaint();
        //}

        // register callbacks for actions?
        // when actions are called, reread scenarios and displayed changed
        // scenarios

        while ((idx = findItemIndex(nlist, "action", idx + 1)) > 0) {
            Node action = nlist.item(idx);
            setupAction(action, evt);
        }

        // find any scenarios

        // TODO: if reevaluating, we need to only display scenario text we've
        // not already displayed
        idx = -1;
        while ((idx = findItemIndex(nlist, "scen", idx + 1)) > 0) {
            int condchildidx = 0;
            Node scenario = nlist.item(idx);
            NodeList scenchild = scenario.getChildNodes();
            item = findItem(scenchild, "cond");
            if (item != null) {
                NodeList condchild = item.getChildNodes();
                for (condchildidx = 0; condchildidx < condchild.getLength(); condchildidx++)
                    if (!condchild.item(condchildidx).getNodeName().equals(
                            "#text"))
                        break;
                if (checkCondition(item.getChildNodes().item(condchildidx)))
                    displayLocation(scenario, evt, false);
            }
            // setLocationText("<p>"+scentext,
            // colors[mediasphere.indexOf(evt.eventproducer) % 8]);
        }

    }

    public void setupAction(Node action, Event evt) {
        Node cond = findItem(action.getChildNodes(), "cond");
        int condchildidx = 0;
        NodeAction na = null;
        if (cond != null) {
            NodeList condchild = cond.getChildNodes();
            for (condchildidx = 0; condchildidx < condchild.getLength(); condchildidx++)
                if (!condchild.item(condchildidx).getNodeName().equals("#text"))
                    break;
            if (checkCondition(condchild.item(condchildidx)))
                na = new NodeAction(action, evt);
        } else
            na = new NodeAction(action, evt);
    }

    public Node findItem(NodeList nlist, String name) {

        for (int k = 0; k < nlist.getLength(); k++) {
            if (nlist.item(k).getNodeName().equals(name))
                return nlist.item(k);
        }
        return null;
    }

    public int findItemIndex(NodeList nlist, String name, int start) {

        for (int k = start; k < nlist.getLength(); k++) {
            if (nlist.item(k).getNodeName().equals(name))
                return k;
        }
        return -1;
    }

    public int[] getEventInterest() { // TODO: fix this, these aren't used
        return null;
    }

    public String[] getUserInterest() {
        return null;
    }

    private void insertHTML(String html, int location) throws IOException,
            BadLocationException {
        JEditorPane editor = locdesctext;

        // assumes editor is already set to "text/html" type
        HTMLEditorKit kit = (HTMLEditorKit) editor.getEditorKit();

        javax.swing.text.Document doc = editor.getDocument();
        StringReader reader = new StringReader(html);
        kit.read(reader, doc, location);

    }

    // process embedded HTML inside <loctext> description and push it back into
    // the document
    String processLocText(Node item) {
        NamedNodeMap map;
        Node child;
        StringBuffer buff = new StringBuffer();
        if (item == null)
            System.out.println("item is null!");
        System.out.println("Parsing node " + item.getNodeName()); // + " with
        // value " +
        // item.getNodeValue());
        NodeList children = item.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            child = children.item(i);
            map = child.getAttributes();
            if (!child.getNodeName().equals("#text")) {
                if (child.getNodeName().equals("player")) {
                    buff.append("you");
                    continue;
                } else if (child.getNodeName().equals("Player")) {
                    buff.append("You");
                    continue;
                } else if (child.getNodeName().equals("s")) {
                    continue;
                } else
                    buff.append("<" + child.getNodeName());
                if (map != null)
                    for (int j = 0; j < map.getLength(); j++)
                        if (map.item(j) != null)
                            buff.append(" " + map.item(j).toString());

                buff.append(">" + child.getTextContent() + "</"
                        + child.getNodeName() + ">");
            } else
                buff.append(child.getTextContent());
        }
        buff.append("<p>");
        return buff.toString();
    }

    /**
     * processLocationEvent()
     * 
     * Process a newly received event with location information.
     */

    public void processLocationEvent(LocationEvent evt) {
        String[] locinfo = (String[]) evt.attachment;
        if(locationame != null && priorlocationame != null && !currentlyInLocation.equals("VOID"))
        {
            if(!priorlocationame.equals("null") && !priorlocationame.equals(locationame))
            {
                priorlocationame = new String(locationame);
                try{
                    addEventToLog("LocationLeft:" + priorlocationame);
                }catch(IOException ioe) {
                    System.out.println("LocativeMedia: IOException in processLocationEvent");
                    }
            }
        }
        if(locinfo[0].equals("TheVoid"))
        {
            if(currentlyInLocation == null || !currentlyInLocation.equals("VOID"))
            {
                try{
                    addEventToLog("LocationEntered:The VOID");
                }catch(IOException ioe) {
                    System.out.println("LocativeMedia: IOException in processLocationEvent");
                    }
            }
            currentlyInLocation = "VOID";
            return;
        }
		/*System.out.println("LocationEvent from " + evt.eventproducer
                + " says we're in " + locinfo[0]);
                */
        if (mediasphere.size() <= 0) {
            System.out.println("No media sphere, not asking for update.");
            return;
        }

        // TODO: this only sends to the first media sphere -- if there are
        // multiple ones, we will miss them
        int idx = knownspheres.indexOf(mediasphere.elementAt(0));
        if (idx < 0) {
            System.out.println("idx: " + idx);
            return;
        }

        if (physlocationname == null || !physlocationname.equals(locinfo[0])) {// || waitingonnewloc) { // our
                                                                                // location
                                                                                // has
                                                                                // changed
            System.out.println("Location has changed to " + locinfo[0]);
            currentlyInLocation = locinfo[0];
            actionpanel.removeAll();
            actionpanel.repaint();
            physlocationname = locinfo[0];
            SphereID temp = knownspheres.elementAt(idx);
            sendMyEventAndFlush (new DirectedEvent(new StateEvent("*","LMV"), temp.getPath()));
            DirectedEvent de = new DirectedEvent(new StateEvent("loc:" + path
                    + locinfo[0],"LM"), temp.getPath());
            sendMyEventAndFlush (de);
			
        }
    }

    /**
     * processMemberEvent
     * 
     * When a new MemberEvent shows up, submit a SphereClass query to find out
     * what type of sphere it is.
     * 
     * @param evt
     */

    public void processMemberEvent(MemberEvent evt) {
        SphereHandle sh;
        SphereID id;
        sh = (SphereHandle) evt.attachment;
        id = sh.getSphereid();
		System.out.println(id);
		
        if (evt.getSubTypeVal() == EventSubType.REGISTER) {
            if (Debug.on)
                Debug.println(id + " has been joined.");
			
			 // construct the route to the new member
            SphereID[] path = new SphereID[] { localdevice, id };
			if (localdevice == null)
                System.err.println("processMemberEvent: localdevice is null");
			if (id == null)
                System.err.println("processMemberEvent: id is null");
            id.setPath(path.clone());
            if (!knownspheres.contains(id))
                knownspheres.add(id);

			String []mships = id.getMemberships();	
			for(int i = 0;i<mships.length;i++) {
				System.out.println(mships[i]);
			if(mships[i].equals("InteractiveMedia")) {
				if(Debug.on) Debug.println(id + " is a team member -- getting PlayerName");
				DirectedEvent de = new DirectedEvent(new StateEvent("PlayerName","LMV"),
						id.getPath());
		        sendMyEventAndFlush (de);
				}
			}
			
			
           
            DirectedEvent de = new DirectedEvent(new StateEvent("SphereType"),
                    id.getPath());
            sendMyEventAndFlush (de);

		
		} else if (evt.getSubTypeVal() == EventSubType.UNREGISTER) {
            if (Debug.on)
                Debug.println(id.getReadablename() + " has been disconnected.");
			if(localPeers.containsKey(id)) {
				localPeers.remove(id);
				if (Debug.on)
	                Debug.println("Removing local peer info for " + id.getReadablename());
			}
				
            if (id.getReadablename().equals("InteractiveMedia")
                    && knownspheres.contains(id)) {
                if (Debug.on)
                    Debug.println("Reset hasmediaserver flag");
                hasmediaserver = false;

            } else if (currloc != null && id.equals(currloc) && locationame != null) { // we had a
                // location
                // and now
                // we've
                // lost it
                try {
                    insertHTML("<p><i>You have left " + locationame
                            + ".</i><p>", locdescdoc.getLength());
                } catch (BadLocationException ble) {
                    ble.printStackTrace();
                } catch (IOException ie) {
                    ie.printStackTrace();
                }
                currloc = null;
                locationame = null;
                actionpanel.removeAll();
                actionpanel.repaint();

            }
            if (knownspheres.contains(id)) {
                knownspheres.remove(id);
                if (Debug.on)
                    Debug.println("Removed " + id + " from known spheres.");
            }
            if (mediasphere.contains(id)) {
                mediasphere.remove(id);
                if (Debug.on)
                    Debug.println("Removed " + id + " from media spheres.");
            }
        } else if (evt.getSubTypeVal() == EventSubType.UPDATE) {
            
        }
    }

    public void processMQREvent(MembershipQueryResponse mqr) {
        System.out.println("Got MQR");
		SphereHandle[][] relations = (SphereHandle[][]) mqr.attachment;
        DirectedEvent de;
        // if we've not defined our localdevice, do so now--it should always be
        // entry 0 in the array
        if (localdevice == null) {
            localdevice = mqr.getVisitedSpheres()[0];
            localdevice.setPath(new SphereID[] { localdevice });
            knownspheres.add(localdevice);
            System.out.println("We are attached to: " + localdevice);
        }
		//System.out.println(relations);
        if (relations != null) {
            SphereID[] path = mqr.getVisitedSpheres();
            SphereID[] newpath = new SphereID[path.length + 1];
            System.arraycopy(path, 0, newpath, 0, path.length);

            for (int i = 0; i < relations[0].length; i++) {
                if (!knownspheres.contains(relations[0][i].getSphereid())) {
                    newpath[path.length] = relations[0][i].getSphereid();

                    SphereID sid = relations[0][i].getSphereid();

                    // MembershipQueryEvent mqe = new MembershipQueryEvent();

                    // de = new DirectedEvent(mqe, newpath);

                    for (int j = 0; j < newpath.length; j++)
                        System.out.println(newpath[j].getFullname());

                    sid.setPath(newpath.clone());
                    // localsphere.deliverEvent(de);
                    // localsphere.flushEvents();
                    knownspheres.add(sid);
					System.out.println("Request SphereClass along path " + newpath);
					de = new DirectedEvent(new StateEvent("SphereType"),
                            newpath);
                    sendMyEventAndFlush (de);

                }
            }

        }
    }

    public void processStateEvent(StateEvent evt) throws IOException {
        String[] attrval = (String[]) evt.attachment;
        Document doc = null;
        Node item;
        NodeList nlist;
        NamedNodeMap pmap;
        boolean thisisinit = false;
		System.out.println("Got state event with attrval len " + attrval.length);
        if (attrval[0].startsWith("init")) {
            hasinit = true;
            thisisinit = true;
        }

        if (attrval[0].startsWith("loc:") || attrval[0].startsWith("init")) {
            try {
                doc = xmlparser.parse(new InputSource(new StringReader(attrval[1])));
            } catch (SAXException e) {
                e.printStackTrace();
            } catch (IOException e) {
                e.printStackTrace();
            }
			
            nlist = doc.getElementsByTagName("*");
            item = findItem(nlist, "location");

            if (!thisisinit) {
					clearLocDesc();//reset document
					pmap = item.getAttributes(); // get location name and path name (IF specific)
                    if(locationame != null)
                        priorlocationame = new String(locationame);
	                locationame = pmap.item(0).getNodeValue().toString();
                    locdescpanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory
                            .createTitledBorder(locationame), BorderFactory
                            .createBevelBorder(1)));
                    if(storyLog != null)
                    {
                        String tag = "";
                        if(priorlocationame != null)
                            tag = tag + "<b>Left <font color=\"blue\">" + priorlocationame + "</font></b>.<br><br>";
                        tag = tag + "<b>Entered <font color=\"blue\">" + locationame + "</font></b>.<br><br>";
                        //fw.append(tag);
                        fw.write(tag);
                        addEventToLog("LocationEntered:" + locationame);
                    }
	                int colorint = mediasphere.indexOf(evt.eventproducer);
	                if (colorint < 0) {
	                    System.err.println("processStateEvent: event producer not known in media spheres");
	                    colorint = 0; 
	                }
	            }
            displayLocation(item, evt, false);

        } else if (attrval[0].equals("SphereType")) {
            DirectedEvent de;
            System.out.println("Got sphere class  " + attrval[1] + " for "
                    + evt.eventproducer.getReadablename());
            if (attrval[1].equals("social")
                    && !mediasphere.contains(evt.eventproducer)) {// &&
                // evt.eventproducer.getReadablename().equals("LocativeMedia"))
                // {
                mediasphere.add(evt.eventproducer);
                if (evt.eventproducer.getReadablename().equals(
                        "InteractiveMedia")) {
                    hasmediaserver = true;
					justgotmediaserver = true;
                    SphereID temp = knownspheres.elementAt(knownspheres.indexOf(evt.eventproducer));
                    de = new DirectedEvent(new StateEvent("*","LMV"), temp.getPath());
                    sendMyEventAndFlush (de);
                }
                // refresh location info
                if ((justgotmediaserver || !haslocinfo) && currloc != null) {
                    // for(int i = 0; i<mediasphere.size();i++) {
                    SphereID temp = knownspheres.elementAt(knownspheres
                            .indexOf(evt.eventproducer));
                    System.out.println("printing path to game sphere " + temp
                            + " indexed by " + mediasphere);
                    for (int i = 0; i < temp.getPath().length; i++)
                        System.out.println(temp.getPath()[i].getFullname());
                    de = new DirectedEvent(new StateEvent("loc:"
                            + currloc.getFullname(),"LM"), temp.getPath());
                    sendMyEventAndFlush (de);
                    // }
                }
            }

            /*
             else if (attrval[1].equals("location")) { // found a location
                // sphere
                if (currloc == null || currloc != evt.eventproducer) {
                    currloc = evt.eventproducer; // we found a new location

                    // submit to social sphere and ask for update
                    for (int i = 0; i < mediasphere.size(); i++) {
                        SphereID temp = knownspheres.elementAt(knownspheres
                                .indexOf(mediasphere.elementAt(i)));
                        de = new DirectedEvent(new StateEvent("loc:"
                                + currloc.getFullname(),"LM"), temp.getPath());
                        localsphere.deliverEvent(de);
                        localsphere.flushEvents();
                    }
                }
				return;
            }*/
        } else if(attrval[0].equals("PlayerName")) {
			System.out.println("Found player " + attrval[1] + " at sphere " + evt.eventproducer);
			localPeers.put(evt.eventproducer,attrval[1]);
			
        } else if(evt.usesNamespace()) {
			String []avpairs = (String []) evt.attachment;
			int len = avpairs.length;
			for(int i = 0;i<len;i+=2) {
				variables.put(avpairs[i],avpairs[i+1]);
			}
        } else if(attrval[0].equals("hint"))
        {
            addEventToLog("Hint: " + attrval[1]);
        }
        else if(attrval[0].equals("alert"))
        {
            addEventToLog("Alert: " + attrval[1]);
        }

    }

    public void addEventToLog(String eventLogText) throws IOException
    {
        if(eventLogText.startsWith("Alert"))
        {
            StringTokenizer st = new StringTokenizer(eventLogText,":");
            st.nextToken();
            String charname = (st.nextToken()).trim();
            eventLogText = "<i>Alert</i>: <b>" + charname + "</b> <img height=25 width=25 src=\"file:///" + 
                        SpherePrefs.getProperty("HomeDirectory") + "/resources/" + charname + 
                        ".jpg\"> has entered this location";
        }
        else
            if(eventLogText.startsWith("Hint"))
            {
                StringTokenizer st = new StringTokenizer(eventLogText,":");
                st.nextToken();
                String hint = (st.nextToken()).trim();
                eventLogText = "<i>Hint</i>: <b>" + hint + "</b>";
            }
        else if(eventLogText.startsWith("LocationLeft"))
        {
            StringTokenizer st = new StringTokenizer(eventLogText,":");
            st.nextToken();
            String oldloc = (st.nextToken()).trim();
            if(!oldloc.equals("null"))
                eventLogText = "<i>Left location</i>: <b>" + oldloc + "</b>";
            else
                return;
        }
        else if(eventLogText.startsWith("LocationEntered"))
        {
            StringTokenizer st = new StringTokenizer(eventLogText,":");
            st.nextToken();
            String newloc = (st.nextToken()).trim();
            eventLogText = "<i>Entered location</i>: <b>" + newloc + "</b>";
        }
        // Add this text string to the log scroll pane
        StyledDocument sd = eventlog.getStyledDocument();
        try{
            //sd.insertString(sd.getLength(),"<br><br>" + eventLogText,null);
            HTMLEditorKit kit = (HTMLEditorKit) eventlog.getEditorKit();

            HTMLDocument elogdoc = (HTMLDocument) eventlog.getDocument();
            elogdoc.remove(0,elogdoc.getLength());
            if(eventlogstring.length() > 0)
                eventLogText = "<br>" + eventLogText;
            StringReader reader = new StringReader(eventlogstring + eventLogText);
            kit.read(reader, elogdoc, 0);
            eventlogstring = eventlogstring + eventLogText;
            //eventlog.setEditorKit(kit);
            eventlog.repaint();
            eventlog.select(sd.getLength()-1,sd.getLength()-1);
        } catch(BadLocationException ble) {ble.printStackTrace();}
    }
    
    public void run() {
        try {
			 MaintainedJoinEvent je = new MaintainedJoinEvent(new Network(
                     SpherePrefs.getProperty("LocativeMediaServer")));
			 sendMyEventAndFlush (je);
			 StateEvent se = new StateEvent(new String[] {"PlayerName",(String) variables.get("actor.name"),"LMV"});
	        sendMyEventAndFlush (se);
            while (!killed) {
                Thread.sleep(5000);
            }
            try{
                if(storyLog != null)
                {
                    //fw.append("</html>");
                    fw.write("</html>");
                    fw.close();
                }
                }catch(IOException ioe) {ioe.printStackTrace();}
        } catch (InterruptedException ie) {
            ie.printStackTrace();
            try{
            if(storyLog != null)
            {
                //fw.append("</html>");
                fw.write("</html>");
                fw.close();
            }
            }catch(IOException ioe) {ioe.printStackTrace();}
        }

    }

    //
    // insert text in the specified color into
    // the location description window
    public void setLocationText(String text, Color color) {

        try {
            // colorize text by adding font tags with the specified color
            text = "<font color=" + ColorUtils.getHTMLString(color) + ">"
                    + text + "</font>";
            insertHTML(text, locdescdoc.getLength());
            if(storyLog != null)
                //fw.append(text + "<br>");
                fw.write(text + "<br>");
        } catch (BadLocationException e) {
            e.printStackTrace();
        } catch (IOException ie) {
            ie.printStackTrace();
        }

    }

    public void setupWidgets() {
        maxDefaultHeight = Toolkit.getDefaultToolkit().getScreenSize().height - 100;
        maxDefaultWidth = Toolkit.getDefaultToolkit().getScreenSize().width - 100;
        if(maxDefaultHeight < maxDefaultWidth)
            maxDefaultWidth = (480*maxDefaultHeight)/750;
        else
            maxDefaultHeight = (750*maxDefaultWidth)/480;
        JFrame.setDefaultLookAndFeelDecorated(true);
        frame = new JFrame("LocativeMedia");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.addWindowListener(new WindowListener() {
            public void windowClosing(WindowEvent e)
            {
                try{
                if(storyLog != null)
                {
                    //fw.append("</html>");
                    fw.write("</html>");
                    fw.close();
                }
                }catch(IOException ioe) {ioe.printStackTrace();}
            }
            public void windowClosed(WindowEvent e)
            {
                
            }
            public void windowIconified(WindowEvent e)
            {
                
            }
            public void windowDeiconified(WindowEvent e)
            {
                
            }
            public void windowOpened(WindowEvent e)
            {
                
            }
            public void windowActivated(WindowEvent e)
            {
                
            }
            public void windowDeactivated(WindowEvent e)
            {
                
            }
        });
        /*frame.addComponentListener(new ComponentAdapter() {
            public synchronized void componentResized(ComponentEvent ce)
            {
                int currHeight = frame.getHeight();
                int currWidth = frame.getWidth();
                if(!framePacked)
                {
                    mainpanel.setPreferredSize(new Dimension(currWidth,currHeight));
                    actionpanel.setPreferredSize(new Dimension((235*currWidth)/480, ((270*currHeight)/750)));
                    logpanel.setPreferredSize(new Dimension((235*currWidth)/480, ((270*currHeight)/750)));
                    eventlog.setPreferredSize(new Dimension((205*currWidth)/480, ((270*currHeight)/750)));
                    logscrollpane.setPreferredSize(new Dimension((235*currWidth)/480, ((270*currHeight)/750)));
                    locdesctext.setPreferredSize(new Dimension((450*currWidth)/480, ((400*currHeight)/750)));
                    locdescpanel.setPreferredSize(new Dimension(currWidth, ((400*currHeight)/750)));
                    character.setPreferredSize(new Dimension(currWidth,((80*currHeight)/750)));
                    framePacked = true;
                    frame.pack();
                    frame.setVisible(true);
                }
                else
                    framePacked = false;
                oldWidth = currWidth;
                oldHeight = currHeight;
            }
        });*/

		menuBar = createMenus();
		
        // configure the mainpanel
        mainpanel = new JPanel();
        mainpanel.setLayout(new BorderLayout());
        mainpanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        mainpanel.setOpaque(true);

        // configure action panel
        actionpanel = new JPanel(true);
        actionpanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory
                .createTitledBorder("Available Actions"), BorderFactory
                .createBevelBorder(1)));
        //actionpanel.setPreferredSize(new Dimension(235, 350));
        actionpanel.setPreferredSize(new Dimension((235*maxDefaultWidth)/480, ((270*maxDefaultHeight)/750)));
        // actionpanel.setLayout(new CardLayout());

        // configure the logpanel
        logpanel = new JPanel(true);
        logpanel.setBorder(BorderFactory.createBevelBorder(1));
        logpanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory
                .createTitledBorder("Event Log"), BorderFactory
                .createBevelBorder(1)));
        //logpanel.setPreferredSize(new Dimension(235, 350));
        logpanel.setPreferredSize(new Dimension((235*maxDefaultWidth)/480, ((270*maxDefaultHeight)/750)));
        // set up a scroll pane for displaying events in the 'logpanel'
        eventlog = new JTextPane();
        //eventlog.setPreferredSize(new Dimension(205, 350));
        eventlog.setPreferredSize(new Dimension((205*maxDefaultWidth)/480, ((270*maxDefaultHeight)/750)));
        eventlog.setEditable(false);
        // locdesctext.setAutoscrolls(false);
        eventlog.setContentType("text/html");
        eventlog.setEditorKit(new HTMLEditorKit());
        logscrollpane = new JScrollPane(eventlog,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        logscrollpane.setBorder(BorderFactory.createBevelBorder(1));
        logscrollpane.setBorder(BorderFactory.createCompoundBorder(BorderFactory
                .createTitledBorder("Event Log"), BorderFactory
                .createBevelBorder(1)));
        //logscrollpane.setPreferredSize(new Dimension(235, 350));
        logscrollpane.setPreferredSize(new Dimension((235*maxDefaultWidth)/480, ((270*maxDefaultHeight)/750)));

        // configure the location text pane and panel

        locdesctext = new JEditorPane("text/html", "");
        //locdesctext.setPreferredSize(new Dimension(450, 400));
        locdesctext.setPreferredSize(new Dimension((450*maxDefaultWidth)/480, ((400*maxDefaultHeight)/750)));
        locdesctext.setEditable(false);
        // locdesctext.setAutoscrolls(false);
        locdesctext.setEditorKit(new HTMLEditorKit());

        locdescdoc = (HTMLDocument) locdesctext.getDocument();
        locdescdoc.addStyle("current", StyleContext.getDefaultStyleContext()
                .getStyle("default"));

        locdescpanel = new JScrollPane(locdesctext,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        locdescpanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory
                .createTitledBorder("Location Description"), BorderFactory
                .createBevelBorder(1)));
        //locdescpanel.setPreferredSize(new Dimension(480, 400));
        locdescpanel.setPreferredSize(new Dimension(maxDefaultWidth, ((400*maxDefaultHeight)/750)));

        character = new JTextPane();
        character.setEditable(false);
        character.setBackground(Color.LIGHT_GRAY);
        // locdesctext.setAutoscrolls(false);
        character.setContentType("text/html");
        character.setEditorKit(new HTMLEditorKit());
        try{
        try{
        HTMLEditorKit charkit = (HTMLEditorKit) character.getEditorKit();

        HTMLDocument chardoc = (HTMLDocument) character.getDocument();
        String htm = "<h2 align=\"center\" style=\"background-color:white\"><i>nan0sphere</i></h2>";
        htm = htm + "<h3 align=\"right\">" + variables.get("actor.name") + " <img height=30 width=30 src=\"file:///" + 
                SpherePrefs.getProperty("HomeDirectory") + "/resources/" + variables.get("actor.name") + ".jpg\"></h3>";
        StringReader reader = new StringReader(htm);
        charkit.read(reader, chardoc, 0);
        character.repaint();
        } catch(BadLocationException ble) {ble.printStackTrace();}
        } catch(IOException ioe) {ioe.printStackTrace();}
        
        charloc = new JPanel(new BorderLayout());
        character.setPreferredSize(new Dimension(maxDefaultWidth,((80*maxDefaultHeight)/750)));
        charloc.add(character,BorderLayout.PAGE_START);
        charloc.add(locdescpanel,BorderLayout.PAGE_END);
        // add the panels to the mainpanel
        //mainpanel.add(locdescpanel, BorderLayout.PAGE_START);
        mainpanel.add(charloc, BorderLayout.PAGE_START);
        mainpanel.add(actionpanel, BorderLayout.WEST);
        //mainpanel.add(logpanel, BorderLayout.EAST);
        mainpanel.add(logscrollpane, BorderLayout.EAST);
        //mainpanel.setPreferredSize(new Dimension(480, 750));
        mainpanel.setPreferredSize(new Dimension(maxDefaultWidth, maxDefaultHeight));

        // add the mainpanel to the frame and display
        oldHeight = maxDefaultHeight;
        oldWidth = maxDefaultWidth;
        frame.add(mainpanel);
        frame.setJMenuBar(menuBar);
		frame.pack();
        framePacked = true;
        frame.setVisible(true);
    }
	
		public static void setPath(String path) {
			LocativeMedia.path = path;
		}
	
		public JMenuBar createMenus() {
	        JMenuItem mi;
	        // ***** create the menubar ****
	        JMenuBar menuBar = new JMenuBar();
	        menuBar.getAccessibleContext().setAccessibleName("foo");

	        // ***** create File menu 
	        JMenu fileMenu = (JMenu) menuBar.add(new JMenu("Paths"));
	        fileMenu.setMnemonic('P');
	        fileMenu.getAccessibleContext().setAccessibleDescription(("FileMenu.accessible_description"));
			
			
	        createMenuItem(fileMenu, "Narrative", "N",
	                       "Join the Parrative Path", new PathAction("narrative-"));
			

	        createMenuItem(fileMenu, "Nanite", "A",
					  "Join the Nanite Path", new PathAction("nanite-"));

	        createMenuItem(fileMenu, "Future", "F",
	                       "Join the Future Path", new PathAction("future-"));

	        createMenuItem(fileMenu, "Wesley", "W",
	                       "Follow Wesley's Path", null);

				return menuBar;
		
	}

		public JMenuItem createMenuItem(JMenu menu, String label, String mnemonic,
				String accessibleDescription, Action action) {
			JMenuItem mi = (JMenuItem) menu.add(new JMenuItem((label)));
			mi.setMnemonic((mnemonic).charAt(0));
			mi.getAccessibleContext().setAccessibleDescription((accessibleDescription));
			mi.addActionListener(action);
			if(action == null) {
				mi.setEnabled(false);
			}
			return mi;
}

		
    public void setPresence(Node setpres) {
        NamedNodeMap attrs = setpres.getAttributes();
        String val = null;
        String name = null;
        for (int i = 0; i < attrs.getLength(); i++) {
            if (attrs.item(i).getNodeName().equals("name"))
                name = attrs.item(i).getNodeValue();
            else if (attrs.item(i).getNodeName().equals("val"))
                val = attrs.item(i).getNodeValue();
        }
        if (val != null && name != null) {
            if (val.equals("yes")) {
                if (present.contains(name))
                    present.remove(name);
                variables.put(name, val);
            } else if (val.equals("no")) {
                if (present.contains(name))
                    present.remove(name);
            }
        }

    }

    public void setVariableValue(Node setval) {
        NamedNodeMap attrs = setval.getAttributes();
        String val = null;
        String var = null;
        for (int i = 0; i < attrs.getLength(); i++) {
            if (attrs.item(i).getNodeName().equals("val"))
                val = attrs.item(i).getNodeValue();
            else if (attrs.item(i).getNodeName().equals("var"))
                var = attrs.item(i).getNodeValue();
        }
        if (val != null && var != null) {
            // if (variables.contains(var))
            // variables.remove(var);
			if(mediasphere.size()>=1)
			if(var.charAt(0)>'A') { //FIX: if variable starts with a cap, it's a social variable
				SphereID[] path = ((SphereID) (knownspheres.elementAt(knownspheres.indexOf(mediasphere.elementAt(0))))).getPath();
		        sendMyEventAndFlush (new DirectedEvent(new StateEvent(new String[] {var, val, "LMV"}), path));	
			}
			variables.put(var, val);
            System.out.println("Setting " + var + " to " + val);
        }

    }

    public void setVariableToVariable(Node setvar) {
        NamedNodeMap attrs = setvar.getAttributes();
        String var = null;
        String var2 = null;
        for (int i = 0; i < attrs.getLength(); i++) {
            if (attrs.item(i).getNodeName().equals("var"))
                var = attrs.item(i).getNodeValue();
            else if (attrs.item(i).getNodeName().equals("var2"))
                var = attrs.item(i).getNodeValue();
        }
        if (var2 != null && var != null) {
            // if var2 exists in the local variable set, get it
            if (variables.contains(var2)) {
                if (variables.contains(var))
                    variables.remove(var);
                variables.put(var, variables.get(var2));
            }
        }
    }
        public void clearLocDesc() {
            HTMLEditorKit editorKit = new HTMLEditorKit();
            locdescdoc = (HTMLDocument)editorKit.createDefaultDocument();
            locdescdoc.addStyle("current", StyleContext.getDefaultStyleContext()
                    .getStyle("default"));
            locdesctext.setDocument(locdescdoc);
            locdesctext.repaint();
            
        }

	public String getAppName() {
		return "LocativeMedia";
	}
	
    class NodeAction {
        Node actionnode;

        Node acttext;

        Node choicetext;

        Node whispertext;

        Action behavior;

        JButton button;

        int colorindex = 0;

        Event event;
        
        final double textToWidthRatio = 33.0/220.0;

        public NodeAction(Node action, Event evt) {
            actionnode = action;
            event = evt;
            NodeList actionparams = action.getChildNodes();
            acttext = findItem(actionparams, "acttext");
            choicetext = findItem(actionparams, "choicetext");
            // whispertext = findItem(actionparams, "whispertext");

            behavior = new AbstractAction(choicetext.getTextContent()) {
                public void actionPerformed(ActionEvent evt) {
                    if(storyLog != null)
                    {
                        try{
                        //fw.append("<b><font color=\"red\">" + variables.get("actor.name") + "</font>: <font color=\"brown\">" + 
                        fw.write("<b><font color=\"red\">" + variables.get("actor.name") + "</font>: <font color=\"brown\">" + 
                                getValue(Action.NAME) + "</font></b>.<br>");
                        } catch(IOException ioe) {ioe.printStackTrace();}
                    }
                    clearLocDesc();
                    // display acttext to user
                    if (acttext != null)
                        setLocationText("<p><b>" + processLocText(acttext)
                                + "</b><p>", Color.DARK_GRAY);
                    //  action
                    displayLocation(actionnode, new Event(), false);
                    // trigger reparse of Scenarios
                    Node parentNode = actionnode.getParentNode();
                    while (!parentNode.getNodeName().equals("location"))
                        parentNode = parentNode.getParentNode();
                    displayLocation(parentNode, event, true);
                }
            };
            button = new JButton(behavior);
            button.setPreferredSize(new Dimension(actionpanel.getWidth() - 15,
                    20));
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.addMouseListener(new MouseAdapter() {
                JTextArea jta = null;
                public void mouseEntered(MouseEvent me)
                {
                    double maxChars = textToWidthRatio*(actionpanel.getWidth() - 15);
                    String tx = button.getText();
                    if(maxChars < tx.length())
                    {
                        jta = new JTextArea(tx);
                        jta.setLineWrap(true);
                        jta.setWrapStyleWord(true);
                        jta.setBackground(new Color(0xFFFFAA));
                        jta.setBorder(BorderFactory.createLineBorder(Color.black));
                        jta.setSize(new Dimension(actionpanel.getWidth() - 15,5));
                        actionpanel.add(jta);
                        actionpanel.repaint();
                        frame.pack();
                        frame.setVisible(true);
                    }
                }
                
                public void mouseExited(MouseEvent me)
                {
                    if(jta != null)
                    {
                        actionpanel.remove(jta);
                        actionpanel.repaint();
                        frame.pack();
                        frame.setVisible(true);
                    }
                }
            });
            actionpanel.add(button);
            frame.pack();
            frame.setVisible(true);
        }

    }

}

class PathAction extends AbstractAction {
	String path;
	PathAction(String pathname) {
		path = pathname;
	}
	
	public void actionPerformed(ActionEvent e) {
		LocativeMedia.setPath(path);
	}
		
	}
	

