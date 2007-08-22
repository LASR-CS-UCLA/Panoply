/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;


import java.util.Hashtable;
import java.util.Vector;

import panoply.apps.analyzer.PanoplyLogger;
import panoply.event.*;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereHandle;
import panoply.sphere.SphereID;
import panoply.utils.debug.Debug;

/**
 * @author kfe
 * 
 * TODO To change the template for this generated type comment go to Window -
 * Preferences - Java - Code Style - Code Templates
 */
public class TestApp extends SphereApp  {
    static MembershipQueryEvent mqe;
    public static Vector<SphereID> visited  = new Vector<SphereID>();

    static int txreq = 0;
    static int rxreq = 0;
    static long begintime = 0;
    public TestApp(String args[]) {
        super();
        initialize(this);
		setSphereApp(this);
		setAppName("TestApp");
        
    }

    public static void main(String args[]) {
        Hashtable ht = new Hashtable();
        ht.put("one", 1);
        ht.put("two", 2);
        ht.put("three", 2);
        System.out.println(ht);
        ht.put("one", 10);
        System.out.println(ht);
        
        TestApp ta = new TestApp(args);
		for(int i = 0 ; i<10000;i++) {
			Event se = new Event();
			se.setType(EventType.APPLICATION);
			se.setSubType(EventSubType.QUERY);
			se.setUserType("FlowTest");
			ta.sendMyEvent(se);
			if(i%100==0) System.out.println("\rSent event " +i);
		}
		
            
    }
    

    public void queueEvent(Event evt) {
		logEventQueued(evt);		// logging trace for analyzer
        //if (Debug.on)
        //    Debug.println("TestApp: event returned " + evt.hashCode());
        if(evt instanceof MemberEvent) {
           // System.out.println("Got a membership event.");
        }
        if (evt instanceof DirectedEvent)
            queueEvent(((DirectedEvent) evt).extractEvent());
        if (evt instanceof StateEvent) {
            String []attrval = (String[]) evt.attachment;
            
            if(Debug.on) Debug.println("State response from " + evt.eventproducer + ": " + attrval[0] + ","+ attrval[1]);
        }
        if (evt instanceof MembershipQueryResponse) {
            rxreq++;
            if(rxreq % 50 == 0)
                System.out.println("RX: " + rxreq + " TX: " + txreq);
            // mqe.queueEvent(evt);
            
            SphereHandle[][] relations = (SphereHandle[][]) evt.attachment;
            if (relations != null) {
                SphereID[] path = evt.getVisitedSpheres();
                SphereID[] newpath = new SphereID[path.length + 1];
                System.arraycopy(path, 0, newpath, 0, path.length);
                
                
                 System.out.println("Response from: " + evt.eventproducer
                        + " along path: ");
                for (int i = 0; i < path.length; i++)
                    System.out.print(path[i]+".");
                System.out.println("");
                System.out.print("Parents: ");
                for(int j = 0;j<visited.size();j++)
                    System.out.print(visited.elementAt(j) + " ");
                
                for (int i = 0; i < relations[0].length; i++) {
                       // System.out.println(relations[0][i].getSphereid().toString());
                        if(!visited.contains(relations[0][i].getSphereid())) {
                            newpath[path.length] = relations[0][i].getSphereid();
                        
                            MembershipQueryEvent mqe = new MembershipQueryEvent();

                    		if (PanoplyLogger.on) {
                    			PanoplyLogger.logPanoplyObjectCreated(mqe, this, evt);
                    		}
                    		
                            DirectedEvent de = new DirectedEvent(mqe, newpath);
                            
                    		if (PanoplyLogger.on) {
                    			PanoplyLogger.logPanoplyObjectCreated(de, this, PanoplyLogger.getLastAnalyzerEventLoggedByThread());
                    		}                            
                           
                            visited.add(relations[0][i].getSphereid());
                            sendMyEventAndFlush (de);

        					if (PanoplyLogger.on){
        						de = (DirectedEvent) PanoplyLogger.logPanoplyObjectCreated(
        								new DirectedEvent(
        									(StateEvent) PanoplyLogger.logPanoplyObjectCreated(
        											new StateEvent("SphereClass"),
        											this,
        											evt
        									), 
        									newpath
        								), 
        								this, 
        								PanoplyLogger.getLastAnalyzerEventLoggedByThread());
        					} else {
        						de = new DirectedEvent(new StateEvent("SphereClass"),newpath);
                        	}
                            sendMyEventAndFlush (de);
                            
                            txreq++;
                        }
                    }
                System.out.println();
                System.out.print("Children:");
                for (int i = 0; i < relations[1].length; i++) {
                    System.out.print(relations[1][i].getSphereid().toString() + " ");
                }
                System.out.println("");
            }
        }

    }

    public int [] getEventInterest() { //TODO: fix this, these aren't used
        return null;
    }

    public String[] getUserInterest() {
        return null;
    }

}
