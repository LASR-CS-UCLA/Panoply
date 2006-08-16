/**
pdate * TraceLogger
 * Wrapper of AnalyzerEvent for Panoply use
 * 
 */
package panoply.apps.analyzer;

import java.io.PrintWriter;
import java.util.StringTokenizer;
import panoply.utils.debug.Debug;
import panoply.event.*;
import panoply.security.UniqueID;
import analyzer.event.AnalyzerEvent;
import analyzer.event.AnalyzerEventType;
import analyzer.event.EventParsingException;
import analyzer.*;

public class PanoplyAnalyzerEvent extends AnalyzerEvent{
	
	/**
	 * 
	 */
	private static final long serialVersionUID = -3630225727450832047L;
	private static String ModuleName = "PanoplyAnalyzerEvent";
	
	public static String PANOPLY_EVENT = "panoplyevent";
	public boolean isDirectedEvent = false;
	
	public static String EVENT_DIRECTED_TAG = "dir";
	
	public static final String COND_EVENT_ID_SEPERATOR = "~~"; 

	/**
	 * NEVER use this contructor
	 * Only used for the parser (PanoplyTraceLogger)
	 */
	public PanoplyAnalyzerEvent(){
		super();
	}
	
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
		
		String finalReceiverStr = null;
		AnalyzerEventType finalReceiverType = null;
		// if directed event, get the real event (as attachment)
		if (panoplyEvent.directed){
			DirectedEvent dirEvent = (DirectedEvent) panoplyEvent;
			finalReceiverStr = dirEvent.destination().toString();
			finalReceiverType = new AnalyzerEventType (dirEvent.destination().getClass().getName());
			
			panoplyEvent = (Event) panoplyEvent.getAttachment();
			isDirectedEvent = true;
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
				finalReceiverStr, finalReceiverType,	// no final receiver (subcribe model)  
				System.currentTimeMillis(),			// current physical timestamp (ms)  
				0,									// not used now
				eventstatus,						// status
				new AnalyzerEventType(new String[] {
						PANOPLY_EVENT, 
						AnalyzerEventType.APP_NATIVE_EVENT,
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
			Thread.dumpStack();
			return;
		}
		
		String finalReceiverStr = null;
		AnalyzerEventType finalReceiverType = null;
		// if directed event, get the real event (as attachment)
		if (panoplyEvent.directed){
			DirectedEvent dirEvent = (DirectedEvent) panoplyEvent;
			finalReceiverStr = dirEvent.destination().toString();
			finalReceiverType = new AnalyzerEventType (dirEvent.destination().getClass().getName());
			
			panoplyEvent = (Event) panoplyEvent.getAttachment();
			isDirectedEvent = true;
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
				finalReceiverStr, finalReceiverType,	// no final receiver (subcribe model)
				System.currentTimeMillis(),			// current physical timestamp (ms)  
				0,									// not used now
				eventstatus,						// status
				new AnalyzerEventType(new String[] {
						PANOPLY_EVENT, 
						AnalyzerEventType.APP_NATIVE_EVENT,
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
			Thread.dumpStack();
			return;
		}
		
		String finalReceiverStr = null;
		AnalyzerEventType finalReceiverType = null;
		// if directed event, get the real event (as attachment)
		if (panoplyEvent.directed){
			DirectedEvent dirEvent = (DirectedEvent) panoplyEvent;
			if (dirEvent.destination()!=null){
				finalReceiverStr = dirEvent.destination().toString();
				finalReceiverType = new AnalyzerEventType (dirEvent.destination().getClass().getName());
			}
			panoplyEvent = (Event) panoplyEvent.getAttachment();
			isDirectedEvent = true;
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
				finalReceiverStr, finalReceiverType,		// no final receiver (subcribe model), except directed event
				System.currentTimeMillis(),			// current physical timestamp (ms)  
				0,									// not used now
				eventstatus,						// status
				new AnalyzerEventType(new String[] {
						PANOPLY_EVENT, 
						AnalyzerEventType.APP_NATIVE_EVENT,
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
	public void addPreCondPanoplyEvent (AnalyzerObject panoplyEvent) {
		if (panoplyEvent==null){
			if (Debug.on) Debug.print(ModuleName, Debug.WARNING, "Can NOT accept NULL panoply event as param for addPreCondPanoplyEvent");
			return;
		}

		preCondEventByUserDefID.add(panoplyEvent.getClass().toString()+COND_EVENT_ID_SEPERATOR+panoplyEvent.getUniqueIDString());
	}
	
	/**
	 * This event describes an event where a new object is created
	 * @param createdObject:	the object is created
	 * @return:	the event
	 */
	public static PanoplyAnalyzerEvent generateObjectCreatedEvent(Object creatorObject, Object createdObject){
		if (createdObject==null){
			if (Debug.on) Debug.print(ModuleName, Debug.WARNING, "Can NOT accept NULL object as param");
			Thread.dumpStack();
			return null;
		}
		
		PanoplyAnalyzerEvent event = new PanoplyAnalyzerEvent();
		
		String eventpro = null;
		AnalyzerEventType eventprotyp = null;
		if (creatorObject!=null){
			eventpro = creatorObject.toString();
			eventprotyp = new AnalyzerEventType (creatorObject.getClass().getName());
		}
		
		String finalrecv = createdObject.toString();
		AnalyzerEventType finalrecvtyp = new AnalyzerEventType (createdObject.getClass().getName());
		
		event.init (eventpro, eventprotyp, 			// creator
				null, null,							// curent hop
				null, null, 						// next hop
				finalrecv, finalrecvtyp,			// created
				System.currentTimeMillis(),			// current physical timestamp (ms)  
				0,									// not used now
				PanoplyAnalyzerEvent.EVENTSTATUS_CREATED,						// status
				new AnalyzerEventType(new String[] {
						PANOPLY_EVENT, AnalyzerEventType.OBJECT_CREATION_EVENT
				}),	// globally unique analyzer event type for Panoply
				(new UniqueID()).toString(), 		// unique in the context of panoply event
				0, 			// N/A type of event (in context of panoply event)
				0			// N/A type of sub event (in context of panoply event)
				);
		return event;
	}
	
	public static PanoplyAnalyzerEvent generateExtraEvent(AnalyzerEventType eventtype, 
			Object creator, Object sender, Object receiver,	long eventstatus) {
		if (eventtype==null){
			if (Debug.on) Debug.print(ModuleName, Debug.WARNING, "Can NOT accept NULL object as event type");
			return null;
		}
		
		PanoplyAnalyzerEvent event = new PanoplyAnalyzerEvent();
				
		String eventpro = null;
		AnalyzerEventType eventprotyp = null;
		if (creator!=null) {
			eventpro = creator.toString();
			eventprotyp = new AnalyzerEventType (creator.getClass().getName());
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
    		if (receiverstr==null) receiverstr = receiver.getClass().getName();
    		receivertyp = new AnalyzerEventType (receiver.getClass().getName());
    	}    	
		
		event.init (eventpro, eventprotyp, 				// panoplyEvent.eventproducer = SphereID (unique across VM?)
				senderstr, sendertyp,				// curent hop
				receiverstr, receivertyp, 			// next hop
				null, null,							// no final receiver (subcribe model), except directed event
				System.currentTimeMillis(),			// current physical timestamp (ms)  
				0,									// not used now
				eventstatus,						// status
				eventtype,							// globally unique analyzer-event-type for Panoply
				(new UniqueID()).toString(), 		// unique in the context of panoply event
				0, 			// N/A type of event (in context of panoply event)
				0			// N/A type of sub event (in context of panoply event)
				);
		
		return event;
	}
	

	
	/*
	 * 
	 * Output the description of this event to file
	 * Should be called from TraceLogger
	 * 
	 */
	public void print (PrintWriter writer) {
		super.print(writer);
		writer.print(EVENT_DIRECTED_TAG);
		writer.print(EVENT_SEPERATOR_TOKEN);
	}
	
	/**
	 * Parse a tag name, can be overwritten by child class
	 * @param tagName
	 * @param st
	 * @throws EventParsingException
	 * Return true: if this tag element is valid and parsed correctly
	 */
	public boolean parseTag(String tagName, StringTokenizer st)
				throws EventParsingException{
		if (!super.parseTag(tagName, st)) {
			// unknown tag element
			if (tagName==null) return false;
			if (EVENT_DIRECTED_TAG.equals(tagName)) {
				isDirectedEvent = true;
				return true;
			}
			return false;
		}
		return true;
	}
}
