package panoply.location;

import java.util.TreeMap;

import panoply.utils.debug.*;
import panoply.utils.SortedVector;

public class Measurement {
    final static String ModuleName = "Measurement";

    long timestamp;
    String location;
    TreeMap<String,Double> readingSet;
    SortedVector<String> macSet;

    Measurement(long timestamp, String location) {
	this.timestamp = timestamp;
	this.location = location;

	readingSet = new TreeMap<String,Double>();
	macSet = new SortedVector<String>();
    }
    
    void addReading(String mac, double rssi, String location) {
	assert this.location.equals(location) : this.location + ".equals(" + location + ")";
	
	if(Debug.on && readingSet.containsKey(mac))
	    Debug.println(ModuleName, Debug.WARNING,
			  "Clobbering readingSet entry for " + mac);
	
	readingSet.put(mac, rssi);
	macSet.insert(mac);
    }

    SortedVector<String> getMacSet() {
	return macSet;
    }

    TreeMap<String,Double> getReadingSet() {
	return readingSet;
    }

    long getTimestamp() {
	return timestamp;
    }

    String getLocation() {
	return location;
    }

    public String toString() {
	return "(" + timestamp + ", " + location + ", " + readingSet.toString() + macSet.toString() + ")";
    }
}
