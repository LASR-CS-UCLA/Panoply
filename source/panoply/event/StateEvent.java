package panoply.event;

public class StateEvent extends Event {
	
	boolean usesnamespace = false; 
    
	public StateEvent() {
		super();
        type =    new EventType(EventType.STATE);
        }
    
		/**
		 * Request a state variable, with no specified namespace.
		 * @param key
		 */
        public StateEvent(String key) {
        super();
        type =    new EventType(EventType.STATE);
        subType = new EventSubType(EventSubType.REQUEST);
        attachment = key;
        paired = true;
    }
		
		/**
		 * Request a state variable from a specified namespace.
		 * @param key
		 * @param ns
		 */
		public StateEvent(String key, String ns) {
			super();
	        type =    new EventType(EventType.STATE);
	        subType = new EventSubType(EventSubType.REQUEST);
	        attachment = new String[] {key,ns};
	        paired = true;
			usesnamespace = true;
		}
	    
		
		/**
		 * incomplete
		 * @param evt
		 * @param attrvalpair
		 */
		public StateEvent(Event evt, String[] attrvalpair) {
	        super();
	        type =    new EventType(EventType.STATE);
	        subType = new EventSubType(EventSubType.RESPONSE);
	        attachment = attrvalpair;
	        paired = true;
	    }
    
		/**
		 * Set an AV pair, in an optional namespace
		 * @param attrvalpair
		 */
    public StateEvent(String[] attrvalpair) {
        super();
        type =    new EventType(EventType.STATE);
        subType = new EventSubType(EventSubType.UPDATE);
        attachment = attrvalpair;
		if(attrvalpair.length>2) usesnamespace = true;
    }

    /**
     * Set an AV pair, in an optional namespace
     * @param attrvalpair
     */
    public StateEvent(StateEvent st) {
        super();
        type =    new EventType(EventType.STATE);
        subType = new EventSubType(EventSubType.CACHE);
        attachment = st;
}

	/**
	 * Does this StateEvent reference a namespace?
	 * If so, requests/updates are relative to the specified NS
	 * 
	 * @return
	 */
    public boolean usesNamespace() {
		return usesnamespace;
    }
    public static Event generateStateResponse(Event evt, String[] resp) {
        StateEvent se = new StateEvent(evt, resp); //response event
        if(resp.length>2) se.usesnamespace = true;
        if(evt.getPath().size()>1) { //event made multiple hops
            evt.resetVisit();
        }
            return new DirectedEvent(evt,se);
    }
}
