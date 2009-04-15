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
package panoply.apps.analyzer.log;

import java.util.*;
import analyzer.event.*;
import analyzer.log.AnalyzerEventParameter;
import analyzer.log.io.TraceLogger;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectState;
import analyzer.object.DefaultStatelessAnalyzerObject;
import analyzer.utils.AttributeList;
import panoply.sphere.SpherePrefs;
import panoply.utils.debug.Debug;
import panoply.apps.analyzer.event.PanoplyAnalyzerEventTypes;
import panoply.apps.analyzer.event.PanoplyHelper;

public class PanoplyLogger {
	static String ModuleName = "PanoplyTraceLogger";
	public static final boolean on = TraceLogger.on;
	// static Vector<String> noLogAppEvent; // app event that will not be logged
	// static Vector<EventType> noLogSphereEvent; // sphere event that will not be
												// logged
	static {
		// auto initialized everything
		if (on)
			runForPanoply();
	}

	/**
	 * Customized methods for a quick auto run of the logger for Panoply Note:
	 * No need synchronized since it will call other thread-safe methods
	 * 
	 */
	static public void runForPanoply() {
		if (TraceLogger.isActive())
			return; // already running
		// is the Logging enable at all?
		String analyzerlogstat = SpherePrefs.getProperty(PanoplyPreferenceTag.ANALYZER_LOG_STATUS,
				"OFF");
		if (analyzerlogstat.equalsIgnoreCase("OFF"))
			return;
		
		// do not log the "analyzer log collector app"
		// noLogAppEvent = new Vector();
		// noLogAppEvent.add(LogCollector.ANALYZER_LOG_COLLECTOR_EVENT);
		// noLogSphereEvent = new Vector();
		// noLogSphereEvent.add(new EventType(EventType.ANALYZERLOGCOLLECT));
		
		TraceLogger.init(); // init some variable
		readPrefsFromPanoply(); // read all preferences from Panoply);
		TraceLogger.startLog(); // start the logger
	}

	/**
	 * Read all the preferences from Panoply for the Logger
	 * 
	 */
	synchronized static public void readPrefsFromPanoply() {
		if (TraceLogger.isActive())
			return; // already running
		String blockmode = SpherePrefs.getProperty(PanoplyPreferenceTag.ANALYZER_BLOCK_MODE, "BLOCK");
		if (blockmode.equalsIgnoreCase("BLOCK")){
			TraceLogger.setBlockMode(true);
		} else if (blockmode.equalsIgnoreCase("NONBLOCK")){
			TraceLogger.setBlockMode(false);
		} else {
			TraceLogger.setBlockMode(true);
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING,
						"Preference file contains unknown option " 
						+ blockmode + " for " 
						+ PanoplyPreferenceTag.ANALYZER_BLOCK_MODE
						+ " . So using BLOCK option default");
		}
		
		String tracefiletag = SpherePrefs.getProperty(PanoplyPreferenceTag.ANALYZER_TRACE_FILE_TAG);
		if (tracefiletag!=null) {
			TraceLogger.addHeaderExtraTags(TraceLogger.EVENT_DETAIL_LOG_FILE_IDX,
					new AttributeList(PanoplyPreferenceTag.ANALYZER_TRACE_FILE_TAG,
							tracefiletag));
		}
		
