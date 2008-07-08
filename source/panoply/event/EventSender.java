package panoply.event;

import java.util.Vector;
import analyzer.*;
import analyzer.log.AnalyzerEventParameter;
import analyzer.object.AnalyzerObject;
import analyzer.object.DefaultStatelessAnalyzerObject;
import panoply.apps.analyzer.event.EventToDrop;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.utils.debug.Debug;

public class EventSender extends DefaultStatelessAnalyzerObject {

	public static String OUTPUT_EVENT_HANDLER_NOT_SET = "outputEventHandler is nul or not set.  Can't send any event.";
	
	transient EventReceiver outgoingEventHandler = null;	//	the component that handles the event sent out by this class
	
	// list of events to be dropped
	public Vector<EventToDrop> eventToDropList = new Vector();
	
	public EventSender(){
		outgoingEventHandler = null;
	}
	
	public EventSender(EventReceiver outgoingHandler){
		setOutgoingEventHandler(outgoingHandler);
	}
	
	public void setOutgoingEventHandler(EventReceiver outgoingHandler){
		outgoingEventHandler = outgoingHandler;
	}
	
	public EventReceiver getOutgoingEventHandler(){
		return outgoingEventHandler;
	}
	
	public void addEventToDrop(EventToDrop evt2drop){
		// check if not existed yet
		for (int i=0; i<eventToDropList.size(); i++){			
			if (eventToDropList.get(i).getUniqueID().equals(evt2drop.getUniqueID())) return;
		}
		eventToDropList.add(evt2drop);
	}	
	
	public EventToDrop removeEventToDrop(EventToDrop evt2drop){
		// check if not existed yet
		return EventToDrop.removeSimilar(eventToDropList, evt2drop);
	}	
	
	public void handleDropEvent(DropEvent evt){
		// System.out.println("Handle DropEvent");
		if (evt.getSubTypeVal()==EventSubType.REGISTER){
			// System.out.println("Receiving DropEvent request");
			addEventToDrop((EventToDrop)evt.getAttachment());
		} else if (evt.getSubTypeVal()==EventSubType.UNREGISTER){
			// System.out.println("Removing DropEvent request");
			removeEventToDrop((EventToDrop)evt.getAttachment());
		} 
	}
	
	/**
	 * Forward an event (that is NOT created by this class) out/up
	 * @param event	the event to be sent
	 */
	public PanoplyAnalyzerEvent forwardEvent(Event event) {
		return forwardEvent(event, null);
	}
	
	/**
	 * Forward an event (that is NOT created by this class) out/up
	 * @param event	the event to be sent
	 */
	public PanoplyAnalyzerEvent forwardEvent(Event event, AnalyzerObject conditionEvent) {
		if (outgoingEventHandler==null){
			if (Debug.on) Debug.print(this.toString(), Debug.WARNING, OUTPUT_EVENT_HANDLER_NOT_SET);
			return null;
		}
		PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventForwarding(
				null, event, this, outgoingEventHandler, conditionEvent);
		outgoingEventHandler.queueEvent(event);
		return anaEvent;
	}
	
	/**
	 * Send an event (that IS created by this class) out/up
	 * @param event the newly created event to be send out/up
	 */
	public PanoplyAnalyzerEvent sendMyEvent(Event event) {
		return sendMyEvent(event, null);
	}
	
	/**
	 * Send an event (that IS created by this class) out/up
	 * @param event the newly created event to be send out/up
	 */
	public PanoplyAnalyzerEvent sendMyEvent(
			String protocolID, Event event, AnalyzerObject conditionEvent, boolean addlayer) {
		if (outgoingEventHandler==null){
			if (Debug.on) Debug.print(this.toString(), Debug.WARNING, OUTPUT_EVENT_HANDLER_NOT_SET);
			return null;
		}
		PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on){
			// should we drop this event
			if (EventToDrop.match(eventToDropList, event, this, null)){
				System.out.println("Dropping event " + event + " per request");
				return null;
			}
			anaEvent = PanoplyLogger.logPanoplyEventSending(protocolID, 
					event, this, outgoingEventHandler, conditionEvent, null);	
			if (addlayer) event.addObjectStateLayer();
		}
		outgoingEventHandler.queueEvent(event);
		return anaEvent;
	}
	public PanoplyAnalyzerEvent sendMyEvent(Event event, AnalyzerObject conditionEvent) {
		if (outgoingEventHandler==null){
			if (Debug.on) Debug.print(this.toString(), Debug.WARNING, OUTPUT_EVENT_HANDLER_NOT_SET);
			return null;
		}
		PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on){
			// should we drop this event
			if (EventToDrop.match(eventToDropList, event, this, null)){
				System.out.println("Dropping event " + event + " per request");
				return null;
			}
			anaEvent = PanoplyLogger.logPanoplyEventSending(event, this, outgoingEventHandler, conditionEvent);			
		}
		outgoingEventHandler.queueEvent(event);
		return anaEvent;
	}
	
	/**
	 * Send an event (that IS created by this class) out/up
	 * @param event the newly created event to be send out/up
	 */
	public PanoplyAnalyzerEvent sendMyEvent(
			String protocolID, Event event, AnalyzerObject conditionEvent, AnalyzerEventParameter extraParams) {
		if (outgoingEventHandler==null){
			if (Debug.on) Debug.print(this.toString(), Debug.WARNING, OUTPUT_EVENT_HANDLER_NOT_SET);
			return null;
		}
		PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on){
			// should we drop this event
			if (EventToDrop.match(eventToDropList, event, this, null)){
				System.out.println("Dropping event " + event + " per request");
				return null;
			}
			anaEvent = PanoplyLogger.logPanoplyEventSending(protocolID, 
					event, this, outgoingEventHandler, conditionEvent, extraParams);			
		}
		outgoingEventHandler.queueEvent(event);
		return anaEvent;
	}
}
