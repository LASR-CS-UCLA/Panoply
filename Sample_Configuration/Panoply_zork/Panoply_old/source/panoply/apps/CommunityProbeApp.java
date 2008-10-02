/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;


import java.util.StringTokenizer;

import panoply.event.*;
import panoply.iface.*;
import panoply.network.Network;
import panoply.sphere.*;

public class CommunityProbeApp extends SphereApp {
    String []commands = {"probe", "stopprobe" };
    SpherePrefs sp;
    
    public CommunityProbeApp(String args[]) {
        super(args);
        initialize(this);
        System.out.println("CommunityProbeApp: registering interface");
        sp = SpherePrefs.getInstance();
        sp.registerAppInterface(commands, this);
    }
    

    public void executeCommand(String s) {
        if(s.startsWith("probe")) {
            String rest = s.substring(5);
            StringTokenizer st = new StringTokenizer(rest," ");
            Network spherenet = new Network(st.nextToken());
            spherenet.setNetworkDesc(st.nextToken());
            spherenet.setNetworkName(st.nextToken());
            Event e = new Event(new EventType(EventType.APPLICATION), new EventSubType(EventSubType.START));
            e.setUserType("CommunityProbeStart");
            e.setAttachment(spherenet);      
            localsphere.deliverEvent(e);
			localsphere.flushEvents();
        } 
        else if(s.startsWith("stopprobe")) {
            Event e = new Event(new EventType(EventType.APPLICATION), new EventSubType(EventSubType.START));
            e.setUserType("CommunityProbeStop");
            localsphere.deliverEvent(e);
			localsphere.flushEvents();
        }
    }
	
  
    public void queueEvent(Event evt) {    
    }
    public int [] getEventInterest() { return null; }
    public String[] getUserInterest() { return null; }

    public void run() {
        Interface.createAndStart();
    }

    public static void main(String args[]) {
        CommunityProbeApp ta = new CommunityProbeApp(args);
        Interface.createAndStart();
    }
    
}
