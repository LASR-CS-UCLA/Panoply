package panoply.event;

public class StateEvent extends Event {
	boolean usesnamespace = false;
    public StateEvent() {
		super();
        type =    new EventType(EventType.STATE);
        }
    
        public StateEvent(String key) {
        super();
        type =    new EventType(EventType.STATE);
        subType = new EventSubType(EventSubType.REQUEST);
        attachment = key;
        paired = true;
    }

		public StateEvent(String key, String ns) {
			super();
	        type =    new EventType(EventType.STATE);
	        subType = new EventSubType(EventSubType.REQUEST);
	        attachment = new String[] {key,ns};
	        paired = true;
			usesnamespace = true;
		}
    public StateEvent(Event evt, String[] attrvalpair) {
        super();
        type =    new EventType(EventType.STATE);
        subType = new EventSubType(EventSubType.RESPONSE);
        attachment = attrvalpair;
        paired = true;
        //responding to Event evt
    }
    
    public StateEvent(String[] attrvalpair) {
        super();
        type =    new EventType(EventType.STATE);
        subType = new EventSubType(EventSubType.UPDATE);
        attachment = attrvalpair;
		if(attrvalpair.length>2) usesnamespace = true;
    }

    public boolean usesNamespace() {
		return usesnamespace;
    }
    public static Event generateStateResponse(Event evt, String[] resp) {
        StateEvent se = new StateEvent(evt, resp); //response event
        
        if(evt.getPath().size()>1) { //event made multiple hops
            evt.resetVisit();
        }
            return new DirectedEvent(evt,se);
    }
}
