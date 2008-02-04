/**
 pdate * TraceLogger
 * Wrapper of AnalyzerEvent for Panoply use
 * 
 */
package panoply.apps.analyzer.event;

import java.io.PrintWriter;
import panoply.utils.debug.Debug;
import panoply.event.*;
import panoply.security.UniqueID;
import panoply.policy.*;
import analyzer.event.AnalyzerEvent;
import analyzer.event.AnalyzerEventType;
import analyzer.event.EventParsingException;
import analyzer.object.AnalyzerObject;
import analyzer.object.DefaultStatelessAnalyzerObject;
import analyzer.*;
import java.util.*;

public class PanoplyAnalyzerEvent extends AnalyzerEvent {
	/**
	 * 
	 */
	private static final long serialVersionUID = -3630225727450832047L;
	private static String ModuleName = "PanoplyAnalyzerEvent";
	public static String EVENT_DIRECTED_TAG = "dir";
	
	// panoply specific attribute for event
	public boolean isDirectedEvent = false;

	/**
	 * NEVER use this contructor Only used for the parser (PanoplyTraceLogger)
	 */
	public PanoplyAnalyzerEvent() {
		super();
	}

	/**
	 * Generate a PanoplyAnalyzerEvent
	 * 
	 * @param panoplyEvent
	 * @param creator
	 * @param sender
	 * @param receiver
	 * @param finalReceiver
	 * @param eventstatus
	 *            (send/receive/queue, ...) those constants defined in
	 *            AnalyzerEvent
	 */
	public static PanoplyAnalyzerEvent generateEvent(
			panoply.event.Event panoplyEvent, AnalyzerObject creator,
			AnalyzerObject sender, AnalyzerObject receiver,
			AnalyzerObject finalReceiver, int eventstatus) {
		if (panoplyEvent == null) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING,
						"*** Can NOT accept NULL panoply event as param");
			Thread.dumpStack();
			return null;
		}
		PanoplyAnalyzerEvent event = new PanoplyAnalyzerEvent();
		if (finalReceiver == null) {
			// if directed event, get the real event (as attachment)
			if (panoplyEvent.directed) {
				Object finalDes = ((DirectedEvent) panoplyEvent).destination();
				if (finalDes != null) {
					finalReceiver = DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(finalDes);
				}
				// panoplyEvent = (Event) panoplyEvent.getAttachment();
				event.isDirectedEvent = true;
			} // end if directed event
		} // end if finalReceiver not set
		
		if (creator == null) {
			if (panoplyEvent.eventproducer != null) {
				creator = DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(panoplyEvent.eventproducer);
			}
		}
		
		event.init(creator, sender, receiver,
				finalReceiver,
				System.currentTimeMillis(), // current physical timestamp (ms)
				0, // logTS not used now
				eventstatus, // status
				PanoplyAnalyzerEventTypes.getPanoplyAnalyzerEventType(panoplyEvent), // globally
																						// unique
																						// analyzer
																						// event
																						// type
																						// for
																						// Panoply
				panoplyEvent.getAnalyzerObjectID(), // unique in the context of
													// panoply event
				panoplyEvent.getTypeVal(), // type of event (in context of
											// panoply event)
				panoplyEvent.getSubTypeVal(), // type of sub event (in context
												// of panoply event)
				null // no content
		);
		return event;
	}

	/**
	 * Generate a PanoplyAnalyzerEvent
	 * 
	 * @param negotiationMsg
	 * @param creator
	 * @param sender
	 * @param receiver
	 * @param finalReceiver
	 * @param eventstatus
	 *            (send/receive/queue, ...) those constants defined in
	 *            AnalyzerEvent
	 */
	public static PanoplyAnalyzerEvent generateEvent(
			NegotiationMessage negotiationMsg, AnalyzerObject creator,
			AnalyzerObject sender, AnalyzerObject receiver,
			AnalyzerObject finalReceiver, int eventstatus) {
		if (negotiationMsg == null) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING,
						"*** Can NOT accept NULL negotiationMsg event as param");
			Thread.dumpStack();
			return null;
		}
		PanoplyAnalyzerEvent event = new PanoplyAnalyzerEvent();
		if (finalReceiver == null) {
			finalReceiver = DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(negotiationMsg.getDst());
		} // if finalReceiver not set
		if (creator == null) {
			creator = DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(negotiationMsg.getSrc());
		}
		event.init(
				creator,
				sender,
				receiver,
				finalReceiver,
				System.currentTimeMillis(), // current physical timestamp (ms)
				0, // logTS not used now
				eventstatus, // status
				PanoplyAnalyzerEventTypes.getPanoplyAnalyzerEventType(negotiationMsg),
				negotiationMsg.getAnalyzerObjectID(), // unique in the context
														// of panoply event
				negotiationMsg.getType(), // type of event (in context of
											// panoply event)
				0, // type of sub event (in context of panoply event)
				null // no content
		);
		return event;
	}

	/**
	 * This event describes an event where a new object is created
	 * 
	 * @param creatorObject:
	 *            the creator of the object
	 * @param createdObject:
	 *            the object is created
	 * @return: the event
	 */
	/*
	 * public static PanoplyAnalyzerEvent
	 * generateObjectCreatedEvent(AnalyzerObject creatorObject, AnalyzerObject
	 * createdObject){ if (createdObject==null){ if (Debug.on)
	 * Debug.print(ModuleName, Debug.WARNING, "Can NOT accept NULL object as
	 * param"); Thread.dumpStack(); return null; } return
	 * PanoplyAnalyzerEventTypes.PANOPLY_OBJECT_CREATION.createAnalyzerEvent(
	 * creatorObject, // creator null, // unknown sender createdObject, //
	 * created object null, // no finalReceiver
	 * PanoplyAnalyzerEvent.EVENTSTATUS_CREATED // eventstatus ); }
	 */
	/**
	 * Generate a PanoplyAnalyzerEvent from event type, creator, sender,
	 * receiver, status
	 * 
	 * @param eventtype:
	 *            Type of the event
	 * @param uDefEventID:
	 *            User defined event ID (null for auto-generated)
	 * @param creator:
	 *            Who create this event
	 * @param sender:
	 *            the current sender of this event
	 * @param receiver:
	 *            the next hop receiver of this event
	 * @param eventstatus:
	 *            status
	 * @return: The PanoplyAnalyzerEvent
	 */
	public static PanoplyAnalyzerEvent generateEvent(
			AnalyzerEventType eventtype, String uDefEventID,
			AnalyzerObject creator, AnalyzerObject sender,
			AnalyzerObject receiver, int eventstatus) {
		if (eventtype == null) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING,
						"Can NOT accept NULL object as event type");
			return null;
		}
		PanoplyAnalyzerEvent event = new PanoplyAnalyzerEvent();
		if (uDefEventID == null)
			uDefEventID = (new UniqueID()).toString();
		event.init(creator, // producer
				sender, // current hop
				receiver, // next hop
				null, // no final receiver
				System.currentTimeMillis(), // current physical timestamp (ms)
				0, // logTS, not used now
				eventstatus, // status
				eventtype, // globally unique analyzer-event-type for Panoply
				uDefEventID, // unique in the context of panoply event
				0, // N/A type of event (in context of panoply event)
				0, // N/A type of sub event (in context of panoply event)
				null // no event content
		);
		return event;
	}

	/*
	 * 
	 * Output the description of this event to file Should be called from
	 * TraceLogger
	 * 
	 */
	/*
	public void print(PrintWriter writer) {
		super.print(writer);
		writer.print(EVENT_DIRECTED_TAG);
		writer.print(EVENT_SEPERATOR_TOKEN);
	}
	*/
	

	/* (non-Javadoc)
	 * @see analyzer.event.AnalyzerEvent#toLogString()
	 */
	public String toLogString (){
		// add directed event to log
		if (isDirectedEvent) return super.toLogString().concat(EVENT_DIRECTED_TAG).concat(this.EVENT_SEPERATOR_TOKEN);
		else return super.toLogString();
	}
	

	/**
	 * Parse a tag name, can be overwritten by child class
	 * 
	 * @param tagName
	 * @param st
	 * @throws EventParsingException
	 *             Return true: if this tag element is valid and parsed
	 *             correctly
	 */
	public boolean parseTag(String tagName, StringTokenizer st,
			HashMap<String,AnalyzerObject> analyzerobjmap)
			throws EventParsingException {
		if (super.parseTag(tagName, st, analyzerobjmap)) return true;
		else{
			if (EVENT_DIRECTED_TAG.equals(tagName)) {
				isDirectedEvent = true;
				return true;
			} else return false;
		} 
	}
}
