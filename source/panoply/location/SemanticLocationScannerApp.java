package panoply.location;

import java.net.URL;
import java.util.StringTokenizer;

import panoply.utils.debug.*;
import panoply.event.*;
import panoply.iface.*;
import panoply.sphere.*;

public class SemanticLocationScannerApp extends SphereApp {
	public final static String ALARM_FILE_TAG = "AlarmFile";
	public final static String scanCommand = "scan";
	public final static String ModuleName = "SemanticLocationScannerApp"; 
	public final static int MAXX = 100;
	public final static int MAXY = 100;
	public final static long MAX_TIME=3600*24;	// 1 day
	String[] commands = {SemanticLocationScanner.beginScanCommand, 
			SemanticLocationScanner.endScanCommand, 
			"beginAntiScan", 
						 "pauseScan", "resumeScan", "abortScan",
						 "beginTag", "endTag", "processTraces", "playTrace",
						 scanCommand};
	SpherePrefs sp;
	String alarmFile = null;

	public SemanticLocationScannerApp(String args[]) {
		super();

		initialize(this);
		
        setSphereApp(this);
		setAppName(ModuleName);

		sp = SpherePrefs.getInstance();
		sp.registerAppInterface(commands, this);
		
		alarmFile = SpherePrefs.getProperty(ALARM_FILE_TAG, null);
		if (alarmFile==null) {
			System.out.println("No alarm file set, please set the tag "+ALARM_FILE_TAG);
		}
	}

	public void queueEvent(Event event) { }
	public int [] getEventInterest() { return null; }
	public String[] getSupplementalEventInterest() { return null; }

	public void run() {
		Interface.createAndStart();
	}

	public static void main(String args[]) {
		SemanticLocationScannerApp slsa = new SemanticLocationScannerApp(args);
		Interface.createAndStart();
	}

	public void executeCommand(String s) {
		if (s.startsWith(scanCommand)) {
			autoScan(s);
		} else {
			Event e = new Event(new EventType(EventType.APPLICATION),"SLSControl");
			e.setAttachment(s);
	        sendMyEventAndFlush (e);
		}
	}
	
	/**
	 * @param command MUST be a scanCommand
	 */
	protected void autoScan(String command){
		if (command==null) {
			printInstruction();
			return;
		}
		StringTokenizer st = new StringTokenizer(command);
		// command = scanCommand
		if (!st.hasMoreTokens()) {
			printInstruction();
			return;			
		}
		st.nextToken();

		// get x,y
		int x,y;
		if (!st.hasMoreTokens()) {
			printInstruction();
			return;			
		}		
		String s = st.nextToken();
		try {
			x = Integer.parseInt(s);
		} catch (Exception e){
			printInstruction();
			return;						
		}
		if (!st.hasMoreTokens()) {
			printInstruction();
			return;			
		}
		s = st.nextToken();
		try {
			y = Integer.parseInt(s);
		} catch (Exception e){
			printInstruction();
			return;						
		}
		if ((x<0) || (x>MAXX) || (y<0) || (y>MAXY)) {
			printInstruction();
			return;				
		}
		
		// get location name
		if (!st.hasMoreTokens()) {
			printInstruction();
			return;			
		}
		String location = st.nextToken();
		
		// get timer if specify
		int timer = 3600;
		if (st.hasMoreTokens()){
			s = st.nextToken();
			try {
				timer = Integer.parseInt(s);
			} catch (Exception e){
				printInstruction();
				return;						
			}	// try
		}	// if
		if ((timer<=0) || (timer>MAX_TIME)) {
			printInstruction();
			return;				
		}
		Event event = new Event(new EventType(EventType.APPLICATION),"SLSControl");
		event.setAttachment(SemanticLocationScanner.beginScanCommand+" "+x+"-"+y+"-"
					+location);
        sendMyEventAndFlush (event);
        long startTime = System.currentTimeMillis();
		while (true){
			if (System.currentTimeMillis()-startTime >= timer*1000) break;
			System.out.print("\rElapsed "+(System.currentTimeMillis()-startTime)/1000+" seconds");
			try {
				Thread.sleep(1000);
			} catch (Exception ex){
			}
		}
		event = new Event(new EventType(EventType.APPLICATION),"SLSControl");
		event.setAttachment(SemanticLocationScanner.endScanCommand);
        sendMyEventAndFlush (event);
        System.out.println("\r\nFinish scanning.");

        if (alarmFile!=null) {
			try {
				java.applet.AudioClip clip =
					java.applet.Applet.newAudioClip(new URL(alarmFile));
				clip.play();
			} catch (Exception e) {
				e.printStackTrace();
			}
        }
	}
	
	protected void printInstruction(){
		System.out.println("scan x y location_name [time]");
		System.out.println("\t where 0<=x<="+MAXX+" 0<=y<="+MAXY+" 0<time<="+MAX_TIME);
		System.out.println("\t time in seconds, default time = 3600s (1 hour)");
	}
}
