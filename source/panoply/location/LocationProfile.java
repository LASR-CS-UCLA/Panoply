package panoply.location;

import panoply.utils.SortedNumericVector;

public class LocationProfile {
    SortedNumericVector<Double> distribution;

    String locationName;
    double medianRssi;
    double standardDeviationRssi;

    LocationProfile(String locationName) {
	this.locationName = locationName;
	distribution = new SortedNumericVector<Double>();
    }
    
    public void addReading(long timestamp, Double rssi) {
	distribution.insert(rssi);
    }

    public void refreshProfile() {
	medianRssi = distribution.meanOfMedian();
	standardDeviationRssi = distribution.standardDeviation();
    }

    public String toString() {
	return distribution.toString();
    }
}
