package panoply.location;

import java.lang.Boolean;
import java.lang.Integer;

import java.util.HashMap;

import panoply.utils.debug.*;

public class SemanticSignalRange {
    double rangeMax;
    double rangeMin;
    int rangeMedian;
    int rangeMean;
    
    HashMap<Double,Integer> distribution;
    HashMap<Double,Boolean> inSemanticRange;
    int measurements;
    
    String mac;
    String location;

    public void init() {
	distribution = new HashMap<Double,Integer>();
	inSemanticRange = new HashMap<Double,Boolean>();
	measurements = 0;	
    }

    public SemanticSignalRange() {
	init();
    }

    public SemanticSignalRange(String mac, String location) {
	this.mac = mac;
	this.location = location;
	init();
    }

    public double voteOn(int signalStrength) {
	//	if(Debug.on) Debug.println("signalStrength is: " + signalStrength);

	if(signalStrength < rangeMin || signalStrength > rangeMax) {
	    //  if(Debug.on) Debug.println("Returning -1");
	    return 0.1;
	}
	
	//	if(Debug.on) Debug.println("Returning 1");
	return 1;
    }

    public void addReading(double signalStrength) {
	incrementDistribution(signalStrength);

	if(rangeMin > signalStrength)
	    rangeMin = signalStrength;

	if(rangeMax < signalStrength)
	    rangeMax = signalStrength;
    }

    public void incrementDistribution(double signalStrength) {
	if(!distribution.containsKey(signalStrength)) {
	    distribution.put(signalStrength, 1);
	    return;
	}
	distribution.put(signalStrength, distribution.get(signalStrength) + 1);
    }
}
