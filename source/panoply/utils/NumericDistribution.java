package panoply.utils;

import java.lang.Number;

import java.util.Map;

import panoply.utils.debug.Debug;
import panoply.utils.Distribution;

public class NumericDistribution<N extends Number & Comparable<N>> extends
			        Distribution<N> {
    final static String ModuleName = "NumericDistribution";
    
    public double sum() {
	double sum = 0;
	
	for(Map.Entry<N,Integer> entry : entrySet())
	    sum = entry.getValue() * entry.getKey().doubleValue();
	
	return sum;
    }

    public double mean() {
	return sum() / (double) size();
    }

    public Double meanOfMedian() {
	double a = itemAt(size() / 2).doubleValue();
	double b = itemAt(size() / 2 + size() % 2 - 1).doubleValue();
	return new Double((a + b) / 2.0);
    }

    public double standardDeviation() {
	if(size() < 2) {
	    if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO,
				       "number of elements is less than 2. " +
				       "standard deviation is 0.");
	    return 0;
	}
	if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
				   "Computing standard deviation...");
	
	double mean = mean();
	double sumSquaredError = 0;
	
	for(Map.Entry<N,Integer> entry : entrySet()) {
	    sumSquaredError += entry.getValue() *
		Math.pow(mean - entry.getKey().doubleValue(), 2);
	}

	return Math.sqrt(sumSquaredError / (double)(size() - 1));
    }
}
