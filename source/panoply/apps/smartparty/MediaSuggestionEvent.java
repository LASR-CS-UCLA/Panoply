package panoply.apps.smartparty;


import java.util.Hashtable;
import panoply.event.Event;
import panoply.event.EventSubType;
import panoply.event.EventType;

public class MediaSuggestionEvent extends Event {
	
	public MediaSuggestionEvent(Hashtable history, int type) {
	setType(EventType.APPLICATION);
	setSubType(EventSubType.REQUEST);
	setUserType(SmartPartyConstants.mediaSuggestion);
	setAttachment(history);

	}
	
	public MediaSuggestionEvent(MediaHistory history, int type) {
	setType(EventType.APPLICATION);
	setSubType(EventSubType.REQUEST);
	setUserType(SmartPartyConstants.mediaSuggestion);
	setAttachment(history);

	}
}
