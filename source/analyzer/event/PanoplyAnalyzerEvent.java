/**
pdate * TraceLogger
 * Wrapper of AnalyzerEvent for Panoply use
 * 
 */
package analyzer.event;

import panoply.utils.debug.Debug;
import analyzer.trace.TraceLogger;

public class PanoplyAnalyzerEvent extends AnalyzerEvent{
	
	/**
	 * 
	 */
	private static final long serialVersionUID = -3630225727450832047L;

	/*
	 * 
	 * Shortcut Constructor for "Panoply Event"
	 * If you know the sender and/or receiver of this event, 
     * 		please use other constructor instead
     * PARAM:
     * 		eventstatus: (send/receive/queue, ...) those constants defined in AnalyzerEvent
	 * 
	 */
	public PanoplyAnalyzerEvent(panoply.event.Event panoplyEvent, long eventstatus) {
		super ();
		
		if (panoplyEvent==null){
			if (Debug.on) Debug.print("AnalyzerEvent",Debug.DETAIL, "*** Can NOT accept NULL panoply event as param");
			return;
		}
		
		if (panoplyEvent.eventproducer==null){
			if (Debug.on) Debug.print("AnalyzerEvent",Debug.DETAIL, "*** panoplyEvent.eventproducer is null");
			return;
		}
		
		init (panoplyEvent.eventproducer.toString(),// panoplyEvent.eventproducer = SphereID (unique across VM?)
				null,								// unknown current hop
				null,								// unknown next hop
				null, 								// no receiver (subcribe model)  
				TraceLogger.date.getTime(),			// current physical timestamp (ms)  
				0,									// not used now
				eventstatus,						// status
				new AnalyzerEventType(new String[] {
						"panoplyevent", 
						panoplyEvent.getType().toString(),
						panoplyEvent.getSubType().toString(),
						panoplyEvent.getUserType()
				}),	// globally unique analyzer event type for Panoply
				panoplyEvent.getUniqueID().toString(), 		// unique in the context of panoply event
				panoplyEvent.getTypeVal(), 			// type of event (in context of panoply event)
				panoplyEvent.getSubTypeVal()		// type of sub event (in context of panoply event)
				);
	}
	
	/*
	 * 
	 * Shortcut Constructor for "Panoply Event"
	 * NOTE:
	 * 		panoplyEvent cannot be null;
     * 		sender: uniqueID of who (the immediate upstream along the path) sending this event 
     * 				(for ex: sphere, spheremanager, policy manager) (more like hop-hop in network)
     * 				null if unknown
     * 		receiver: uniqueID of who (the immediate downstream along the path) receiving this event 
     * 				(for ex: sphere, spheremanager, policy manager) (more like hop-hop in network)
     * 				null if unknown
     * 		eventstatus: (send/receive/queue, ...) those constants defined in AnalyzerEvent
	 * 
	 */
	public PanoplyAnalyzerEvent(panoply.event.Event panoplyEvent, String sender, String receiver, long eventstatus) {
		super ();
		
		if (panoplyEvent==null){
			if (Debug.on) Debug.print("AnalyzerEvent",Debug.DETAIL, "*** Can NOT accept NULL panoply event as param");
			return;
		}
		
		if (panoplyEvent.eventproducer==null){
			if (Debug.on) Debug.print("AnalyzerEvent",Debug.DETAIL, "*** panoplyEvent.eventproducer is null");
			return;
		}
		
		init (panoplyEvent.eventproducer.toString(),// panoplyEvent.eventproducer = SphereID (unique across VM?)
				sender,								// curent hop
				receiver, 							// next hop
				null,								// no final receiver (subcribe model)
				TraceLogger.date.getTime(),			// current physical timestamp (ms)  
				0,									// not used now
				eventstatus,						// status
				new AnalyzerEventType(new String[] {
						"panoplyevent", 
						panoplyEvent.getType().toString(),
						panoplyEvent.getSubType().toString(),
						panoplyEvent.getUserType()
				}),	// globally unique analyzer event type for Panoply
				panoplyEvent.getUniqueID().toString(), 		// unique in the context of panoply event
				panoplyEvent.getTypeVal(), 			// type of event (in context of panoply event)
				panoplyEvent.getSubTypeVal()		// type of sub event (in context of panoply event)
				);
	}
	
	/*
	 * 
	 * Specified the panoly event that trigger this panoply event
	 * For ex: A negotiation event will trigger a prolog query event
	 * 		prologevent.addPreCondPanolyEvent (negotiationevent)
	 * 
	 */
	public void addPreCondPanoplyEvent (panoply.event.Event panoplyEvent) {
		if (panoplyEvent==null){
			if (Debug.on) Debug.print("AnalyzerEvent",Debug.DETAIL, "*** Can NOT accept NULL panoply event as param for addPreCondPanoplyEvent");
			return;
		}

		preCondEventByUserDefID.add(panoplyEvent.getUniqueID().toString());
	}
}
