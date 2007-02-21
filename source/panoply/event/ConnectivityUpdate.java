package panoply.event;

public class ConnectivityUpdate extends Event {
    int count = 0;
	public ConnectivityUpdate(EventSubType subType) {
        super();
        this.type.val = EventType.EXTERNAL;
        this.subType.val = EventSubType.UPDATE;
        this.attachment = subType;
    }
	
	public ConnectivityUpdate(EventSubType subType, int cnt) {
	  this(subType);
	  this.count = cnt;
	}

	public int getCount() {
		return count;
	}
}
