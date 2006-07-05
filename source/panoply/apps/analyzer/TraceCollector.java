package panoply.apps.analyzer;

import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.*;

import panoply.event.RegistryEvent;
import panoply.iface.Interface;
import panoply.sphere.*;

public class TraceCollector extends SphereApp implements Runnable{
	static String ModuleName = "TraceCollector";

    String []commands = {"open", "close"};
    
	public final static String ANALYZER_LOG_EVENT = "analyzer-log-event";
	public final static String COLLECTED_LOG_DIR_STRING_TAG = "CollectedLogDir";
	public final static String DEFAULT_COLLECTED_LOG_DIR = "Log";
	
	String collectedLogDirName;
	PriorityBlockingQueue queue;	// event queue
	
	/**
	 * @param args
	 */
	public TraceCollector() {
		super();
        initialize(this);
        setSphereApp(this);
        setAppName(ModuleName);
        queue = new PriorityBlockingQueue();
        collectedLogDirName = SpherePrefs.getProperty(COLLECTED_LOG_DIR_STRING_TAG,
                  DEFAULT_COLLECTED_LOG_DIR);
		
        EventMatcher ed = EventMatcher.createEventMatcher(null, 
        		new String[] {
        ANALYZER_LOG_EVENT
        });            
        sendMyEvent (new RegistryEvent(ed)); 
        SpherePrefs.getInstance().registerAppInterface(commands, this);
	}
	
	public static void main(String args[]) {
		TraceCollector traceCollector = new TraceCollector ();
		Thread t = new Thread(traceCollector);
		t.start();

        Interface.createAndStart();
	}
	
    public int [] getEventInterest() { 
        return new int[] {EventType.APPLICATION};
    }
    
    public String[] getUserInterest() { 
        return new String[] {
        	ANALYZER_LOG_EVENT
        };        
    }
	
	public void run() {
		while(true) {
			sendDiscoveryEvent ();
			
			synchronized(queue) {
				Event event = (Event) queue.poll();
				if(event == null) {
					try {
						queue.wait();
					} catch(InterruptedException ie) {}
				} else {
					if(event.getTypeVal() == EventType.APPLICATION) {
						if(ANALYZER_LOG_EVENT.equals(event.getUserType())) {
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
		e.setType(EventType.ANALYZERLOGCOLLECT);
		e.setSubType(EventSubType.DISCOVERY);
		sendMyEvent(e);
	}
	
	protected void handleAnalyzerLogEvent(Event event) {
		System.out.println("RECV");
	}
}
