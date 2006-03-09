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

	if(Debug.on && measurements.containsKey(timestamp))
	    Debug.println(ModuleName, Debug.INFO,
			  "Measurements already contains an entry for time " +
			  timestamp + ". Clobbering...");
	measurements.put(timestamp,rssi);
    }

    public void refreshProfile() {
	medianRssi = distribution.meanOfMedian();
	standardDeviationRssi = distribution.standardDeviation();
    }

    public void toFile(BufferedWriter bw) {
	if(Debug.on && distribution.size() == measurements.size())
	    Debug.println(ModuleName, Debug.WARNING,
			  "Distribution size does not match number of " +
			  "measurements.  Some measurements have been " +
			  "clobbered.");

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

    public double stdDevsFromMedian(double rssi) {
	if(standardDeviationRssi == 0) {
	    if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO,
				       "Standard Deviation is zero.\n" +
				       "\trssi:\t" + rssi +
				       "\n\tmedian:\t" + medianRssi);
	    return rssi == medianRssi ? 1 : 0;
	}
	
	return Math.abs(rssi-medianRssi) / standardDeviationRssi;
    }

    void printStats() {
	System.out.println("Median: " + distribution.median() +
			   "\tMean: " +
			   Math.round(distribution.mean()*100)/100.0 +
			   "\tMOfM: " + distribution.meanOfMedian() +
			   "\tSize: " +
			   Math.round(distribution.size()*100)/100.0 + 
			   "\tStdDev: " +
			   Math.round(distribution.standardDeviation()*100)/100.0);
    }

    /*    public double stdDevsFromMean(double rssi) {
	if(standardDeviationRssi == 0) {
	    if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO,
				       "Standard Deviation is zero.\n" +
				       "\trssi:\t" + rssi +
				       "\n\tmedian:\t" + medianRssi);
	    return rssi == meanRssi ? 1 : 0;
	}
	
	return Math.abs(rssi-meanRssi) / standardDeviationRssi;
	}*/

    public double voteOn(double rssi) {
	return 1.0 / Math.exp(stdDevsFromMedian(rssi));
    }

    public double getMedian() {
	return distribution.meanOfMedian();
    }
}
