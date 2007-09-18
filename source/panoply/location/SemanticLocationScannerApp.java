package panoply.location;

import java.net.URL;
import java.util.StringTokenizer;

import panoply.event.*;
import panoply.iface.*;
import panoply.sphere.*;

import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.log.PanoplyLogger;

public class SemanticLocationScannerApp extends SphereApp {
	public final static String ALARM_FILE_TAG = "AlarmFile";
	public final static String ALARM_MAX_REPLAY_TAG = "AlarmMaxReplay";
	public final static String ALARM_PAUSE_TIME_TAG = "AlarmPauseTime";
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
	long alarmMaxReplay = -1;
	long alarmPauseTime = 10;

	public SemanticLocationScannerApp(String args[]) {
		super();

		initialize(this);
		
        setSphereApp(this);
		setAppName(ModuleName);
		if (PanoplyLogger.on) PanoplyLogger.logPanoplyObjectCreated(this);

		sp = SpherePrefs.getInstance();
		sp.registerAppInterface(commands, this);
		
		alarmFile = SpherePrefs.getProperty(ALARM_FILE_TAG, null);
		if (alarmFile==null) {
			System.out.println("No alarm file set, please set the tag "+ALARM_FILE_TAG);
		}
		alarmMaxReplay = SpherePrefs.getIntProperty(ALARM_MAX_REPLAY_TAG, -1);
		alarmPauseTime = SpherePrefs.getIntProperty(ALARM_PAUSE_TIME_TAG, 10);
	}

	public void queueEvent(Event event) { 
		logEventQueued(event);		// logging trace for analyzer
	}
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
        PanoplyAnalyzerEvent anaEvent = sendMyEvent (event);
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
        sendMyEvent(event, anaEvent);
        System.out.print("\r\nFinish scanning.Press ENTER to continue...");

        alarmLoop(alarmFile, alarmMaxReplay, alarmPauseTime);
        
	}
	
	protected void alarmLoop(String alarmurl, long maxreplay, long pausetime){
		long lastplay = 0;
		while (maxreplay!=0){
			if (System.currentTimeMillis()-lastplay>=pausetime*1000) {
				playAlarm(alarmurl);
				lastplay = System.currentTimeMillis();
				if (maxreplay>0) maxreplay--;
			}
			try {
				if (System.in.available()>0) break;
				Thread.sleep(100);
			} catch (Exception e) {
				return;
			}
		}
	}
	
	protected void playAlarm(String alarmurl){
		if (alarmurl!=null) {
			try {
				java.applet.AudioClip clip =
					java.applet.Applet.newAudioClip(new URL(alarmurl));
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
