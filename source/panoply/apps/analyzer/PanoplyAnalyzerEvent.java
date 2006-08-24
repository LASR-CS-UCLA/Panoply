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
	

	/**
	 * Shortcut Constructor for "Panoply Event"
	 * 
	 * @param panoplyEvent
	 * @param eventstatus:	(send/receive/queue, ...) those constants defined in AnalyzerEvent
	 */
	public PanoplyAnalyzerEvent(panoply.event.Event panoplyEvent, long eventstatus) {
		this(panoplyEvent,
				null, 
				null,
				null,
				eventstatus);
	}
	
	/**
	 * Shortcut Constructor
	 * 
	 * @param panoplyEvent
	 * @param creatorObj
	 * @param senderObj
	 * @param receiverObj
	 * @param eventstatus:	(send/receive/queue, ...) those constants defined in AnalyzerEvent
	 */
	public PanoplyAnalyzerEvent(panoply.event.Event panoplyEvent, 
			Object creatorObj, Object senderObj, Object receiverObj, long eventstatus) {
		super ();
		
		String creator = null;
		AnalyzerEventType creatorType = null;
		String sender = null;
		AnalyzerEventType senderType = null;
		String receiver = null;
		AnalyzerEventType receiverType = null;

		if (creatorObj!=null){
			creator = creatorObj.toString();
			creatorType = new AnalyzerEventType (creatorObj.getClass().getName());
		}

		if (senderObj!=null){
			sender = senderObj.toString();
			senderType = new AnalyzerEventType (senderObj.getClass().getName());
		}

		if (receiverObj!=null){
			receiver = receiverObj.toString();
			receiverType = new AnalyzerEventType (receiverObj.getClass().getName());
		}
				
		init(panoplyEvent,
				creator, creatorType,			// creator
				sender, senderType,				// sender
				receiver, receiverType,			// receiver
				null, null,						// no final receiver
				eventstatus			
		);
	}
	
	/**
	 * Initialize a PanoplyAnalyzerEvent
	 * @param panoplyEvent
	 * @param creator
	 * @param creatorType
	 * @param sender
	 * @param senderType
	 * @param receiver
	 * @param receiverType
	 * @param finalReceiver
	 * @param finalReceiverType
	 * @param eventstatus:		(send/receive/queue, ...) those constants defined in AnalyzerEvent
	 */
	public void init(panoply.event.Event panoplyEvent, 
			String creator, AnalyzerEventType creatorType,
			String sender, AnalyzerEventType senderType,
			String receiver, AnalyzerEventType receiverType,
			String finalReceiver, AnalyzerEventType finalReceiverType,
			long eventstatus) {
		
		if (panoplyEvent==null){
			if (Debug.on) Debug.print(ModuleName ,Debug.WARNING, "*** Can NOT accept NULL panoply event as param");
			Thread.dumpStack();
			return;
		}
		
		if (finalReceiver==null){
			// if directed event, get the real event (as attachment)
			if (panoplyEvent.directed){
				Object finalDes = ((DirectedEvent) panoplyEvent).destination();
				if (finalDes!=null) {
					finalReceiver = finalDes.toString();
					finalReceiverType = new AnalyzerEventType (finalDes.getClass().getName());
				}
				
				panoplyEvent = (Event) panoplyEvent.getAttachment();
				isDirectedEvent = true;
			}	// if directed event			
		}	// if finalReceiver not set
		
		if (creator==null){
			if (panoplyEvent.eventproducer!=null){
				creator = panoplyEvent.eventproducer.toString();
				creatorType = new AnalyzerEventType (panoplyEvent.eventproducer.getClass().getName()); 
			}
		}
		
		init (creator, creatorType, 				// creator/producer
				sender, senderType,					// curent hop
				receiver, receiverType, 			// next hop
				finalReceiver, finalReceiverType,	// final receiver 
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
				panoplyEvent.getSubTypeVal(),		// type of sub event (in context of panoply event)
				null								// no content
				);
	}
	
	/**
	 * This event describes an event where a new object is created
	 * @param creatorObject:	the creator of the object
	 * @param createdObject:	the object is created
	 * @return:	the event
	 */
	public static PanoplyAnalyzerEvent generateObjectCreatedEvent(Object creatorObject, Object createdObject){
		if (createdObject==null){
			if (Debug.on) Debug.print(ModuleName, Debug.WARNING, "Can NOT accept NULL object as param");
			Thread.dumpStack();
			return null;
		}
		AnalyzerEventType eventtype = DefaultPanoplyExtraEventTypes.PANOPLY_OBJECT_CREATION;
		return generateExtraEvent(eventtype, creatorObject, null, createdObject, PanoplyAnalyzerEvent.EVENTSTATUS_CREATED);
	}
	
	/**
	 * Generate a PanoplyAnalyzerEvent from event type, creator, sender, receiver, status
	 * @param eventtype:	Type of the event
	 * @param creator:		Who create this event
	 * @param sender:		the current sender of this event
	 * @param receiver:		the next hop receiver of this event
	 * @param eventstatus:	status
	 * @return:				The PanoplyAnalyzerEvent
	 */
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
				0,			// N/A type of sub event (in context of panoply event)
				null
				);
		
		return event;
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
