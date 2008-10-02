package panoply.event;

import java.util.Vector;

public class CacheEvent extends Event {

    public CacheEvent() {
        super();
        this.type.val = EventType.CACHE;
    }

    public CacheEvent(Vector evt) {
        super();
        this.type.val = EventType.CACHE;
        this.setAttachment(evt);
    }
}
