package panoply.utils;

import java.lang.Number;
import java.lang.Double;

import java.util.Iterator;

import panoply.utils.SortedVector;

public class SortedNumericVector<N extends Number & Comparable<N>> extends 
				SortedVector<N> {
    
    public N median() {
	return elementAt(size() / 2);
    }
    
    public Double meanOfMedian() {
	double a = elementAt(size() / 2).doubleValue();
	double b = elementAt(size() / 2 + size() % 2 - 1).doubleValue();
	return new Double((a + b) / 2.0);
    }

    public double sum() {
	double sum = 0;
	Iterator<N> i = iterator();
	
	while(i.hasNext()) {
	    sum += i.next().doubleValue();
	}
	return sum;
    }

    public double mean() {
	return sum() / (double) size();
    }

    public double standardDeviation() {
	if(size() < 2)
	    return 0;
	
	double mean = mean();
	double sumSquaredError = 0;

	Iterator<N> i = iterator();
	while(i.hasNext()) {
	    sumSquaredError += Math.pow(mean - i.next().doubleValue(), 2);
	}
	return Math.sqrt(sumSquaredError / (size() - 1.0));
    }
    
}
