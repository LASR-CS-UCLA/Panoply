package panoply.event;

import analyzer.*;
import panoply.apps.analyzer.*;
import panoply.apps.analyzer.event.PanoplyAnalyzerEvent;
import panoply.apps.analyzer.log.PanoplyLogger;
import panoply.utils.debug.Debug;

public class EventSender extends DefaultStatelessAnalyzerObject {
	
	transient EventReceiver outgoingEventHandler = null;	//	the component that handles the event sent out by this class
	public static String OUTPUT_EVENT_HANDLER_NOT_SET = "outputEventHandler is nul or not set.  Can't send any event.";
	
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
	
	/**
	 * Forward an event (that is NOT created by this class) out/up
	 * @param event	the event to be sent
	 */
	public PanoplyAnalyzerEvent forwardEvent(Event event) {
		return forwardEvent(event, null);
		/*
		if (outgoingEventHandler==null){
			if (Debug.on) Debug.print(this.toString(), Debug.WARNING, OUTPUT_EVENT_HANDLER_NOT_SET);
			return null;
		}
		PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventForwarding(event, this, outgoingEventHandler);
		outgoingEventHandler.queueEvent(event);
		return anaEvent;
		*/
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
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventForwarding(event, this, outgoingEventHandler, conditionEvent);
		outgoingEventHandler.queueEvent(event);
		return anaEvent;
	}
	
	/**
	 * Send an event (that IS created by this class) out/up
	 * @param event the newly created event to be send out/up
	 */
	public PanoplyAnalyzerEvent sendMyEvent(Event event) {
		return sendMyEvent(event, null);
		/*
		if (outgoingEventHandler==null){
			if (Debug.on) Debug.print(this.toString(), Debug.WARNING, OUTPUT_EVENT_HANDLER_NOT_SET);
			return null;
		}
		PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventSending(event, this, outgoingEventHandler);
		outgoingEventHandler.queueEvent(event);
		return anaEvent;
		*/
	}
	
	/**
	 * Send an event (that IS created by this class) out/up
	 * @param event the newly created event to be send out/up
	 */
	public PanoplyAnalyzerEvent sendMyEvent(Event event, AnalyzerObject conditionEvent) {
		if (outgoingEventHandler==null){
			if (Debug.on) Debug.print(this.toString(), Debug.WARNING, OUTPUT_EVENT_HANDLER_NOT_SET);
			return null;
		}
		PanoplyAnalyzerEvent anaEvent = null;
		if (PanoplyLogger.on) anaEvent = PanoplyLogger.logPanoplyEventSending(event, this, outgoingEventHandler, conditionEvent);
		outgoingEventHandler.queueEvent(event);
		return anaEvent;
	}
}
