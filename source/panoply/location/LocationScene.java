package panoply.location;

import java.util.HashMap;
import java.util.Set;

public class LocationScene {
    String location;
    HashMap<String,AccessPoint> accessPoints;
    
    LocationScene(String location) {
	this.location = location;
	accessPoints = new HashMap<String,AccessPoint>();
    }

    public void put(String mac, AccessPoint ap) {
	accessPoints.put(mac, ap);
    }

    public Set<String> getMacs() {
	return accessPoints.keySet();
    }

    void printStats() {
	for(String mac: getMacs()){
	    assert accessPoints.containsKey(mac);
	    accessPoints.get(mac).printStats(location);
	}
    }
}
