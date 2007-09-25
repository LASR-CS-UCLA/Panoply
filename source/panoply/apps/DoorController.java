/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;

import java.net.URL;
import java.util.Enumeration;
import gnu.io.*;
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
public class DoorController extends SphereApp implements Runnable {
    static Runtime rt = null;
    static DoorController dc = null;
    static SerialPort serial = null;
    
    public DoorController() {
        super();
        initialize(this);
        setSphereApp(this);
		setAppName("DoorController");
   	Enumeration pList = CommPortIdentifier.getPortIdentifiers();
	while(pList.hasMoreElements()) {
		CommPortIdentifier cpi = (CommPortIdentifier) pList.nextElement();
		String name = cpi.getName();
		System.out.print("Port " + name + " ");
		
		if(cpi.getPortType() == CommPortIdentifier.PORT_SERIAL) {
		    System.out.println(" is a serial port. " + cpi);
		    try {
			serial = (SerialPort) cpi.open("Door",1000);
			serial.setRTS(false);
		    } catch(PortInUseException piue) {
			System.err.println("Port in use: " + name);
		    }
		    break;
		}
	}
    	new Thread(this).start();
	}

    public void handleEvent(Event evt) {
        if(evt.getSubTypeVal() == EventSubType.START)  
            start();
        if(evt.getSubTypeVal() == EventSubType.STOP)  
            stop();
        
    }
    
    public void start() {

		if(!serial.isRTS()) {
	    		serial.setRTS(true);
				try {
					java.applet.AudioClip clip =
						java.applet.Applet.newAudioClip(new URL("file:dooropening.wav"));
					clip.play();
				} catch (Exception e) {
					e.printStackTrace();
				}		
		}
				
    }

    
    public void stop() {
                 if(serial.isRTS())
		    	serial.setRTS(false);
         }

    public static void main(String args[]) {
        dc = new DoorController();
        
	}
    
	 public void run() {
		 System.out.println("DoorController running...");
 	    EventMatcher ed = EventMatcher.createEventMatcher(null, new String[] {"DoorControl"});            
	    RegistryEvent re = new RegistryEvent(ed);
        re.eventproducer = new SphereID(sphereappname);
	    System.out.println("DoorController: registering as " + re.eventproducer);
        sendMyEventAndFlush (re);
         Interface.createAndStart();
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
        String interest[] = new String[1];
        interest[0] = new String("DoorControl");
        return interest;
        
    }
}
