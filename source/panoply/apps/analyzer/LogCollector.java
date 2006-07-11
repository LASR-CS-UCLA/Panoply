package panoply.apps.analyzer;

import java.util.concurrent.LinkedBlockingQueue;

import panoply.event.*;

import panoply.event.RegistryEvent;
import panoply.iface.Interface;
import panoply.sphere.*;

public class LogCollector extends SphereApp implements Runnable{
	static String ModuleName = "TraceCollector";

    String []commands = {"open", "close"};
    
	public final static String ANALYZER_LOG_COLLECTOR_EVENT = "analyzer-log-collector";
	public final static String COLLECTED_LOG_DIR_STRING_TAG = "CollectedLogDir";
	public final static String ANALYZER_LOG_COLLECTOR_ADDRESS_TAG = "AnalyzerLogCollectorAddress";
	public final static String DEFAULT_COLLECTED_LOG_DIR = "Log";
	public static long COLLECTOR_BEACON_TIMEOUT = 10000;
	protected long lastCollectorBeacon;
	
	String collectedLogDirName;
	LinkedBlockingQueue queue;	// event queue
	
	/**
	 * @param args
	 */
	public LogCollector() {
		super();
        initialize(this);
        setSphereApp(this);
        setAppName(ModuleName);
        lastCollectorBeacon = 0;
        queue = new LinkedBlockingQueue();
        collectedLogDirName = SpherePrefs.getProperty(COLLECTED_LOG_DIR_STRING_TAG,
                  DEFAULT_COLLECTED_LOG_DIR);
		
        EventMatcher ed = EventMatcher.createEventMatcher(null, 
        		new String[] {
        		ANALYZER_LOG_COLLECTOR_EVENT
        });            
        sendMyEvent (new RegistryEvent(ed)); 
        SpherePrefs.getInstance().registerAppInterface(commands, this);
	}
	
	public static void main(String args[]) {
		LogCollector traceCollector = new LogCollector ();
		Thread t = new Thread(traceCollector);
		t.start();

        Interface.createAndStart();
	}
	
    public int [] getEventInterest() { 
        return new int[] {EventType.APPLICATION};
    }
    
    public String[] getUserInterest() { 
        return new String[] {
        		ANALYZER_LOG_COLLECTOR_EVENT
        };        
    }
	
	public void run() {
		while(true) {
			if (System.currentTimeMillis() - lastCollectorBeacon > LogCollector.COLLECTOR_BEACON_TIMEOUT)
				sendDiscoveryEvent ();
			
			synchronized(queue) {
				Event event = (Event) queue.poll();
				if(event == null) {
					try {
						queue.wait(1000);
					} catch(InterruptedException ie) {}
				} else {
					if(event.getTypeVal() == EventType.APPLICATION) {
						if(ANALYZER_LOG_COLLECTOR_EVENT.equals(event.getUserType())) {
							handleAnalyzerLogEvent (event);
						}
					}	// if event type = app
				}	// else
			}	// sync
		}	// infinite loop
	}	// run

	@Override
	public void queueEvent(Event event) {
		super.queueEvent(event);	// logging trace
		synchronized(queue) {
			queue.offer(event);
			queue.notifyAll();
		}
	}
	
	protected void sendDiscoveryEvent () {
		Event e = new Event();
		e.setType(EventType.APPLICATION);
		e.setUserType(ANALYZER_LOG_COLLECTOR_EVENT);
		e.setSubType(EventSubType.ADVERTISING);
		sendMyEvent(e);
		lastCollectorBeacon = System.currentTimeMillis();
	}
	
	/**
	 * @param event is a AnalyzerLogEvent
	 */
	protected void handleAnalyzerLogEvent(Event event) {
		if (event.getSubTypeVal()==EventSubType.REGISTER) {
			System.out.println ("Receiving register from sphere "+event.getAttachment());
		}
	}
}
