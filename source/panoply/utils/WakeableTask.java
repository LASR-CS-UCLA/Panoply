package panoply.utils;

import panoply.event.Event;
import analyzer.object.AnalyzerObject;
import analyzer.object.DefaultStatelessAnalyzerObject;

public abstract class WakeableTask extends DefaultStatelessAnalyzerObject{
	// NAM NGUYEN - for PanoplyLogger
	AnalyzerObject causingEvent = null;			
	public AnalyzerObject getCausingEvent(){return causingEvent;}
	public void setCausingEvent(AnalyzerObject causingevent){ causingEvent = causingevent;}
	
	public abstract void waken();
}
