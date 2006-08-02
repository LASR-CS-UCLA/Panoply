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
	private static String ModuleName = "PanoplyAnalyzerEvent";
	
	public static String PANOPLY_EVENT = "panoplyevent";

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
			if (Debug.on) Debug.print(ModuleName,Debug.WARNING, "*** Can NOT accept NULL panoply event as param");
			return;
		}
		
		String eventpro = null;
		AnalyzerEventType eventprotyp = null;
		
		if (panoplyEvent.eventproducer!=null){
			eventpro = panoplyEvent.eventproducer.toString();
			eventprotyp = new AnalyzerEventType (panoplyEvent.eventproducer.getClass().getName()); 
		}
		
		init (eventpro, eventprotyp,				// panoplyEvent.eventproducer = SphereID (unique across VM?)
				null, null,							// unknown current hop
				null, null,							// unknown next hop
				null, null,							// no final receiver (subcribe model)  
				TraceLogger.date.getTime(),			// current physical timestamp (ms)  
				0,									// not used now
				eventstatus,						// status
				new AnalyzerEventType(new String[] {
						PANOPLY_EVENT, 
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
	public PanoplyAnalyzerEvent(panoply.event.Event panoplyEvent, 
			String sender, AnalyzerEventType senderType,
			String receiver, AnalyzerEventType receiverType,
			long eventstatus) {
		super ();
		
		if (panoplyEvent==null){
			if (Debug.on) Debug.print(ModuleName ,Debug.WARNING, "*** Can NOT accept NULL panoply event as param");
			return;
		}
		
		String eventpro = null;
		AnalyzerEventType eventprotyp = null;
		
		if (panoplyEvent.eventproducer!=null){
			eventpro = panoplyEvent.eventproducer.toString();
			eventprotyp = new AnalyzerEventType (panoplyEvent.eventproducer.getClass().getName()); 
		}
		
		init (eventpro, eventprotyp, // panoplyEvent.eventproducer = SphereID (unique across VM?)
				sender, senderType,					// curent hop
				receiver, receiverType, 			// next hop
				null, null,							// no final receiver (subcribe model)
				TraceLogger.date.getTime(),			// current physical timestamp (ms)  
				0,									// not used now
				eventstatus,						// status
				new AnalyzerEventType(new String[] {
						PANOPLY_EVENT, 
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
	public PanoplyAnalyzerEvent(panoply.event.Event panoplyEvent, 
			Object creator, Object sender, Object receiver,	long eventstatus) {
		super ();
		
		if (panoplyEvent==null){
			if (Debug.on) Debug.print(ModuleName, Debug.WARNING, "Can NOT accept NULL panoply event as param");
			return;
		}
		
		String eventpro = null;
		AnalyzerEventType eventprotyp = null;
		if (creator!=null) {
			eventpro = creator.toString();
			eventprotyp = new AnalyzerEventType (creator.getClass().getName());
		} else if (panoplyEvent.eventproducer!=null){
			eventpro = panoplyEvent.eventproducer.toString();
			eventprotyp = new AnalyzerEventType (panoplyEvent.eventproducer.getClass().getName()); 
		}
		
    	String senderstr = null;
    	AnalyzerEventType sendertyp = null;
    	if (sender!=null) {
    		senderstr = sender.toString();
    		sendertyp = new AnalyzerEventType (sender.getClass().getName());
    	}
    	
    	String receiverstr = null;
    	AnalyzerEventType receivertyp = null;
    	if (receiver!=null) {
    		receiverstr = receiver.toString();
    		receivertyp = new AnalyzerEventType (receiver.getClass().getName());
    	}
		
		init (eventpro, eventprotyp, 				// panoplyEvent.eventproducer = SphereID (unique across VM?)
				senderstr, sendertyp,				// curent hop
				receiverstr, receivertyp, 			// next hop
				null, null,							// no final receiver (subcribe model)
				TraceLogger.date.getTime(),			// current physical timestamp (ms)  
				0,									// not used now
				eventstatus,						// status
				new AnalyzerEventType(new String[] {
						PANOPLY_EVENT, 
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
			if (Debug.on) Debug.print(ModuleName, Debug.WARNING, "Can NOT accept NULL panoply event as param for addPreCondPanoplyEvent");
			return;
		}

		preCondEventByUserDefID.add(panoplyEvent.getUniqueID().toString());
	}

	public static PanoplyAnalyzerEvent parseEvent(String line){
		PanoplyAnalyzerEvent event = new PanoplyAnalyzerEvent(null, AnalyzerEvent.EVENTSTATUS_UNDEFINED);
		try {
			AnalyzerEvent.parseEvent(line, event);
			return event;
		} catch (Exception e){
			if (Debug.on) 
				Debug.print(ModuleName, Debug.WARNING, "Parse event error "+e+" for "+line);
			return null;
		}
	}
}
