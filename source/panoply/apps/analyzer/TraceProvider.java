package panoply.apps.analyzer;

import java.util.concurrent.PriorityBlockingQueue;

import panoply.event.*;

import panoply.event.RegistryEvent;
import panoply.sphere.*;
import panoply.utils.debug.*;

public class TraceProvider extends SphereApp implements Runnable{
	static String ModuleName = "TraceCollector";
	
	String logDirName;
	PriorityBlockingQueue queue;	// event queue

	/**
	 * @param args
	 */
	public TraceProvider() {
		super();
        initialize(this);
        setSphereApp(this);
        setAppName(ModuleName);
        queue = new PriorityBlockingQueue();
        logDirName = SpherePrefs.getProperty(TraceCollector.DEFAULT_LOG_DIR_STRING_TAG,
                  TraceCollector.DEFAULT_LOG_DIR);
		
        EventMatcher ed = EventMatcher.createEventMatcher(null, 
        		new String[] {
        TraceCollector.ANALYZER_LOG_EVENT
        });            
        sendMyEvent (new RegistryEvent(ed)); 
	}
	
	public static void main(String args[]) {
		TraceProvider traceProvider = new TraceProvider ();
		Thread t = new Thread(traceProvider);
		t.start();
		
	}
	
    public int [] getEventInterest() { 
        return new int[] {EventType.APPLICATION};
    }
    
    public String[] getUserInterest() { 
        return new String[] {
        	TraceCollector.ANALYZER_LOG_EVENT
        };        
    }
	
	public void run() {
		while(true) {
			synchronized(queue) {
				Event event = (Event) queue.poll();
				if(event == null) {
					try {
						queue.wait();
					} catch(InterruptedException ie) {}
				} else {
					if(event.getTypeVal() == EventType.APPLICATION) {
						if(TraceCollector.ANALYZER_LOG_EVENT.equals(event.getUserType())) {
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
	
	/**
	 * Handle AnalyzerLogEvent
	 * @param event MUST be an ANALYZER_LOG_EVENT
	 */
	protected void handleAnalyzerLogEvent(Event event) {
		switch (event.getSubTypeVal()){
		case EventSubType.DISCOVERY: 
			System.out.print("Receiving a discovery");
			break;
		}
	}
}
