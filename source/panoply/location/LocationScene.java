package panoply.location;

import java.util.HashMap;
import java.util.Set;

public class LocationScene {
    HashMap<String,AccessPoint> accessPoints;
    
    LocationScene(String location) {
	accessPoints = new HashMap<String,AccessPoint>();
    }

    public void put(String mac, AccessPoint ap) {
	accessPoints.put(mac, ap);
    }

    public Set<String> getMacs() {
	return accessPoints.keySet();
    }
}
