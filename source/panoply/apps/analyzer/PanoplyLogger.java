/**
pdate * PanoplyLogger
 * Interface to log panoply events
 * 
 */

/*
 * How to use it
 * 		+ Basically issue command like
 * 		if (PanoplyLogger.on) 
 * 			PanoplyLogger.logPanoplyEvent(registryevent, uniqueSenderIDString, 
 * 													uniqueReceiverIDString, eventStatus)
 * 		eventstatus can be send/recv/... (const defined in AnalyzerEvent)
 * EXAMPLE:
 * 		+ You send an Event from Doorman() to SphereManager:
 * 			public Doorman(SphereManager spheremgr) {
				.....
				spheremgr.queueEvent(registryevent);
 * 				if (PanoplyLogger.on) 
 * 						PanoplyLogger.logPanoplyEvent(registryevent, this.toString(), 
 * 								spheremgr.toString(), AnalyzerEvent.EVENTSTATUS_SEND);
 * 				Here this = Doorman() = sender
 * 					spheremgr = receiver
 * 	
 * 		+ You receive an Event at Sphere Manager:
 * 			public queueEvent(registryevent) {
 * 				if (PanoplyLogger.on) 
 * 						PanoplyLogger.logPanoplyEvent(registryevent, null, this.toString(),
 * 							AnalyzerEvent.EVENTSTATUS_RECV);
 * 				here you may not know the sender so sender = null
 * 				spheremgr = this = receiver.
 * 			}
 * 		
 * 		+ An Event A occurs because event X triggered it:
 * 			if (PanoplyLogger.on) 
 * 						PanoplyLogger.logPanoplyEvent(eventA, sender, receiver, eventX);
 * 
 */

package panoply.apps.analyzer;
import java.util.*;


import analyzer.*;
import analyzer.event.*;
import analyzer.log.io.TraceLogger;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;
import panoply.event.EventType;


public class PanoplyLogger{
	static String ModuleName = "PanoplyTraceLogger";
	
	public static final boolean on = TraceLogger.on;
	
	static Vector<String> noLogAppEvent;	// app event that will not be logged
	static Vector<EventType> noLogSphereEvent;	// sphere event that will not be logged
	
    static {
		// auto initialized everything 
		if (on) runForPanoply();
    }
	
	/**
	 * Customized methods for a quick auto run of the logger for Panoply
	 * Note:
	 * 		No need synchronized since it will call other thread-safe methods
	 *
	 */
	static public void runForPanoply () {
		if (TraceLogger.isActive()) return;			// already running
		
		// is the Logging enable at all?
		String analyzerlogstat = SpherePrefs.getProperty("AnalyzerLogStatus", "OFF");
		if (analyzerlogstat.equalsIgnoreCase("OFF")) return;
		
		// do not log the "analyzer log collector app"
		noLogAppEvent = new Vector();
		noLogAppEvent.add(LogCollector.ANALYZER_LOG_COLLECTOR_EVENT);	
		noLogSphereEvent = new Vector();
		noLogSphereEvent.add(new EventType(EventType.ANALYZERLOGCOLLECT));
		
		TraceLogger.init ();					// init some variable
		readPrefsFromPanoply ();				// read all preferences from Panoply);
		TraceLogger.startLog();					// start the logger
	}
	
	/**
	 * Read all the preferences from Panoply for the Logger
	 *
	 */
	synchronized static public void readPrefsFromPanoply () {
		if (TraceLogger.isActive()) return;			// already running
		
		String blockmode = SpherePrefs.getProperty("AnalyzerLogMode");
		TraceLogger.setBlockMode(true);
		if (blockmode!=null) {
			if (blockmode.equalsIgnoreCase("BLOCK")) TraceLogger.setBlockMode(true);
			else if (blockmode.equalsIgnoreCase("NONBLOCK")) TraceLogger.setBlockMode(false);
		} 
	}

    /**
     * logPanoplyEvent
     * 
     * PanoplyEvent is logged into file immediately through this method
     * Thread safe
     * If you know the sender and/or receiver of this event, 
     * 		please use method logPanoplyEvent instead
     * 
     */
	/*
    static public void logPanoplyEvent(panoply.event.Event panoplyEvent, long eventstatus) {
    	logPanoplyEvent (panoplyEvent, null, null, eventstatus);
    }
    */
	
