/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;

import java.io.IOException;
import java.io.Serializable;
import panoply.event.*;
import panoply.iface.*;
import panoply.sphere.SphereApp;
import panoply.utils.debug.Debug;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class XmmsController extends SphereApp implements Serializable, Runnable {
    static Runtime rt = null;
    static XmmsController xc = null;
    public XmmsController(String args[]) {
        super(args);
        initialize(this);
        setSphereApp(this);
		rt = Runtime.getRuntime();
		setAppName("XmmsController");
		new Thread(this).start();
		
    }
    
    public void handleEvent(Event evt) {
        if(evt.getSubTypeVal() == EventSubType.START)  
            start();
        if(evt.getSubTypeVal() == EventSubType.STOP)  
            stop();
        if(evt.getSubTypeVal() == EventSubType.BACK)
            back();
        if(evt.getSubTypeVal() == EventSubType.FORWARD)
            forward();
        
    }
    
    public void start() {
        try {
            rt.exec("xmms -p");
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }
    
    public void stop() {
        try {
            rt.exec("xmms -u");
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

    public void back() {
        try {
            rt.exec("xmms -r");
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

    public void forward() {
        try {
            rt.exec("xmms -f");
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

    
    public static void main(String args[]) {
        xc = new XmmsController(args);
    }
    
    public void run() {
    	    EventMatcher ed = EventMatcher.createEventMatcher(null, new String[] {"MediaControl"});            
			localsphere.deliverEvent(new RegistryEvent(ed));
            localsphere.flushEvents();
            Interface.createAndStart();
    }
	
    public void queueEvent(Event evt) {
		if(Debug.on) Debug.println("XmmsController: Received event " + evt.toString());
		handleEvent(evt);};
    public int [] getEventInterest() { return null; }
    public String[] getUserInterest() { return null; }
}
