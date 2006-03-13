package panoply.location;

import java.util.StringTokenizer;

import panoply.apps.*;
import panoply.utils.debug.*;
import panoply.event.*;
import panoply.sphere.*;



public class SemanticLocationScannerApp extends SphereApp {
    String[] commands = {"beginScan", "endScan", "beginAntiScan", 
			 "pauseScan", "resumeScan", "abortScan",
			 "beginTag", "endTag", "processTraces", "playTrace"};

    SpherePrefs sp;

    public SemanticLocationScannerApp(String args[]) {
	super(args);

	initialize(this);

	sp = SpherePrefs.getInstance();
        sp.registerAppInterface(commands, this);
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
	Event e = new Event(new EventType(EventType.APPLICATION),"SLSControl");
	e.setAttachment(s);
	localsphere.deliverEvent(e);
	localsphere.flushEvents();
    }
}
