/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;

import java.io.IOException;
import java.net.URL;
import java.util.Enumeration;
import panoply.event.*;
import panoply.iface.*;
import panoply.sphere.SphereApp;
import panoply.sphere.SphereID;

/**
 * @author kfe
 *
 * TODO To change the template for this generated type comment go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
public class BottleRocketController extends SphereApp implements Runnable {
    static Runtime rt = null;
    static BottleRocketController dc = null;
    static int ON = 0;
	static int OFF = 1;
	static int DIM = 0;
    
    public BottleRocketController() {
        super();
        initialize(this);
        setSphereApp(this);
		setAppName("BottleRocketController");
   	    	new Thread(this).start();
	}

    public void handleEvent(Event evt) {
		
		if(evt.getSubTypeVal() == ON)  
            start((String) evt.attachment);
        if(evt.getSubTypeVal() == OFF)  
            stop((String) evt.attachment);
		//if(evt.getSubTypeVal() == DIM)
		//	dim((String) evt.attachment);
    }
    
    public void start(String code) {
		try {
			if(code.length()>1)
				Runtime.getRuntime().exec("br "+code + " ON");
			else
				Runtime.getRuntime().exec("br "+code + " ALL_ON");
		} catch (IOException ie) { }
				
    }

    
    public void stop(String code) {
		try {
			if(code.length()>1)
				Runtime.getRuntime().exec("br "+code + " OFF");
			else
				Runtime.getRuntime().exec("br "+code + " ALL_OFF");
		} catch (IOException ie) { }
	}

    public static void main(String args[]) {
        dc = new BottleRocketController();
	}
    
	 public void run() {
		 System.out.println("BottleRocketController running...");
 	    EventMatcher ed = EventMatcher.createEventMatcher(null, new String[] {"BottleRocketControl"});            
	    RegistryEvent re = new RegistryEvent(ed);
        re.eventproducer = new SphereID(sphereappname);
        sendMyEventAndFlush (re);
         //Interface.createAndStart();
 }
	
	 
    public void queueEvent(Event evt)  {
		if (logEventQueued(evt)){
			// logging trace for analyzer
			System.out.println("DoorController received event from " + evt.eventproducer + ".");
			handleEvent(evt);
		}
    }
	
    public int [] getEventInterest() { 
        return new int[] {EventType.APPLICATION};
    }
    public String[] getUserInterest() { 
		System.out.println("Wrong getUserInterest called");
		System.exit(1);
        String interest[] = new String[1];
        interest[0] = new String("DoorControl");
        return interest;
        
    }
}
