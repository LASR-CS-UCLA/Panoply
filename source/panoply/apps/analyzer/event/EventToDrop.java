package panoply.apps.analyzer.event;

import java.io.*;
import java.util.*;
import analyzer.*;
import analyzer.event.*;
import analyzer.gui.DataComponent;
import analyzer.gui.UIComponent;
import analyzer.object.AnalyzerObject;
import analyzer.object.AnalyzerObjectHelper;
import analyzer.object.AnalyzerObjectType;
import panoply.event.*;
import panoply.security.UniqueID;

public class EventToDrop implements Serializable{
	/**
	 * 
	 */
	private static final long serialVersionUID = -4525061933379737383L;
	
	AnalyzerEventConditionMask analyzerEventMask = null;
	DataComponent maskDataComponent = null;
    protected UniqueID uid = null;
	
	public EventToDrop(AnalyzerEventConditionMask anaevtmsk){
		analyzerEventMask = anaevtmsk;
		uid = new UniqueID();
	}
	
	public UniqueID getUniqueID(){
		return uid;
	}
	
	public boolean isMatched(Event evt, AnalyzerObject sender, AnalyzerObject receiver){
		if (maskDataComponent==null) return false;
		for (int i=0; i<maskDataComponent.getSubComponentCount(); i++){
			DataComponent subcomp = maskDataComponent.getSubComponent(i);
			if (subcomp.getRawValue()==null) continue;
			if (AnalyzerEvent.UI_ID_ANA_EVT_TYPE.getName().equals(subcomp.getName())){
				AnalyzerEventType eventtype = PanoplyAnalyzerEventTypes.getPanoplyAnalyzerEventType(evt);
				if (eventtype==null) return false;
				if (!subcomp.getRawValue().equals(eventtype.toString())) return false;
			} else if (AnalyzerEvent.UI_ID_SENDER.getName().equals(subcomp.getName())){
				/*
				DataComponent sendertypecomp = subcomp.findFirstSubComponent(AnalyzerObjectHelper.UI_ID_ANA_OBJ_TYPE);
				if (sendertypecomp!=null){
					AnalyzerObjectType anaobjtyp = sender.getAnalyzerObjectType();
					if (anaobjtyp==null) return false;
					if (!anaobjtyp.toString().equals(sendertypecomp.getRawValue())) return false;
				}*/
				return false;
			} else if (AnalyzerEvent.UI_ID_RECEIVER.getName().equals(subcomp.getName())){
				/*
				DataComponent receivertypecomp = subcomp.findFirstSubComponent(AnalyzerObjectHelper.UI_ID_ANA_OBJ_TYPE);
				if (receivertypecomp!=null){
					AnalyzerObjectType anaobjtyp = receiver.getAnalyzerObjectType();
					if (anaobjtyp==null) return false;
					if (!anaobjtyp.toString().equals(receivertypecomp.getRawValue())) return false;
				}
				*/
				return false;
			}
		}
		return true;
	}
	
	public static boolean match(Vector<EventToDrop> event2droplst, Event evt,
			AnalyzerObject sender, AnalyzerObject receiver){
		if (event2droplst==null) return false;
		for (int i=0; i<event2droplst.size(); i++){
			EventToDrop evt2drop = event2droplst.get(i);
			if (evt2drop.isMatched(evt, sender, receiver)) return true;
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
		
		if (analyzerEventMask!=evt2drop.analyzerEventMask) return false;
		
		return AnalyzerEventMask.isDuplicateMask(maskDataComponent, evt2drop.maskDataComponent);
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
