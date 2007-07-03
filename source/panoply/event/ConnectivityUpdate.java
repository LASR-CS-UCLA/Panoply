package panoply.event;

import java.io.Serializable;

public class ConnectivityUpdate extends Event implements Serializable {
    int count = 0;
	boolean infrastructure = true;
	
	public ConnectivityUpdate(EventSubType subType, boolean isInfra) {
        super();
        this.type.val = EventType.CONNECTIVITY;
        this.subType.val = EventSubType.UPDATE;
        this.attachment = subType;
		infrastructure = isInfra;
    }
	
	public ConnectivityUpdate(EventSubType subType, int cnt, boolean isInfra) {
	  this(subType, isInfra);
	  this.count = cnt;
	}

	public int getCount() {
		return count;
	}
	@Override
	public String toString() {
		return super.toString()+": " + attachment + " isInfra: " + infrastructure;
	}

	public boolean isInfrastructure() {
		return infrastructure;
	}
}