    /**
     * Log a PanoplyEvent to be forwarded - the sender is NOT the creator 
     *
     * @param panoplyEvent the event to be sent
     * @param sender the sender of this event (normally "this")
     * @param receiver the next hop receiver in the chain (normally the ???? in "????".queueEvent)
     * 
     *
     * Thread safe 
     * This action will be logged into file immediately
     */
    static public PanoplyAnalyzerEvent logPanoplyEventForwarding(
    		panoply.event.Event panoplyEvent,	// the event
    		AnalyzerObject forwarder,					// forwarder of this event 
    		AnalyzerObject receiver						// receiver (next hop/receiver in the chain)
    		) {
    	return logPanoplyEvent(panoplyEvent, null, forwarder, receiver, AnalyzerEvent.EVENTSTATUS_SENDING);
    }
    
    /**
     * Log "a panoply event is received"
     * Thread safe 
     *  
     * @param eventtype			type of the event
     * @param forwarder			forwarder of this event
     * @param receiver			receiver of this event
     * @param conditionEvent	the event that triggered panoplyEvent (null if not known)
     */
    static public void logPanoplyEventForwarding(
    		AnalyzerEventType eventtype,		// the event type
    		AnalyzerObject forwarder,					// forwarder of this event 
    		AnalyzerObject receiver,					// receiver (next hop/receiver in the chain)
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {
    	logPanoplyExtraEvent(eventtype,			// event type
    			null,							// unknown creator
    			forwarder,						// forwarder of this event
    			receiver,						// receiver of the event
    			AnalyzerEvent.EVENTSTATUS_SENDING,
    			conditionEvent					// the event that triggered panoplyEvent (null if not known)
    			);
    }
    

    /**
     * Log a PanoplyEvent to be sent - the sender IS the creator
     * 
     * @param panoplyEvent	the event to be sent
     * @param sender		the sender
     * @param receiver		the receiver
     */
    static public PanoplyAnalyzerEvent logPanoplyEventSending(
    		panoply.event.Event panoplyEvent,	// the event to be sent
    		AnalyzerObject sender,						// sender and creator (normally "this") 
    		AnalyzerObject receiver						// receiver (next hop/receiver in the chain)
    		) {
    	return logPanoplyEventSending(panoplyEvent, sender, receiver, null);
    }
    

    /**
     * Log a PanoplyEvent to be sent - the sender IS the creator
     * 
     * @param panoplyEvent	the event to be sent
     * @param sender		the sender
     * @param receiver		the receiver
     * @param conditionEvent the previous event that triggered this event
     */
    static public PanoplyAnalyzerEvent logPanoplyEventSending(
    		panoply.event.Event panoplyEvent,	// the event to be sent
    		AnalyzerObject sender,						// sender and creator (normally "this") 
    		AnalyzerObject receiver,					// receiver (next hop/receiver in the chain)
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {
    	return logPanoplyEventWithPreCondition(panoplyEvent, sender, sender, receiver, 
    			AnalyzerEvent.EVENTSTATUS_SENDING, conditionEvent);
    }
    

    /**
     * Log a PanoplyEvent to be sent - the sender IS the creator
     * 
     * @param eventtype		type of event to be sent
     * @param panoplyEvent	the event to be sent
     * @param sender		the sender
     * @param receiver		the receiver
     * @param conditionEvent the previous event that triggered this event
     */
    static public void logPanoplyEventSending(
    		AnalyzerEventType eventtype,	// the event to be sent
    		Object sender,			// sender and creator (normally "this") 
    		Object receiver,		// receiver (next hop/receiver in the chain)
    		AnalyzerObject conditionEvent	// the condition event that triggered panoplyEvent
    		) {
    	logPanoplyExtraEvent(eventtype,			// event type
    			sender,							// creator
    			sender,							// sender
    			receiver,						// receiver of the event
    			AnalyzerEvent.EVENTSTATUS_SENDING,
    			conditionEvent					// the event that triggered panoplyEvent (null if not known)
    			);
    }
	
    /**
     * Log "a panoply event is received"
     * Thread safe 
     * 
     * @param panoplyEvent:		event of panoply
     * @param receiver:			receiver of this event
     * @param conditionEvent:	the event that triggered panoplyEvent (null if not known)
     */
    static public void logPanoplyEventRecved(
    		panoply.event.Event panoplyEvent, 
    		AnalyzerObject receiver,
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {
    	logPanoplyEventWithPreCondition(panoplyEvent, null, null, receiver, 
    			AnalyzerEvent.EVENTSTATUS_RECVED, conditionEvent);
    }
	
    /**
     * Log "a panoply event is received"
     * Thread safe 
     * 
     * @param panoplyEvent:		event of panoply
     * @param sender:			sender of this event
     * @param receiver:			receiver of this event
     * @param conditionEvent:	the event that triggered panoplyEvent (null if not known)
     */
    static public void logPanoplyEventRecved(
    		panoply.event.Event panoplyEvent, 
    		AnalyzerObject sender,
    		AnalyzerObject receiver,
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {
    	logPanoplyEventWithPreCondition(panoplyEvent, null, sender, receiver, 
    			AnalyzerEvent.EVENTSTATUS_RECVED, conditionEvent);
    }
	
    /**
     * Log "an extra event is received"
     * Thread safe 
     * 
     * @param eventtype:		type of this extra event
     * @param receiver:			receiver of this event
     * @param conditionEvent:	the event that triggered panoplyEvent (null if not known)
     */
    static public PanoplyAnalyzerEvent logPanoplyEventRecved(
    		AnalyzerEventType eventtype, 
    		AnalyzerObject receiver,
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {
    	return logPanoplyEventRecved(eventtype, null, receiver, conditionEvent);
    }
	
    /**
     * Log "an extra event is received"
     * Thread safe 
     * 
     * @param eventtype:		type of this extra event
     * @param sender:			sender of this event
     * @param receiver:			receiver of this event
     * @param conditionEvent:	the event that triggered panoplyEvent (null if not known)
     */
    static public PanoplyAnalyzerEvent logPanoplyEventRecved(
    		AnalyzerEventType eventtype, 
    		AnalyzerObject sender,
    		AnalyzerObject receiver,
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {
    	return logPanoplyExtraEvent(eventtype,			// event type
    			null,							// unknown creator
    			sender,							// sender
    			receiver,						// receiver of the event
    			AnalyzerEvent.EVENTSTATUS_RECVED,
    			conditionEvent					// the event that triggered panoplyEvent (null if not known)
    			);
    }
	
    /*
    static public void logPanoplyEventProcess(panoply.event.Event panoplyEvent, 
    		Object sender, Object receiver) {
    	logPanoplyEvent (panoplyEvent, sender, receiver, AnalyzerEvent.EVENTSTATUS_PROCESS);
    }
    */
    /**
     * Log a PanoplyEvent (that is processing)
     * Thread safe 
     * This action will be logged into file immediately
     * 
     * @param panoplyEvent	the event processed
     * @param processor	the one processing this event (normally "this")
     */
    static public PanoplyAnalyzerEvent logPanoplyEventProcessing(panoply.event.Event panoplyEvent, 
    		AnalyzerObject processor) {
    	return logPanoplyEvent (panoplyEvent, null, null, processor, AnalyzerEvent.EVENTSTATUS_PROCESSING);
    }
    
    /**
     * Log "an extra event is processing"
     * Thread safe 
     * 
     * @param eventtype:		type of this extra event
     * @param processor:		who processing this event
     * @param conditionEvent:	the event that triggered panoplyEvent (null if not known)
     */
    static public PanoplyAnalyzerEvent logPanoplyEventProcessing(
    		AnalyzerEventType eventtype, 
    		AnalyzerObject processor,
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {

    	/*
		StackTraceElement ste[] = Thread.currentThread().getStackTrace();
		
		System.out.println(PanoplyLogger.class.getCanonicalName());
		
		//walk through the stack past any parts inside the Analyzer code

		for(int i = 0;i<ste.length;i++) {
			System.out.println("--- "+ste[i]);
		}
		*/
		
    	return logPanoplyExtraEvent(eventtype,			// event type
    			null,							// unknown creator
    			null,							// unknown sender
    			processor,						// receiver of the event
    			AnalyzerEvent.EVENTSTATUS_PROCESSING,
    			conditionEvent					// the event that triggered panoplyEvent (null if not known)
    			);
    }
    
    /**
     * Log "an extra event is processed"
     * Thread safe 
     * 
     * @param eventtype:		type of this extra event
     * @param processor:		who processing this event
     * @param conditionEvent:	the event that triggered panoplyEvent (null if not known)
     */
    static public PanoplyAnalyzerEvent logPanoplyEventProcessed(
    		AnalyzerEventType eventtype, 
    		AnalyzerObject processor,
    		AnalyzerObject conditionEvent		// the condition event that triggered panoplyEvent
    		) {		
    	return logPanoplyExtraEvent(eventtype,			// event type
    			null,							// unknown creator
    			null,							// unknown sender
    			processor,						// receiver of the event
    			AnalyzerEvent.EVENTSTATUS_PROCESSED,
    			conditionEvent					// the event that triggered panoplyEvent (null if not known)
    			);
    }
	

    /**
     * Log a Panoply event
     * 
     * @param panoplyEvent	the event to be logged
     * @param creator	who create this event
     * @param sender	the sender of this event (null if unknown)
     * @param receiver	the next hop receiver of this event (null if unknown)
     * @param eventstatus	status defined in AnalyzerEvent.EVENTSTATUS_????
     */
    static public PanoplyAnalyzerEvent logPanoplyEvent(panoply.event.Event panoplyEvent, 
    		AnalyzerObject creator, 
    		AnalyzerObject sender, 
    		AnalyzerObject receiver, long eventstatus) {
    	return logPanoplyEventWithPreCondition(panoplyEvent, creator, sender, receiver, eventstatus, (AnalyzerObject)null);
    }
	

    /**
     * An action is done on an event due to receipt of another event (condEvent)
     * Thread-safe
     * 
     * @param panoplyEvent the event to be logged
     * @param sender	the sender of the event
     * @param receiver	the next-hop receiver of the event
     * @param eventstatus	status defined in AnalyzerEvent.EVENTSTATUS_????
     * @param condEvent	the event condEvent that cause/trigger the panoplyEvent
     */
    static public PanoplyAnalyzerEvent logPanoplyEventWithPreCondition(panoply.event.Event panoplyEvent, 
    		AnalyzerObject creator, 
    		AnalyzerObject sender, 
    		AnalyzerObject receiver, 
    		long eventstatus, 
    		AnalyzerObject condEvent) {
    	if (!TraceLogger.isActive()) return null;
    	if (!isPanoplyEventLogAble(panoplyEvent)) return null;
    	
    	checkAndLogRelation(panoplyEvent);
    	PanoplyAnalyzerEvent e = new PanoplyAnalyzerEvent (panoplyEvent, creator, sender, receiver, eventstatus);
    	if (condEvent!= null){
        	checkAndLogRelation(condEvent);
    		e.addPreCondPanoplyEvent(condEvent);
    	}
    	TraceLogger.logEvent(e);
    	return e;
    }	

    /**
     * An action is done on an event due to receipt of another event (PRE_COND)
     * Thread-safe
     * 
     * @param panoplyEvent	the event to be logged
     * @param sender	the sender of the event
     * @param receiver	the receiver of the event
     * @param eventstatus	status defined in AnalyzerEvent.EVENTSTATUS_????
     * @param preCond[]:	array of preCond event that cause/trigger the panoplyEvent
     */
    static public void logPanoplyEventWithPreCondition(panoply.event.Event panoplyEvent, 
    		AnalyzerObject creator, 
    		AnalyzerObject sender, 
    		AnalyzerObject receiver, 
    		long eventstatus, 
    		panoply.event.Event[] preCond) {
    	if (!TraceLogger.isActive()) return;
    	if (!isPanoplyEventLogAble(panoplyEvent)) return;

    	checkAndLogRelation(panoplyEvent);
    	PanoplyAnalyzerEvent e = new PanoplyAnalyzerEvent (panoplyEvent, creator, sender, receiver, eventstatus);
    	for (int i=0; i<preCond.length; i++) {
    		if (preCond[i]!=null){
	    		e.addPreCondPanoplyEvent(preCond[i]);
	        	checkAndLogRelation(preCond[i]);
    		}
    	}
    	TraceLogger.logEvent(e);
    }
    
    /**
     * Log an extra event is done due to a receipt of another event (condEvent)
     * Thread-safe
     * 
     * @param panoplyEvent the event to be logged
     * @param sender	the sender of the event
     * @param receiver	the next-hop receiver of the event
     * @param eventstatus	status defined in AnalyzerEvent.EVENTSTATUS_????
     * @param condEvent	the event condEvent that cause/trigger this extra event
     * return the extra event logged
     * 
     */
    static public PanoplyAnalyzerEvent logPanoplyExtraEvent(
    		AnalyzerEventType eventtype, 
    		Object creator, 
    		Object sender, 
    		Object receiver, 
    		long eventstatus, 
    		AnalyzerObject condEvent) {
    	if (!TraceLogger.isActive()) return null;
    	
    	PanoplyAnalyzerEvent e = PanoplyAnalyzerEvent.generateExtraEvent(
    			eventtype, 	// type of event
    			null, 		// auto generated userDefinedID
    			DefaultAnalyzerObject.createAnalyzerObject(creator), 
    			DefaultAnalyzerObject.createAnalyzerObject(sender), 
    			DefaultAnalyzerObject.createAnalyzerObject(receiver), 
    			eventstatus);
    	if (condEvent != null) {
    		checkAndLogRelation(condEvent);
    		e.addPreCondPanoplyEvent(condEvent);
    	}
    	TraceLogger.logEvent(e);
    	return e;
    }
    
    /**
     * Log an extra event is done due to a receipt of another event (condEvent)
     * Thread-safe
     * 
     * @param panoplyEvent the event to be logged
     * @param sender	the sender of the event
     * @param receiver	the next-hop receiver of the event
     * @param eventstatus	status defined in AnalyzerEvent.EVENTSTATUS_????
     * @param condEvent	the event condEvent that cause/trigger this extra event
     * return the extra event logged
     * 
     */
    static public PanoplyAnalyzerEvent logPanoplySameEvent(
    		PanoplyAnalyzerEvent anaEvent, 
    		long eventstatus, 
    		AnalyzerObject condEvent) {
    	if (!TraceLogger.isActive()) return null;
    	    	
    	PanoplyAnalyzerEvent e = PanoplyAnalyzerEvent.generateExtraEvent(
    			anaEvent.getEventType(), 			// same event type
    			anaEvent.getUserDefinedEventID(), 	// same userDefinedID
    			anaEvent.getProducer(), 
    			anaEvent.getSender(), 
    			anaEvent.getReceiver(), 
    			eventstatus);
    	if (condEvent != null) {
    		checkAndLogRelation(condEvent);
    		e.addPreCondPanoplyEvent(condEvent);
    	}
    	TraceLogger.logEvent(e);
    	return e;
    }
    
    /**
     * Log "an Object is created", when the creator is unknown
     * @param createdObject		the created object (child) 
     * @return
     */
    static public PanoplyAnalyzerEvent logPanoplyObjectCreated(Object createdObject){
    	return logPanoplyObjectCreated(createdObject, null, null);
    }
    
    /**
     * Log "an Object is created"
     * @param createdObject		the child
     * @param creatorObject		the creator
     * @param conditionEvent	the event conditionEvent that cause/trigger this creation
     * @return
     */
    static public PanoplyAnalyzerEvent logPanoplyObjectCreated(Object createdObject, Object creatorObject,
    		AnalyzerObject conditionEvent){
    	if (!TraceLogger.isActive()) return null;
    	
    	PanoplyAnalyzerEvent e = PanoplyAnalyzerEvent.generateObjectCreatedEvent(
    			DefaultAnalyzerObject.createAnalyzerObject(creatorObject), 
    			DefaultAnalyzerObject.createAnalyzerObject(createdObject)
    			);
    	if (conditionEvent!=null) {
    		checkAndLogRelation(conditionEvent);
    		e.addPreCondPanoplyEvent(conditionEvent);
    	}
    	TraceLogger.logEvent(e);    	
    	return e;
    }
    
    protected static boolean isPanoplyEventLogAble (panoply.event.Event panoplyEvent) {
    	if ((panoplyEvent==null) || (noLogAppEvent==null)
    			|| (noLogAppEvent.size()==0)) return true;
    	
    	if (panoplyEvent.getTypeVal()==EventType.APPLICATION) {
	    	for (int i=0; i<noLogAppEvent.size(); i++) {
	    		String utype = noLogAppEvent.get(i);
	    		if (utype==null) continue;
	    		if (utype.equals(panoplyEvent.getUserType())) return false;
	    	}
	    	return true;
    	} else {
    		for (int i=0; i<noLogSphereEvent.size(); i++) {
    			if (panoplyEvent.getTypeVal()==noLogSphereEvent.elementAt(i).val) return false;
    		}
    	}
    	return true;
    }
    
    protected static void checkAndLogRelation(AnalyzerObject panoplyEvent){ 
		if (panoplyEvent instanceof panoply.event.Event){			
	    	String eventvmid = getVMID((panoply.event.Event) panoplyEvent);
	    	if (eventvmid==null) {
	    		if (Debug.on) Debug.print(ModuleName, Debug.WARNING, "Panoply event unique ID doesn't contain VMID "+panoplyEvent);
	    	} else TraceLogger.checkAndLogRelation(eventvmid);
		}
    }
    
    public static String getVMID(panoply.event.Event panoplyEvent) {
    	if (panoplyEvent!=null) {
    		String id = panoplyEvent.getAnalyzerObjectID();
    		if (id==null) return null;
    		int i = id.lastIndexOf(':');
    		if (i<0) return null;
    		return id.substring(0, i);
    	} else return null;
    }
}
