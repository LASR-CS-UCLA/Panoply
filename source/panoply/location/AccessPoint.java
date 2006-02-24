package panoply.location;

import java.io.BufferedWriter;
import java.io.IOException;

import java.util.HashMap;

public class AccessPoint {
    String mac;
    
    HashMap<String,LocationProfile> locations;

    AccessPoint(String mac) {
	this.mac = mac;
	locations = new HashMap<String,LocationProfile>();
    }
    
    void addReading(long timestamp, Double rssi, String location) {
	LocationProfile lp = locations.get(location);
	
	if(lp == null) {
	    lp = new LocationProfile(location);
	    locations.put(location, lp);
	}
	
	lp.addReading(timestamp, rssi);
    }

    void toFile(BufferedWriter bw) throws IOException {
	for(LocationProfile lp : locations.values()) {
	    lp.toFile(bw);
	}
	bw.close();
    }

    public boolean containsLocation(String location) {
	return locations.containsKey(location);
    }

    public LocationProfile getLocationProfile(String location) {
	return locations.get(location);
    }

    public double getMedian(String location) {
	return locations.get(location).getMedian();
    }

    public void refreshProfiles() {
	for(LocationProfile lp : locations.values()) {
	    lp.refreshProfile();
	}
    }
}
