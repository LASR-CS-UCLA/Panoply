package panoply.event;

public class ConnectivityUpdate extends Event {
    public ConnectivityUpdate(Event.EventSubType subType) {
        super();
        this.type = Event.EventType.EXTERNAL;
        this.subType = Event.EventSubType.UPDATE;
        this.attachment = subType;
    }
}
