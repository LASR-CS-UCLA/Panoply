package panoply.utils;

import java.util.ArrayList;
import java.util.List;

/**
 * Statistics is a statistics container intended to hold a collection of integer, long, or double values and perform
 * basic statistical operations.
 * 
 * @author kfe
 **/

public class Statistics {
    List vallist;
    
    public Statistics(List l) {
        vallist = l;
    }
    
    public Statistics() {
        vallist = new ArrayList();
    }
    
    Object array[];
    public void add(double d) {
        System.out.println("Statistics: registering double value " + d);
        vallist.add(new Double(d));
    }
    
    public void add(int i) {
        System.out.println("Statistics: registering int value " + i);
        vallist.add(new Double(i));
    }
    
    public void add(long l) {
       System.out.println("Statistics: registering long value " + l);
       vallist.add(new Double(l));
    }
    
    public double average() throws StatisticsException { 
        double result = 0;
        double total = 0;
        array = vallist.toArray();
        int size = array.length;
        if(size<1) throw new StatisticsException("Average undefined for zero samples");
        for(int i = 0; i<size; i++) 
            total += ((Double) array[i]).doubleValue();
        
        result = total/size;
        return result;
    }
    
    //returns -1 when standard deviation is undefined
    public double stdev() throws StatisticsException {
        double result = 0d;
        double mean = average();
        double diffSquared = 0d;
        double totalDiffSquared = 0d;
        int size = vallist.size();
        array = vallist.toArray();
        
        if(size<=1) {
            System.out.println("Statistics: throwing exception");
            throw new StatisticsException("Standard Deviation undefined for one or fewer samples");
        }
        for(int i = 0; i<size; i++) {
            diffSquared = ((Double) array[i]).doubleValue() - mean;
            diffSquared *= diffSquared;
            totalDiffSquared += diffSquared;
        }
        result = totalDiffSquared / (size-1);
        result = Math.sqrt(result);
        return result;
    }
   
}
