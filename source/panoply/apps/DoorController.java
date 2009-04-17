/*
 * Created on Mar 14, 2005
 *
 * TODO To change the template for this generated file go to
 * Window - Preferences - Java - Code Style - Code Templates
 */
package panoply.apps;

import java.net.URL;
import java.util.Enumeration;
import java.util.Vector;

import analyzer.event.AnalyzerEvent;
import analyzer.log.AnalyzerEventParameter;
import analyzer.object.AnalyzerObject;
import gnu.io.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.event.ParameterName;
import panoply.apps.analyzer.log.CodeID;
import panoply.apps.analyzer.log.PanoplyLogger;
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
    
	AnalyzerEvent evtAppCreated = null;
	AnalyzerEvent evtPortFound = null;
	AnalyzerEvent evtPortOpen = null;
    
    public DoorController() {
        super();
        initialize(this);
        setSphereApp(this);
		setAppName("DoorController");
		
		if (PanoplyLogger.on){ 
			evtAppCreated = PanoplyLogger.logPanoplyObjectCreated(
				CodeID.DC_APP_CREATE, 
				this, null, null, null);
		}
		
		System.out.println("Searching for COM port");
		Enumeration pList = CommPortIdentifier.getPortIdentifiers();
		while(pList.hasMoreElements()) {
			CommPortIdentifier cpi = (CommPortIdentifier) pList.nextElement();
			String name = cpi.getName();
			System.out.print("Port " + name + " ");
			
			if(cpi.getPortType() == CommPortIdentifier.PORT_SERIAL) {

				if (PanoplyLogger.on){
					evtPortFound = PanoplyLogger.logPanoplyEventProcessed(
							CodeID.DC_PORT_FOUND, 
							PanoplyAnalyzerEventTypes.DOOR_CONTROLLER_PORT_FOUND,
							null, this, 
							evtAppCreated, 
							new AnalyzerEventParameter(ParameterName.Port, name)
							);
				}
				
			    System.out.println(" is a serial port. " + cpi);
			    try {
			    	serial = (SerialPort) cpi.open("Door",1000);
			    	serial.setRTS(false);
					if (PanoplyLogger.on){
						evtPortOpen = PanoplyLogger.logPanoplyEventProcessed(
								CodeID.DC_PORT_OPEN, 
								PanoplyAnalyzerEventTypes.DOOR_CONTROLLER_PORT_OPEN,
								null, this, 
								evtPortFound, 
								new AnalyzerEventParameter(ParameterName.Port, name)
								);
					}
			    } catch(PortInUseException piue) {
			    	System.err.println("Port in use: " + name);
			    }
			    break;
			}
		}
		System.out.println("Done searching for COM port");
    	new Thread(this).start();
	}

    public void handleEvent(Event evt) {
        if(evt.getSubTypeVal() == EventSubType.START){
			if (PanoplyLogger.on){
				Vector<AnalyzerObject> condlst = new Vector<AnalyzerObject>();
				condlst.add(evt);
				condlst.add(evtPortOpen);
				evtPortFound = PanoplyLogger.logPanoplyEvent(
						CodeID.DC_DOOR_OPEN,									// protocolID,
						PanoplyAnalyzerEventTypes.DOOR_CONTROLLER_DOOR_OPEN, 	// event interface
						null,				 									// unknown creator
						null,	 												// sender
						this,					 								// processor is assigned to receiver field
						AnalyzerEvent.EVENTSTATUS_PROCESSING, 
						condlst,												// the condition
						null													// param
					);
			}  
            start();
        } else if (evt.getSubTypeVal() == EventSubType.STOP){ 
			if (PanoplyLogger.on){
				Vector<AnalyzerObject> condlst = new Vector<AnalyzerObject>();
				condlst.add(evt);
				condlst.add(evtPortOpen);
				evtPortFound = PanoplyLogger.logPanoplyEvent(
						CodeID.DC_DOOR_CLOSE,									// protocolID,
						PanoplyAnalyzerEventTypes.DOOR_CONTROLLER_DOOR_CLOSE, 	// event interface
						null,				 									// unknown creator
						null,	 												// sender
						this,					 								// processor is assigned to receiver field
						AnalyzerEvent.EVENTSTATUS_PROCESSING, 
						condlst,												// the condition
						null													// param
					);
			}   
            stop();        
        }
    }
    
    /**
     * 
     */
    public void start() {

    	if (serial!=null){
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
    }

    
    public void stop() {
    	if(serial.isRTS()) serial.setRTS(false);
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
    	// NAM NGUYEN: to create bug, use this line
    	// to remove bug, comment it out
    	// evt.setSubType(EventSubType.STOP);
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
