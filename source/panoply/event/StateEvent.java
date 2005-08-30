package panoply.event;

public class StateEvent extends Event {

    public StateEvent() {
        super();
        type =    new EventType(EventType.STATE);
        }
    
        public StateEvent(String key) {
        super();
        type =    new EventType(EventType.STATE);
        subType = new EventSubType(EventSubType.REQUEST);
        attachment = key;
    }
    
    public StateEvent(Event evt, String[] attrvalpair) {
        super();
        type =    new EventType(EventType.STATE);
        subType = new EventSubType(EventSubType.RESPONSE);
        attachment = attrvalpair;
        //responding to Event evt
    }
    
    public StateEvent(String[] attrvalpair) {
        super();
        type =    new EventType(EventType.STATE);
        subType = new EventSubType(EventSubType.UPDATE);
        attachment = attrvalpair;
    }

    
    public static StateEvent generateStateResponse(Event evt, String val) {
        StateEvent se = new StateEvent();
        se.subType = new EventSubType(EventSubType.UPDATE);
        if(evt.getPath().size()>1) { //event made multiple hops
            
        }
        return se;
    }
}
