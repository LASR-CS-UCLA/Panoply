package panoply.event;

public class ConnectivityUpdate extends Event {
    public ConnectivityUpdate(EventSubType subType) {
        super();
        this.type.val = EventType.EXTERNAL;
        this.subType.val = EventSubType.UPDATE;
        this.attachment = subType;
    }
}
