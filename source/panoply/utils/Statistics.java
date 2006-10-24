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
    Object array[];
    
    /** 
     *  The list constructor takes an arbitrary List and uses it as the storage container for the data samples. 
     *  Combined with Lists such as the TimeWindowedList, the Statistics object can be used to calculate moving
     *  statistical values over time.  
     * 
     **/
    public Statistics(List l) {
        vallist = l;
    }
   
    
    /** 
     *  Base constructor uses a simple ArrayList to store values.
     **/
    
    public Statistics() {
        vallist = new ArrayList();
    }
    
    
    public void add(double d) {
        vallist.add(new Double(d));
    }
    
    public void add(int i) {
        vallist.add(new Double(i));
    }
    
    public void add(long l) {
       vallist.add(new Double(l));
    }
    
    public static double average(float []farray) throws StatisticsException { 
        double result = 0;
        double total = 0;
        int size = farray.length;
        if(size<1) throw new StatisticsException("Average undefined for zero samples");
        for(int i = 0; i<size; i++) 
            total += (farray[i]);
        
        result = total/size;
        return result;
    }

	public double min() throws StatisticsException {
	    double result = 0;
        double min = 0;
        array = vallist.toArray();
        int size = array.length;
        if(size<1) throw new StatisticsException("Min undefined for zero samples");
		min = ((Double) array[0]).doubleValue();
		
        for(int i = 0; i<size; i++) { 
            result = ((Double) array[i]).doubleValue();
			if(result<min) min = result;
        }
        
        
        return min;
	}
	
	
	public double max() throws StatisticsException {
	    double result = 0;
        double max = 0;
        array = vallist.toArray();
        int size = array.length;
        if(size<1) throw new StatisticsException("Max undefined for zero samples");
		max = ((Double) array[0]).doubleValue();
		
        for(int i = 0; i<size; i++) { 
            result = ((Double) array[i]).doubleValue();
			if(result>max) max = result;
        }
        
        
        return max;
		
		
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
    public static double stdev(float []farray) throws StatisticsException {
        double result = 0d;
        double mean = average(farray);
        double diffSquared = 0d;
        double totalDiffSquared = 0d;
        
        int size = farray.length;
        
        if(size<=1) {
            throw new StatisticsException("Standard Deviation undefined for one or fewer samples");
        }
        for(int i = 0; i<size; i++) {
            diffSquared = farray[i] - mean;
            diffSquared *= diffSquared;
            totalDiffSquared += diffSquared;
        }
        result = totalDiffSquared / (size-1);
        result = Math.sqrt(result);
        return result;
    }

	//returns -1 when standard deviation is undefined
    public double stdev() throws StatisticsException {
        double result = 0d;
        double mean = average();
        double diffSquared = 0d;
        double totalDiffSquared = 0d;
        
        array = vallist.toArray();
        int size = array.length;
        
        if(size<=1) {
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
   
    public int samples() {
        int size = vallist.toArray().length;
        return size;
    }
}
