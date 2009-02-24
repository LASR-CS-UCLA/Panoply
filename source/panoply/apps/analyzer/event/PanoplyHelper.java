package panoply.apps.analyzer.event;

import panoply.event.DirectedEvent;
import panoply.policy.NegotiationMessage;
import panoply.security.UniqueID;
import panoply.utils.debug.Debug;
import analyzer.event.AnalyzerEvent;
import analyzer.event.AnalyzerEventType;
import analyzer.object.AnalyzerObject;
import analyzer.object.DefaultStatelessAnalyzerObject;

public class PanoplyHelper {
	private static String ModuleName = "PanoplyHelper";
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
	public static AnalyzerEvent generateEvent(
			AnalyzerEventType eventtype, String uDefEventID,
			AnalyzerObject creator, AnalyzerObject sender,
			AnalyzerObject receiver, int eventstatus) {
		if (eventtype == null) {
			if (Debug.on)
				Debug.print(ModuleName, Debug.WARNING,
						"Can NOT accept NULL object as event type");
			return null;
		}
		AnalyzerEvent event = new AnalyzerEvent();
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
	public static AnalyzerEvent generateEvent(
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
		AnalyzerEvent event = new AnalyzerEvent();
		if (finalReceiver == null) {
			// if directed event, get the real event (as attachment)
			if (panoplyEvent.directed) {
				Object finalDes = ((DirectedEvent) panoplyEvent).destination();
				if (finalDes != null) {
					finalReceiver = DefaultStatelessAnalyzerObject.createStatelessAnalyzerObject(finalDes);
				}
				// panoplyEvent = (Event) panoplyEvent.getAttachment();
				// event.isDirectedEvent = true;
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
	public static AnalyzerEvent generateEvent(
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
		AnalyzerEvent event = new AnalyzerEvent();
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
}
