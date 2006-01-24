package panoply.event;

public class CacheEvent extends Event {

    public CacheEvent() {
        super();
        this.type.val = EventType.CACHE;
    }

    public CacheEvent(Event evt) {
        super();
        this.type.val = EventType.CACHE;
        this.setAttachment(evt);
    }
}
