package panoply.apps.analyzer;

import java.util.concurrent.LinkedBlockingQueue;
import analyzer.trace.PanoplyTraceLogger;
import panoply.event.Event;
import panoply.event.EventMatcher;
import panoply.event.EventReceiver;
import panoply.event.EventSubType;
import panoply.event.EventType;
import panoply.event.JoinEvent;
import panoply.event.RegistryEvent;
import panoply.iface.Interface;
import panoply.network.Network;
import panoply.sphere.SphereManager;
import panoply.sphere.SpherePrefs;
import panoply.sphere.SphereApp;
import panoply.utils.debug.Debug;

public class LogProvider extends SphereApp implements Runnable {
	public final static String ModuleName = "LogProvider";
	public final static String ANALYZER_LOG_PROVIDER_TAG = "AnalyzerLogProvider";
	public static String DEFAULT_LOG_COLLECTER_ADDRESS = "131.179.192.115:1066";
	public String logCollectorAddress;
	
	LinkedBlockingQueue eventQueue;


	public void init() {
		eventQueue = new LinkedBlockingQueue();
	}

	public LogProvider() {
		super();
		if (Debug.on)
			Debug.println(ModuleName, Debug.DETAIL, "in Constructor");
        initialize(this);
        setSphereApp(this);
        setAppName(ModuleName);
		init();
		logCollectorAddress = SpherePrefs.getProperty(LogCollector.ANALYZER_LOG_COLLECTOR_ADDRESS_TAG,
				DEFAULT_LOG_COLLECTER_ADDRESS);
		if (logCollectorAddress!=null) {
			// sendMyEvent(new JoinEvent(new Network(logCollectorAddress)));
		} else {
			if (Debug.on)
				Debug.println(ModuleName, Debug.WARNING, "Log Collector Address is null");
		}

		
        EventMatcher ed = EventMatcher.createEventMatcher(null, 
        		new String[] {
        			LogCollector.ANALYZER_LOG_COLLECTOR_EVENT
        });            
        sendMyEvent (new RegistryEvent(ed)); 
		Thread t = new Thread(this, ModuleName);
		t.start();
	}
	
	public static void main(String args[]) {
		LogProvider logProvider = new LogProvider ();

        // Interface.createAndStart();
	}
	
	public int[] getEventInterest() {
		return new int[] {EventType.ANALYZERLOGCOLLECT};
	}

	public String[] getUserInterest() {
		return null;
	}

	public void queueEvent(Event event) {
		super.queueEvent(event);
		synchronized (eventQueue) {
			eventQueue.offer(event);
			eventQueue.notifyAll();
		} //sync
	}

	public void run() {
		while(true) {
			synchronized(eventQueue) {
				Event evt = (Event) eventQueue.poll();
				if(evt == null) {
					try {
						eventQueue.wait();
					} catch(InterruptedException ie) {}
				} else {
					if(evt.getTypeVal() == EventType.APPLICATION) handleApplicationEvent (evt);
				}	// else
			}	// sync		
		}	// while
	}
	
	protected void handleApplicationEvent(Event event){
		System.out.println(event);
		if (LogCollector.ANALYZER_LOG_COLLECTOR_EVENT.equals(event.getUserType())) {
			if (event.getSubTypeVal()==EventSubType.ADVERTISING) {
				// receiving advertising from collector
				sendRegisterEvent();
			}
		}
	}
		
	/**
	 * Send register event to the collector
	 */
	protected void sendRegisterEvent(){
		Event e = new Event();
		e.setType(EventType.APPLICATION);
		e.setUserType(LogCollector.ANALYZER_LOG_COLLECTOR_EVENT);
		e.setSubType(EventSubType.REGISTER);
		e.setAttachment(PanoplyTraceLogger.vmIDStr + " " + PanoplyTraceLogger.getLogDir());
		sendMyEvent(e);
	}
}
