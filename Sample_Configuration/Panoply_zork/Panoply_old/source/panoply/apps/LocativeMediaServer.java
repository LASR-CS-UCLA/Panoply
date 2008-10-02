/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;



import java.io.Serializable;
import panoply.event.*;
import panoply.sphere.SphereApp;

/**
 * Main LocativeMediaServer application
 * 
 * App Logic:
 *      -Register with device sphere for membership events
 *      
 */

public class LocativeMediaServer extends SphereApp implements Serializable, Runnable {
    
    public LocativeMediaServer(String args[]) {
        super(args);
        initialize(this);
        Thread lmthread = new Thread(this);
        lmthread.start();
    }
    
    public static void main(String args[]) {
        //start the application and connect to the local sphere
        LocativeMediaServer ta = new LocativeMediaServer(args);
        
        //register for membership events
    }
    

    public void queueEvent(Event evt) {
        
        if (evt instanceof DirectedEvent)
            queueEvent(((DirectedEvent) evt).extractEvent());
        
        else if (evt instanceof StateEvent) {
            processStateEvent((StateEvent) evt);
        } 
        
        else if (evt instanceof MemberEvent) {
            processMemberEvent((MemberEvent) evt);
            
        }
        
    }
    
    public void processMemberEvent(MemberEvent evt) {
        if(evt.getSubType().val == EventSubType.REGISTER) {
            
        }
        
    }
    
    public void processStateEvent(StateEvent evt) {
        if(evt.getSubType().val == EventSubType.REQUEST) {
            String staterequest = (String) evt.attachment;
            System.out.println("LMS***: StateRequest: " + staterequest + " from: " + evt.eventproducer);
            
			if(staterequest.startsWith("init:game")) {
                  //localsphere.deliverEvent(StateEvent.generateStateResponse(evt,new String[] {"init:game", "<?xml version=\"1.0\" encoding=\"UTF-8\" ?><!--list of initialization commands to setup a new game--><location name=\"init\" path=\"none\"><enteractor name=\"Morrison\" location=\"office\"/><setval var=\"WesleyState\" val=\"start\"/>   <setval var=\"MorrisonState\" val=\"start\"/>  <setval var=\"RowanHeard\" val=\"false\"/>     <setval var=\"RenataLeftLab\" val=\"false\"/>  <setval var=\"AmandaRoyce\" val=\"start\"/>    </location>"}));
                  //localsphere.flushEvents();
            }
        } else {
            String stateinfo[] = (String []) evt.attachment;
            System.out.println("LMS***: StateUpdate: " + stateinfo[0] + ":" + stateinfo[1]);
			localsphere.deliverEvent(new StateEvent());
					}
    }
    
    public void run() {
        System.out.println("LocativeMedia Server running");
        Event evt = new Event();
        evt.setType(EventType.EVENT);
        evt.setSubType(EventSubType.REGISTER);
        evt.setAttachment(EventMatcher.createEventMatcher(new int[]{EventType.MEMBERSHIP,EventType.STATE}, null));
        localsphere.deliverEvent(evt);
        localsphere.flushEvents();
        
        //Query the local device sphere for current membership info
        //MembershipQueryEvent mqe = new MembershipQueryEvent();
        //localsphere.deliverEvent(mqe);
        //localsphere.flushEvents();

    }

    public int [] getEventInterest() { //TODO: fix this, these aren't used
        return null;
    }

    public String[] getUserInterest() {
        return null;
    }
}