		if (SpherePrefs.getProperty(PanoplyPreferenceTag.ANALYZER_LOG_STACK_TRACE, "OFF").equalsIgnoreCase("ON")){
			TraceLogger.setLogStackTraceStatus(true);
		} else {
			TraceLogger.setLogStackTraceStatus(false);
			if (Debug.on)
				Debug.print(ModuleName, Debug.INFO,
						"Turn off logging stack trace by default");
		}
	}
    
    /**
     * syncronized
     * 
     * @return the last panoply analyzer event is logged (created) by the same calling thread)
     * 
     */
    public static AnalyzerEvent getLastAnalyzerEventLoggedByThread(){
    	return TraceLogger.getLastAnalyzerEventLoggedByThread();
    }

	/**
	 * Log a PanoplyEvent to be forwarded - the sender is NOT the creator Thread
	 * safe
	 * 
	 * @param analyzerEventInterface
	 *            the event to be forwarded
	 * @param forwarder
	 *            forwarder of this event
	 * @param receiver
	 *            receiver of this event
	 * 
	 */
    /*
	static public PanoplyAnalyzerEvent logPanoplyEventForwarding(
			AnalyzerEventInterface analyzerEventInterface, // the event to be
															// forwarded
			Object forwarder, // forwarder of this event
			Object receiver // receiver (next hop/receiver in the chain)
	) {
		return logPanoplyEventForwarding(analyzerEventInterface, forwarder,
				receiver, null);
	}
	*/
    
	static public AnalyzerEvent logPanoplyEventForwarding(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, // the event to be
															// forwarded
			Object forwarder, // forwarder of this event
			Object receiver, // receiver (next hop/receiver in the chain)
			AnalyzerObject conditionEvent, // the condition event that triggered panoplyEvent
			AnalyzerEventParameter param
	) {
		return logPanoplyEvent(
				protocolID,
				analyzerEventInterface, // the event to be forwarded
				null, 					// unknown creator
				forwarder, 				// forwarder of this event
				receiver, 				// receiver of the event
				AnalyzerEvent.EVENTSTATUS_SENDING, 
				conditionEvent,
				param					// param
		);
	}

	/**
	 * Log "a panoply event is received" Thread safe
	 * 
	 * @param analyzerEventInterface
	 *            the event to be forwarded
	 * @param forwarder
	 *            forwarder of this event
	 * @param receiver
	 *            receiver of this event
	 * @param conditionEvent
	 *            the event that triggered panoplyEvent (null if not known)
	 */
	static public AnalyzerEvent logPanoplyEventForwarding(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, // the event to be
															// forwarded
			Object forwarder, // forwarder of this event
			Object receiver, // receiver (next hop/receiver in the chain)
			AnalyzerObject conditionEvent // the condition event that
											// triggered panoplyEvent
	) {
		return logPanoplyEvent(
				protocolID,
				analyzerEventInterface, // the event to be forwarded
				null, 					// unknown creator
				forwarder, 				// forwarder of this event
				receiver, 				// receiver of the event
				AnalyzerEvent.EVENTSTATUS_SENDING, 
				conditionEvent,
				null					// no param
		);
	}

	/**
	 * Log a PanoplyEvent to be sent - the sender IS the creator
	 * 
	 * @param analyzerEventInterface
	 *            the event to be sent
	 * @param sender
	 *            the sender
	 * @param receiver
	 *            the receiver
	 */
	static public AnalyzerEvent logPanoplyEventSending(
			AnalyzerEventInterface analyzerEventInterface, // the event to be
															// sent
			Object sender, // sender and creator (normally "this")
			Object receiver // receiver (next hop/receiver in the chain)
	) {
		return logPanoplyEventSending(analyzerEventInterface, sender, receiver,
				null);
	}
	
	/**
	 * @param protocolID
	 * @param analyzerEventInterface
	 * @param sender
	 * @param receiver
	 * @return
	 */
	static public AnalyzerEvent logPanoplyEventSending(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, // the event to be
															// sent
			Object sender, // sender and creator (normally "this")
			Object receiver // receiver (next hop/receiver in the chain)
	) {
		return logPanoplyEvent(
				protocolID,						// protocolID,
				analyzerEventInterface, 		// event interface
				sender, 						// creator
				sender, 						// sender
				receiver, 						// receiver of the event
				AnalyzerEvent.EVENTSTATUS_SENDING, 
				(AnalyzerObject) null,			// condition
				null							// no param
		);
	}

	/**
	 * Log a PanoplyEvent to be sent - the sender IS the creator
	 * 
	 * @param analyzerEventInterface
	 *            the event to be sent
	 * @param sender
	 *            the sender/creator
	 * @param receiver
	 *            the receiver
	 * @param conditionEvent
	 *            the previous event that triggered this analyzerEventInterface
	 *            event
	 */
	static public AnalyzerEvent logPanoplyEventSending(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, // the event to be
															// sent
			Object sender, // sender and creator (normally "this")
			Object receiver, // receiver (next hop/receiver in the chain)
			AnalyzerObject conditionEvent, // the condition event that triggered panoplyEvent
			AnalyzerEventParameter extraParameter			
	) {
		return logPanoplyEvent(
				protocolID,		// protocolID,
				analyzerEventInterface, // event interface
				sender, 		// creator
				sender, 		// sender
				receiver, 		// receiver of the event
				AnalyzerEvent.EVENTSTATUS_SENDING, 
				conditionEvent,
				extraParameter	// param
		);
	}
	static public AnalyzerEvent logPanoplyEventSending(
			AnalyzerEventInterface analyzerEventInterface, // the event to be
															// sent
			Object sender, // sender and creator (normally "this")
			Object receiver, // receiver (next hop/receiver in the chain)
			AnalyzerObject conditionEvent // the condition event that
											// triggered panoplyEvent
	) {
		return logPanoplyEvent(
				null,		// protocolID,
				analyzerEventInterface, // event interface
				sender, 	// creator
				sender, 	// sender
				receiver, 	// receiver of the event
				AnalyzerEvent.EVENTSTATUS_SENDING, 
				conditionEvent,
				null
		);
	}

	/**
	 * Log "an event is received" Thread safe
	 * 
	 * @param analyzerEventInterface
	 *            the event to be received
	 * @param receiver:
	 *            receiver of this event
	 */
	/*
	static public PanoplyAnalyzerEvent logPanoplyEventRecved(
			AnalyzerEventInterface analyzerEventInterface, Object receiver) {
		return logPanoplyEventRecved(analyzerEventInterface, null, receiver,
				null);
	}
	*/

	/**
	 * Log "an event is received" Thread safe
	 * 
	 * @param analyzerEventInterface
	 *            the event to be received
	 * @param sender:
	 *            sender of this event
	 * @param receiver:
	 *            receiver of this event
	 * @param conditionEvent:
	 *            the event that triggered analyzerEventInterface (null if not
	 *            known)
	 */
	static public AnalyzerEvent logPanoplyEventRecved(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, 
			Object sender,
			Object receiver, 
			AnalyzerObject conditionEvent // the condition event that triggered analyzerEventInterface
	) {
		return logPanoplyEvent(
				protocolID,
				analyzerEventInterface, // event to be received
				null, 					// unknown creator
				sender, 				// sender
				receiver, 				// receiver of the event
				AnalyzerEvent.EVENTSTATUS_RECVED, 
				conditionEvent,			// condition
				null					// no param
		);
	}
	

	/**
	 * @param protocolID
	 * @param analyzerEventInterface
	 * @param sender
	 * @param receiver
	 * @param conditionEvent
	 * @param extraParameter
	 * @return
	 */
	static public AnalyzerEvent logPanoplyEventRecved(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, 
			Object sender,
			Object receiver, 
			AnalyzerObject conditionEvent, // the condition event that triggered analyzerEventInterface
			AnalyzerEventParameter extraParameter
	) {
		return logPanoplyEvent(
				protocolID,
				analyzerEventInterface, // event to be received
				null, 					// unknown creator
				sender, 				// sender
				receiver, 				// receiver of the event
				AnalyzerEvent.EVENTSTATUS_RECVED, 
				conditionEvent,			// condition
				extraParameter			// no param
		);
	}

	/**
	 * Log "an event is received" Thread safe
	 * 
	 * @param analyzerEventInterface
	 *            the event to be received
	 * @param sender:
	 *            sender of this event
	 * @param receiver:
	 *            receiver of this event
	 * @param conditionEventList:
	 *            the events that triggered analyzerEventInterface (null if not
	 *            known)
	 * @param extraParameter:		parameters
	 */
	static public AnalyzerEvent logPanoplyEventRecvedMultipleConditions(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, 
			Object sender,
			Object receiver, 
			Vector<AnalyzerObject> conditionEventList, 
			AnalyzerEventParameter extraParameter
	) {
		return logPanoplyEvent(
				protocolID,
				analyzerEventInterface, 	// event to be received
				null, 						// unknown creator
				sender, 					// sender
				receiver, 					// receiver of the event
				AnalyzerEvent.EVENTSTATUS_RECVED, 
				conditionEventList, 		// the events that triggered
				extraParameter
		);
	}

	/**
	 * Log a PanoplyEvent (processing) 
	 * Thread safe 
	 * 
	 * @param analyzerEventInterface:		the event to be processing
	 * @param processor:					who processing this event (normally "this")
	 * @return:								PanoplyAnalyzerEvent logged
	 * 
	 */
	static public AnalyzerEvent logPanoplyEventProcessing(
			AnalyzerEventInterface analyzerEventInterface, 
			Object processor){
		return logPanoplyEventProcessing(
				null,
				analyzerEventInterface,	// event interface 
				null,					// no sender
				processor, 				// processor
				null,					// no condition event
				null					// no param
				);
	}

	/**
	 * Log a PanoplyEvent (processing) 
	 * Thread safe 
	 * 
	 * @param protocolID:					ID of the protocol
	 * @param analyzerEventInterface:		the event to be processing
	 * @param processor:					who processing this event (normally "this")
	 * @return:								PanoplyAnalyzerEvent logged
	 * 
	 */
	static public AnalyzerEvent logPanoplyEventProcessing(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, 
			Object processor){
		return logPanoplyEventProcessing(
				protocolID,
				analyzerEventInterface,	// event interface 
				null,					// no sender
				processor, 				// processor
				null,					// no condition event
				null					// no param
				);
	}

	/**
	 * Log a PanoplyEvent (processing) 
	 * Thread safe 
	 * 
	 * @param analyzerEventInterface:		the event to be processing
	 * @param processor:					who processing this event (normally "this")
	 * @param conditionEvent:				the condition event that triggered analyzerEventInterface
	 * @return:								PanoplyAnalyzerEvent logged
	 * 
	 */
	/*
	static public PanoplyAnalyzerEvent logPanoplyEventProcessing(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, 
			Object processor,
			AnalyzerObject conditionEvent){
		return logPanoplyEvent(
				protocolID,
				analyzerEventInterface, 				// event interface
				null, 									// unknown creator
				null,	 								// sender
				processor, 								// processor is assigned to receiver field
				AnalyzerEvent.EVENTSTATUS_PROCESSING, 
				conditionEvent 							// the condition
			);
	}null
	*/

	/**
	 * Log a PanoplyEvent (processing) 
	 * Thread safe 
	 * 
	 * @param protocolID:					ID of the protocol
	 * @param analyzerEventInterface:		the event to be processing
	 * @param sender:						who sent this event
	 * @param processor:					who processing this event (normally "this")
	 * @param conditionEvent:				the condition event that triggered analyzerEventInterface
	 * @param extraParameter:				additional parameters
	 * @return:								PanoplyAnalyzerEvent logged
	 * 
	 */
	static public AnalyzerEvent logPanoplyEventProcessing(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, 
			Object sender,
			Object processor, 
			AnalyzerObject conditionEvent,
			AnalyzerEventParameter extraParameter){
		return logPanoplyEvent(
				protocolID,
				analyzerEventInterface, 				// event interface
				null, 									// unknown creator
				sender, 								// sender
				processor, 								// processor is assigned to receiver field
				AnalyzerEvent.EVENTSTATUS_PROCESSING, 
				conditionEvent,							// the condition
				extraParameter							// param
			);
	}

	/**
	 * Log "an event is processed" Thread safe
	 * 
	 * @param analyzerEventInterface
	 *            the event to be logged
	 * @param processor:
	 *            who processing this event
	 */
	static public AnalyzerEvent logPanoplyEventProcessed(
			AnalyzerEventInterface analyzerEventInterface, Object processor) {
		return logPanoplyEventProcessed(
				null,						// no protocol id
				analyzerEventInterface, 	// event interface
				null, 						// unknown sender
				processor, 					// receiver of the event
				null, 						// unknown condition event
				null						// no param
		);
	}

	/**
	 * Log "an event is processed" Thread safe
	 * 
	 * @param protocolID:					ID of the protocol
	 * @param analyzerEventInterface:		the event to be logged
	 * @param sender:						who sent this event
	 * @param processor:		            who processing this event
	 * @param conditionEvent:	            the event that triggered analyzerEventInterface 
	 * 										(null if not known)
	 * @param extraParameter:				additional parameters
	 */
	static public AnalyzerEvent logPanoplyEventProcessed(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, Object sender,
			Object processor, 
			AnalyzerObject conditionEvent,
			AnalyzerEventParameter extraParameter
			) {
		return logPanoplyEvent(
				protocolID,	// protocolID
				analyzerEventInterface, // event interface
				null, 	// unknown creator
				sender, // sender
				processor, // receiver of the event
				AnalyzerEvent.EVENTSTATUS_PROCESSED, 
				conditionEvent,
				extraParameter
		);
	}

	/**
	 * Log a PanoplyEvent (polled from the queue)
	 * Thread safe 
	 * 
	 * @param analyzerEventInterface:		the polled event
	 * @param poller:						who polling this event (normally "this")
	 * @return:								PanoplyAnalyzerEvent logged
	 * 
	 */
	static public AnalyzerEvent logPanoplyEventPolled(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, 
			Object poller) {
		return logPanoplyEvent(
				protocolID,				// protocolID
				analyzerEventInterface,	// event interface
				null, 					// unknown creator
				null, 					// unknown sender
				poller, 				// poller is assigned to receiver field
				AnalyzerEvent.EVENTSTATUS_POLLED,
				(AnalyzerObject) null,	// condition
				null					// param
				);
	}

	/**
	 * Log a PanoplyEvent (polled from the queue)
	 * Thread safe 
	 * 
	 * @param analyzerEventInterface:		the polled event
	 * @param poller:						who polling this event (normally "this")
	 * @return:								PanoplyAnalyzerEvent logged
	 * 
	 */
	static public AnalyzerEvent logPanoplyEventPolled(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, 
			Object poller,
			AnalyzerEventParameter parameter) {
		return logPanoplyEvent(
				protocolID,				// protocolID
				analyzerEventInterface,	// event interface
				null, 					// unknown creator
				null, 					// unknown sender
				poller, 				// poller is assigned to receiver field
				AnalyzerEvent.EVENTSTATUS_POLLED,
				(AnalyzerObject) null,	// condition
				parameter				// param
				);
	}

	/**
	 * Log "an event is processed" Thread safe
	 * 
	 * @param analyzerEventInterface
	 *            the event to be logged
	 * @param processor:
	 *            who processing this event
	 * @param conditionEvent:
	 *            the event that triggered analyzerEventInterface (null if not
	 *            known)
	 */
	static public AnalyzerEvent logPanoplyEventIgnored(
			String protocolID, 
			AnalyzerEventInterface analyzerEventInterface, Object receiver) {
		return logPanoplyEvent(
				protocolID,
				analyzerEventInterface, // event interface
				null, 					// unknown creator
				null, 					// unknown sender
				receiver, 				// receiver of the event
				AnalyzerEvent.EVENTSTATUS_IGNORE, 
				(AnalyzerObject) null, 	// unknown condition event
				null					// no param
		);
	}

	/**
	 * Log a Panoply event
	 * 
	 * @param analyzerEventInterface
	 *            the event to be logged
	 * @param creator
	 *            who create this event
	 * @param sender
	 *            the sender of this event (null if unknown)
	 * @param receiver
	 *            the next hop receiver of this event (null if unknown)
	 * @param eventstatus
	 *            status defined in AnalyzerEvent.EVENTSTATUS_????
	 */
	/*
	static public PanoplyAnalyzerEvent logPanoplyEvent(
			AnalyzerEventInterface analyzerEventInterface, Object creator,
			Object sender, Object receiver, int eventstatus) {
		return logPanoplyEvent(analyzerEventInterface, creator, sender,
				receiver, eventstatus, (AnalyzerObject) null);
	}
	*/

	/**
	 * Log an analyzer event specified with a type
	 * Thread-safe
	 * 
	 * @param analyzerEventInterface
	 *            the event to be logged
	 * @param creator
	 *            the creator of the event
	 * @param sender
	 *            the sender of the event
	 * @param receiver
	 *            the next-hop receiver of the event
	 * @param eventstatus
	 *            status defined in AnalyzerEvent.EVENTSTATUS_????
	 * @param condEvent
	 *            the event condEvent that cause/trigger the
	 *            analyzerEventInterface
	 */
	/*
	static public PanoplyAnalyzerEvent logPanoplyEvent(
			PanoplyAnalyzerEventTypes analyzerEventType, Object creator,
			Object sender, Object receiver, long eventstatus,
			AnalyzerObject condEvent) {
		if (!TraceLogger.isActive())
			return null;
		PanoplyAnalyzerEvent e = (PanoplyAnalyzerEvent) TraceLogger.logEvent(
				analyzerEventType, creator, sender, receiver, null, // unknown
																			// final
																			// receiver
				eventstatus, condEvent);
		if (e == null)
			return null;
		checkAndLogRelation(e);		// should it be e ????
		if (condEvent != null) {
			checkAndLogRelation(condEvent);
		}
		return e;
	}
	*/

	/**
	 * Log an analyzer event
	 * Thread-safe
	 * 
	 * @param analyzerEventInterface
	 *            the event to be logged
	 * @param creator
	 *            the creator of the event
	 * @param sender
	 *            the sender of the event
	 * @param receiver
	 *            the next-hop receiver of the event
	 * @param eventstatus
	 *            status defined in AnalyzerEvent.EVENTSTATUS_????
	 * @param condEvent
	 *            the event condEvent that cause/trigger the
	 *            analyzerEventInterface
	 * @param extraParameter:		extra parameters
	 */
	static public AnalyzerEvent logPanoplyEvent(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, 
			Object creator, Object sender, Object receiver, int eventstatus,
			AnalyzerObject condEvent,
			AnalyzerEventParameter extraParameter) {
		if (!TraceLogger.isActive())
			return null;
		
		// call the super class
		AnalyzerEvent e = TraceLogger.logEvent(
				protocolID,
				analyzerEventInterface, creator, sender, receiver, null, // unknown final receiver
				eventstatus, condEvent, extraParameter);
		if (e == null)
			return null;
		checkAndLogRelation(analyzerEventInterface);
		if (condEvent != null) {
			checkAndLogRelation(condEvent);
		}
		return e;
	}

	/**
	 * An action is done on an event due to receipt of another event (PRE_COND)
	 * Thread-safe
	 * 
	 * @param analyzerEventInterface
	 *            the event to be logged
	 * @param creator
	 *            the creator of the event
	 * @param sender
	 *            the sender of the event
	 * @param receiver
	 *            the receiver of the event
	 * @param eventstatus
	 *            status defined in AnalyzerEvent.EVENTSTATUS_????
	 * @param preCond[]:
	 *            array of preCond event that cause/trigger the
	 *            analyzerEventInterface
	 * @param extraParameter:		extra parameters
	 */
	static public AnalyzerEvent logPanoplyEvent(
			String protocolID,
			AnalyzerEventInterface analyzerEventInterface, 
			Object creator,
			Object sender, 
			Object receiver, 
			int eventstatus,
			Vector<AnalyzerObject> preCondList,
			AnalyzerEventParameter extraParameter) {
		if (!TraceLogger.isActive())
			return null;
		AnalyzerEvent e = TraceLogger.logEvent(
				protocolID,
				analyzerEventInterface, 
				creator, 
				sender, 
				receiver, 
				null, 					// unknown final receiver
				eventstatus, 
				preCondList,
				extraParameter
				);
		if (e == null)
			return null;
		checkAndLogRelation(analyzerEventInterface);
		for (int i = 0; i < preCondList.size(); i++) {
			if (preCondList.get(i) != null) {
				checkAndLogRelation(preCondList.get(i));
			}
		}
		return e;
	}

	/**
	 * Log a status change of a PanoplyAnalyzerEvent
	 * For example: an event is received and then ignored
	 * Thread-safe
	 * 
	 * @param panoplyEvent
	 *            the event to be logged
	 * @param sender
	 *            the sender of the event
	 * @param receiver
	 *            the next-hop receiver of the event
	 * @param eventstatus
	 *            status defined in AnalyzerEvent.EVENTSTATUS_????
	 * @param condEvent
	 *            the event condEvent that cause/trigger this extra event return
	 *            the extra event logged
	 * 
	 */
	static public AnalyzerEvent logPanoplySameEvent(
			AnalyzerEvent anaEvent, int eventstatus,
			AnalyzerObject condEvent) {
		if (!TraceLogger.isActive())
			return null;
		AnalyzerEvent e = PanoplyHelper.generateEvent(
				anaEvent.getEventType(), // same event type
				anaEvent.getUserDefinedEventID(), // same userDefinedID
				anaEvent.getProducer(), anaEvent.getSender(),
				anaEvent.getReceiver(), eventstatus);
		if (condEvent != null) {
			checkAndLogRelation(condEvent);
			e.addDirectPreCondEvent(condEvent);
		}
		AnalyzerObjectState newState = TraceLogger.logEvent(e);
		e.setAnalyzerObjectState(newState);
		return e;
	}

	/**
	 * Log "an Object is created", when the creator is unknown
	 * 
	 * @param createdObject
	 *            the created object (child)
	 * @return
	 */
	static public AnalyzerEvent logPanoplyObjectCreated(
			Object createdObject) {
		logPanoplyObjectCreated(createdObject, null, null);
		return getLastAnalyzerEventLoggedByThread();
	}

	/**
	 * Log "an Object is created"
	 * 
	 * @param createdObject
	 *            the child
	 * @param creatorObject
	 *            the creator
	 * @param conditionEvent
	 *            the event conditionEvent that cause/trigger this creation
	 * @return
	 */
	static public AnalyzerEvent logPanoplyObjectCreated(
			Object createdObject, Object creatorObject,
			AnalyzerObject conditionEvent) {
		return logPanoplyObjectCreated(null, createdObject, creatorObject, conditionEvent, null);
	}
	
	/**
	 * @param protocolID:			the protocol ID
	 * @param createdObject:		
	 * @param creatorObject
	 * @param conditionEvent
	 * @param extraParameter
	 * @return
	 */
	static public AnalyzerEvent logPanoplyObjectCreated(
			String protocolID,
			Object createdObject, 
			Object creatorObject,
			AnalyzerObject conditionEvent,
			AnalyzerEventParameter extraParameter) {
		
		if (createdObject instanceof AnalyzerEventInterface){
			return logPanoplyEvent(
					protocolID,			// protocolID
					(AnalyzerEventInterface) createdObject, // event interface
					creatorObject,		// creator
					null,				// unknown sender
					null,				// unknown receiver of the event
					AnalyzerEvent.EVENTSTATUS_CREATED, 
					conditionEvent,		// the event that triggered (null if not known)
					extraParameter
			);
		}
		
		// the creator is stored in producer field
		// the created is stored in the receiver field
		// if there is change, need to fix PanoplyAnalyzerEventType in createAnalyzerEvent
		// since that methods depends on these 2 assumptions
		return logPanoplyEvent(
				protocolID,				// protocolID
				PanoplyAnalyzerEventTypes.PANOPLY_OBJECT_CREATION, // analyzerEventInterface
				creatorObject, 			// creator
				null, 					// unknown sender
				createdObject,			// receiver
				AnalyzerEvent.EVENTSTATUS_CREATED, // eventstatus
				conditionEvent,			// conditionEvent
				extraParameter
		);
	}

	/**
	 * Log "an Object is created"
	 * 
	 * @param createdObject
	 *            the child
	 * @param creatorObject
	 *            the creator
	 * @param conditionEvent
	 *            the event conditionEvent that cause/trigger this creation
	 * @return
	 */
	static public AnalyzerEvent logPanoplyObjectCreatedWithMultipleConditions(
			String protocolID,
			Object createdObject, Object creatorObject,
			Vector<AnalyzerObject> conditionEventList,
			AnalyzerEventParameter extraParameter) {
		
		if (createdObject instanceof AnalyzerEventInterface){
			return logPanoplyEvent(
					protocolID,				// protocolID
					(AnalyzerEventInterface) createdObject, // event interface
					creatorObject,			// creator
					null,					// unknown sender
					null,					// unknown receiver of the event
					AnalyzerEvent.EVENTSTATUS_CREATED, 
					conditionEventList,		// the event that triggered (null if not known)
					extraParameter			// no paramter
			);
		}
		
		// the creator is stored in producer field
		// the created is stored in the receiver field
		// if there is change, need to fix PanoplyAnalyzerEventType in createAnalyzerEvent
		// since that methods depends on these 2 assumptions
		return logPanoplyEvent(
				protocolID,
				PanoplyAnalyzerEventTypes.PANOPLY_OBJECT_CREATION, // analyzerEventInterface
				creatorObject, 			// creator
				null, 					// unknown sender
				createdObject, 			// receiver
				AnalyzerEvent.EVENTSTATUS_CREATED, // eventstatus
				conditionEventList,		// conditionEvent
				extraParameter			// no paramter
		);
	}

	/**
	 * Log "an Object is associated with another object"
	 * 
	 * @param sourceObject
	 *            source
	 * @param destObject
	 *            dest
	 * @param conditionEvent
	 * @return the analyzerevent logged
	 */
	static public AnalyzerEvent logPanoplyObjectAssociated(
			String protocolID,
			Object sourceObject, 
			Object destObject,
			AnalyzerObject conditionEvent) {
		return logPanoplyObjectAssociated(protocolID, sourceObject, destObject, conditionEvent, null);
	}
	

	/**
	 * @param protocolID
	 * @param sourceObject
	 * @param destObject
	 * @param conditionEvent
	 * @param extraParameter
	 * @return the analyzerevent logged
	 */
	static public AnalyzerEvent logPanoplyObjectAssociated(
			String protocolID,
			Object sourceObject, 
			Object destObject,
			AnalyzerObject conditionEvent,
			AnalyzerEventParameter extraParameter) {
		return logPanoplyEvent(
				protocolID,
				PanoplyAnalyzerEventTypes.PANOPLY_OBJECT_ASSOCIATION, // analyzerEventInterface
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(sourceObject), // creator
				null, 						// unknown sender
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(destObject), // receiver
				AnalyzerEvent.EVENTSTATUS_PROCESSED, // eventstatus
				conditionEvent, 			// conditionEvent
				extraParameter				// extra param
		);
	}

	/**
	 * Log "an Object is unassociated with another object"
	 * 
	 * @param sourceObject
	 *            source
	 * @param destObject
	 *            dest
	 * @param conditionEvent
	 * @return the analyzerevent logged
	 */
	static public AnalyzerEvent logPanoplyObjectUnassociated(
			String protocolID,
			Object sourceObject, Object destObject,
			AnalyzerObject conditionEvent) {
		return logPanoplyObjectUnassociated(protocolID, sourceObject, destObject, conditionEvent, null);
	}
	
	/**
	 * Log "an Object is unassociated with another object"
	 * 
	 * @param protocolID
	 * @param sourceObject
	 * @param destObject
	 * @param conditionEvent
	 * @param extraParameter
	 * @return the analyzerevent logged
	 */
	static public AnalyzerEvent logPanoplyObjectUnassociated(
			String protocolID,
			Object sourceObject, Object destObject,
			AnalyzerObject conditionEvent,
			AnalyzerEventParameter extraParameter) {
		return logPanoplyEvent(
				protocolID,
				PanoplyAnalyzerEventTypes.PANOPLY_OBJECT_UNASSOCIATION, // analyzerEventInterface
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(sourceObject), // creator
				null, 					// unknown sender
				DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(destObject), // receiver
				AnalyzerEvent.EVENTSTATUS_PROCESSED, // eventstatus
				conditionEvent, 		// conditionEvent
				extraParameter			// extra param
		);
	}
	
	

	public static boolean isPanoplyEventLogAble(panoply.event.Event panoplyEvent) {
		return true;
		/*
		if ((panoplyEvent == null) || (noLogAppEvent == null)
				|| (noLogAppEvent.size() == 0))
			return true;
		if (panoplyEvent.getTypeVal() == EventType.APPLICATION) {
			for (int i = 0; i < noLogAppEvent.size(); i++) {
				String utype = noLogAppEvent.get(i);
				if (utype == null)
					continue;
				if (utype.equals(panoplyEvent.getUserType()))
					return false;
			}
			return true;
		} else {
			for (int i = 0; i < noLogSphereEvent.size(); i++) {
				if (panoplyEvent.getTypeVal() == noLogSphereEvent.elementAt(i).val)
					return false;
			}
		}
		return true;
		*/
	}

	protected static void checkAndLogRelation(Object panoplyEvent) {
		if (panoplyEvent instanceof panoply.event.Event) {
			String eventvmid = getVMID((panoply.event.Event) panoplyEvent);
			if (eventvmid == null) {
				if (Debug.on)
					Debug.print(ModuleName, Debug.WARNING,
							"Panoply event unique ID doesn't contain VMID "
									+ panoplyEvent);
			} else
				TraceLogger.checkAndLogRelation(eventvmid);
		}
	}

	public static String getVMID(panoply.event.Event panoplyEvent) {
		if (panoplyEvent != null) {
			String id = panoplyEvent.getAnalyzerObjectID();
			if (id == null)
				return null;
			int i = id.lastIndexOf(':');
			if (i < 0)
				return null;
			return id.substring(0, i);
		} else
			return null;
	}
}
