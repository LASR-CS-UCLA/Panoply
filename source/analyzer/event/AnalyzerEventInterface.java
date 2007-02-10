package analyzer.event;

/*
 * 
 * All application event needed to be wrapped inside AnalyzerEvent
 * must implements this interface: 
 * 		PanoplyAnalyzerEventTypes
 * 		Event
 *  
 */

import analyzer.AnalyzerObjectState;

public interface AnalyzerEventInterface {
	
	/**
	 * Generate an AnalyzerEvent
	 * @param creator
	 * @param sender
	 * @param receiver
	 * @param finalReceiver
	 * @param eventstatus:		(send/receive/queue, ...) those constants defined in AnalyzerEvent
	 */
	public AnalyzerEvent createAnalyzerEvent(
					Object creator, 
					Object sender, 
					Object receiver,
					Object finalReceiver,
					long eventstatus				// status defined in AnalyzerEvent.EVENTSTATUS_????
					);
	
	/*
	public AnalyzerObjectState getEventState();
	public void setEventState(AnalyzerObjectState newState);
	*/
}
