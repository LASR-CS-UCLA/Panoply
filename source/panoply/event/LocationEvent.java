package panoply.event;

import java.util.Hashtable;

import analyzer.event.AnalyzerEvent;
import analyzer.log.AnalyzerEventParameter;

import panoply.apps.analyzer.event.ParameterName;



/*
 * Created on Oct 05, 2005
 *
 */

/**
 * @author matt
 *
 */
public class LocationEvent extends Event {
    
    Hashtable WiFiObservations;
    Hashtable WiFiModes;
    
    public LocationEvent() {
        super();
        type.val = EventType.LOCATION;
    }
    
    public LocationEvent(int subType) {
        super();
        type.val = EventType.LOCATION;
        this.subType.val = subType;
    }
    
    public LocationEvent(int subType, String[] location) {
        super();
        type.val = EventType.LOCATION;
        this.subType.val = subType;

        setAttachment(location);
    }

    public LocationEvent(int subType, Hashtable wifiobs, Hashtable wifimod, String[] location) {
        super();
        type.val = EventType.LOCATION;
        this.subType.val = subType;

        WiFiObservations = (Hashtable) wifiobs.clone();
        WiFiModes = (Hashtable) wifimod.clone();
        setAttachment(location);
    }
    
    public Hashtable getObservations()
    {
        return WiFiObservations;
    }

    public Hashtable getModes()
    {
        return WiFiModes;
    }
    
	/* (non-Javadoc)
	 * @see panoply.event.Event#addExtraParameters(panoply.apps.analyzer.event.PanoplyAnalyzerEvent)
	 */
	public void addExtraParameters(AnalyzerEvent anaevt){
		super.addExtraParameters(anaevt);
		if ((attachment!=null) && (attachment instanceof String[])){
			String[] location = (String[]) attachment;
			AnalyzerEventParameter param = new AnalyzerEventParameter(ParameterName.LocLocationName, location[0]);
			anaevt.addEventParameter(param);
			param = new AnalyzerEventParameter(ParameterName.LocESSID, location[1]);
			anaevt.addEventParameter(param);
			param = new AnalyzerEventParameter(ParameterName.LocDBName, location[2]);
			anaevt.addEventParameter(param);
			param = new AnalyzerEventParameter(ParameterName.LocGateway, location[3]);
			anaevt.addEventParameter(param);
		}
	}	

}
