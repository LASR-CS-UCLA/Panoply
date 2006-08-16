package panoply.event;

import panoply.apps.analyzer.PanoplyTraceLogger;
import panoply.utils.debug.Debug;

public class EventSender {
	
	static EventReceiver outputEventHandler = null;	//	the component that handles the event sent out by this class
	public static String OUTPUT_EVENT_HANDLER_NOT_SET = "outputEventHandler is nul or not set.  Can't send any event.";
	
	public void setOutputEventHandler(EventReceiver outputHandler){
		outputEventHandler = outputHandler;
	}
	
	/**
	 * Forward an event (that is NOT created by this class) out/up
	 * @param event	the event to be sent
	 */
	public void forwardEvent (Event event) {
		if (outputEventHandler==null){
			if (Debug.on) Debug.print(this.toString(), Debug.WARNING, OUTPUT_EVENT_HANDLER_NOT_SET);
			return;
		}
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventForwarding(event, this, outputEventHandler);
		outputEventHandler.queueEvent(event);
	}
	
	/**
	 * Send an event (that IS created by this class) out/up
	 * @param event the newly created event to be send out/up
	 */
	public void sendMyEvent (Event event) {
		if (outputEventHandler==null){
			if (Debug.on) Debug.print(this.toString(), Debug.WARNING, OUTPUT_EVENT_HANDLER_NOT_SET);
			return;
		}
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventSending(event, this, outputEventHandler);
		outputEventHandler.queueEvent(event);
	}
	
	/**
	 * Send an event (that IS created by this class) out/up
	 * @param event the newly created event to be send out/up
	 */
	public void sendMyEvent (Event event, Event conditionEvent) {
		if (outputEventHandler==null){
			if (Debug.on) Debug.print(this.toString(), Debug.WARNING, OUTPUT_EVENT_HANDLER_NOT_SET);
			return;
		}
		if (PanoplyTraceLogger.on) PanoplyTraceLogger.logPanoplyEventSending(event, this, outputEventHandler, conditionEvent);
		outputEventHandler.queueEvent(event);
	}
}
