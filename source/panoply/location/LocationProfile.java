package panoply.location;

import java.io.BufferedWriter;

import java.util.HashMap;

import panoply.utils.debug.Debug;
import panoply.utils.SortedNumericVector;

public class LocationProfile {
    final static String ModuleName = "LocationProfile";

    SortedNumericVector<Double> distribution;
    HashMap<Long,Double> measurements;

    String locationName;
    double medianRssi;
    double standardDeviationRssi;

    LocationProfile(String locationName) {
	this.locationName = locationName;
	distribution = new SortedNumericVector<Double>();
	measurements = new HashMap<Long,Double>();
    }
    
    public void addReading(long timestamp, Double rssi) {
	int position;

	position = distribution.insert(rssi);

	if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
				   "Inserted into position: " + position +
				   ".  distribution contains: " +
				   distribution.size() + " elements.");

	measurements.put(timestamp,rssi);
    }

    public void refreshProfile() {
	medianRssi = distribution.meanOfMedian();
	standardDeviationRssi = distribution.standardDeviation();
    }

    public void toFile(BufferedWriter bw) {
	assert distribution.size() == measurements.size();

	for(Long timestamp : measurements.keySet()) {
	    try {
		bw.write(timestamp + "\t" +
			 measurements.get(timestamp) + "\t" +
			 locationName + "\n");
	    } catch(Exception e) {
		e.printStackTrace();
	    }
	}

    }

    public String toString() {
	return distribution.toString();
    }

    public double voteOn(double rssi) {
	if(standardDeviationRssi == 0) {
	    if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO,
				       "Standard Deviation is zero.\n" +
				       "\trssi:\t" + rssi +
				       "\n\tmedian:\t" + medianRssi);
	    return rssi == medianRssi ? 1 : 0;
	}
	if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
				   "");
	return 1.0 / Math.exp(Math.abs(rssi-medianRssi) / standardDeviationRssi);
    }

    public double getMedian() {
	return distribution.meanOfMedian();
    }
}
