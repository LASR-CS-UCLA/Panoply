package panoply.utils;

import panoply.event.Event;
import analyzer.object.DefaultStatelessAnalyzerObject;

public abstract class WakeableTask extends DefaultStatelessAnalyzerObject{
	// NAM NGUYEN - for PanoplyLogger
	Event causingEvent = null;			
	public Event getCausingEvent(){return causingEvent;}
	public void setCausingEvent(Event causingevent){ causingEvent = causingevent;}
	
	public abstract void waken();
}
