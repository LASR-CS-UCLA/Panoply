package panoply.apps.analyzer.event;

import java.io.*;
import java.util.*;
import analyzer.*;
import analyzer.event.*;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectType;
import panoply.event.*;
import panoply.security.UniqueID;

public class EventToDrop implements Serializable{
	/**
	 * 
	 */
	private static final long serialVersionUID = -4525061933379737383L;
	
	AnalyzerEventMask analyzerEventMask = null;
    protected UniqueID uid = null;
	
	public EventToDrop(AnalyzerEventMask anaevtmsk){
		analyzerEventMask = anaevtmsk;
		uid = new UniqueID();
	}
	
	public UniqueID getUniqueID(){
		return uid;
	}
	
	public boolean match(Event evt, AnalyzerObject sender, AnalyzerObject receiver){
		int[] compinds = analyzerEventMask.getComponentIndices();
		String[] compvalues = analyzerEventMask.getComponentValues();

		if ((compinds==null) || (compvalues==null)) return true;
				
		for (int i=0; i<compinds.length; i++){
			if ((compvalues[i]==null) || (compvalues[i].length()==0)) continue;
			switch (compinds[i]){
			case AnalyzerEvent.ANA_EVT_TYPE_COMPONENT_IDX:
				AnalyzerEventType eventtype = PanoplyAnalyzerEventTypes.getPanoplyAnalyzerEventType(evt);
				if (eventtype==null) return false;
				if (!compvalues[i].equals(eventtype.toString())) return false;
				break;
			case AnalyzerEvent.SENDER_TYPE_COMPONENT_IDX:
				if (sender==null) return false;
				AnalyzerObjectType anaobjtyp = sender.getAnalyzerObjectType();
				if (anaobjtyp==null) return false;
				if (!compvalues[i].equals(anaobjtyp.toString())) return false;
				break;
			case AnalyzerEvent.RECEIVER_TYPE_COMPONENT_IDX:
				if (receiver==null) return false;
				anaobjtyp = receiver.getAnalyzerObjectType();
				if (anaobjtyp==null) return false;
				if (!compvalues[i].equals(anaobjtyp.toString())) return false;
				break;
				

			/*
			case STATUS_COMPONENT_IDX:
				return getEventStatusString();
			case UID_COMPONENT_IDX:
				return getUserDefinedEventID();
			case SID_COMPONENT_IDX:
				return getSelfGeneratedEventID();
			case PRODUCER_COMPONENT_IDX:
				return getProducerID();
			case PRODUCER_TYPE_COMPONENT_IDX:
				objtyp = getProducerType();
				if (objtyp == null) return null;
				return objtyp.toString();
			case SENDER_COMPONENT_IDX:
				return getSenderID();
			case SENDER_TYPE_COMPONENT_IDX:
				objtyp = getSenderType();
				if (objtyp == null) return null;
				return objtyp.toString();
			case RECEIVER_COMPONENT_IDX:
				return getReceiverID();
			case RECEIVER_TYPE_COMPONENT_IDX:
				objtyp = getReceiverType();
				if (objtyp == null) return null;
				return objtyp.toString();
			case FINAL_RECEIVER_COMPONENT_IDX:
				return getFinalReceiverID();
			case FINAL_RECEIVER_TYPE_COMPONENT_IDX:
				objtyp = getFinalReceiverType();
				if (objtyp == null) return null;
				return objtyp.toString();
				*/
			}
		}		
		return true;
	}
	
	public static boolean match(Vector<EventToDrop> event2droplst, Event evt,
			AnalyzerObject sender, AnalyzerObject receiver){
		if (event2droplst==null) return false;
		for (int i=0; i<event2droplst.size(); i++){
			EventToDrop evt2drop = event2droplst.get(i);
			if (evt2drop.match(evt, sender, receiver)) return true;
		}
		return false;
	}
	
	public boolean equals(EventToDrop evt2drop){
		if (evt2drop==null) return false;
		return getUniqueID().equals(evt2drop.getUniqueID());
	}
	
	public boolean isSimilar(EventToDrop evt2drop){
		if (evt2drop==null) return false;
		if (equals(evt2drop)) return true;

		int[] compinds = analyzerEventMask.getComponentIndices();
		String[] compvalues = analyzerEventMask.getComponentValues();
		
		int[] compinds2 = evt2drop.analyzerEventMask.getComponentIndices();
		String[] compvalues2 = evt2drop.analyzerEventMask.getComponentValues();
		
		if ((compinds==null) || (compvalues==null)){
			if ((compinds2!=null) || (compvalues2!=null)) return false;
			return true;
		}
				
		for (int i=0; i<compvalues.length; i++){
			if (!compvalues[i].equals(compvalues2[i])) return false;
		}
		return true;
	}
	
	public static EventToDrop removeSimilar(Vector<EventToDrop> event2droplst, 
			EventToDrop evt2drop){
		if (evt2drop==null) return null;
		if (event2droplst==null) return null;
		for (int i=0; i<event2droplst.size(); i++){
			EventToDrop evt = event2droplst.get(i);
			if (evt2drop.isSimilar(evt)){
				return event2droplst.remove(i);
			}
		}
		return null;
	}
}
