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
    
    public void add(List l) {
    	vallist.addAll(l);
    }
    
   public List getData() {
	   return vallist;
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
	
	
	public double sum() {
	    double result = 0;
		
        Object[] sumarray = vallist.toArray();
        int size = sumarray.length;
		
        for(int i = 0; i<size; i++) { 
            result += ((Double) sumarray[i]).doubleValue();
        }
        
        
        return result;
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
	
	public double twentyFifthQuartile() throws StatisticsException {
		double result = 0;
        double total = 0;
        Object medianarray[] = vallist.toArray();
        int size = medianarray.length;
		SortedVector<Double> entries = new SortedVector<Double>();
		for(int i = 0; i<size; i++)
			entries.add(new Double((Double) medianarray[i]));
		
        if(size<1) throw new StatisticsException("i.q.r. undefined for zero samples");
        
			return entries.elementAt((int) Math.floor(size/4));
		
	}
	
	public double seventyFifthQuartile() throws StatisticsException {
		double result = 0;
        double total = 0;
        Object medianarray[] = vallist.toArray();
        int size = medianarray.length;
		SortedVector<Double> entries = new SortedVector<Double>();
		for(int i = 0; i<size; i++)
			entries.add(new Double((Double) medianarray[i]));
		
        if(size<1) throw new StatisticsException("i.q.r. undefined for zero samples");
        
			return (entries.elementAt((int) Math.floor(3*size/4)));
		
	}
	
	public double interQuartileRange() throws StatisticsException {
		double result = 0;
        double total = 0;
        Object medianarray[] = vallist.toArray();
        int size = medianarray.length;
		SortedVector<Double> entries = new SortedVector<Double>();
		for(int i = 0; i<size; i++)
			entries.add(new Double((Double) medianarray[i]));
		
        if(size<1) throw new StatisticsException("i.q.r. undefined for zero samples");
        
			return (entries.elementAt((int) Math.floor(size/4)) - entries.elementAt((int) Math.floor(3*size/4)));
		
	}
	
	public double median() throws StatisticsException {
	    double result = 0;
        double total = 0;
        Object medianarray[] = vallist.toArray();
        int size = medianarray.length;
		SortedVector<Double> entries = new SortedVector<Double>();
		for(int i = 0; i<size; i++)
			entries.add(new Double((Double) medianarray[i]));
		
        if(size<1) throw new StatisticsException("Median undefined for zero samples");
        if(size%2 == 0)  {
			return (entries.elementAt((int) Math.floor(size/2)-1) + entries.elementAt((int) Math.floor(size/2))) / 2.0;
			
        } else return ( entries.elementAt((int) Math.floor(size/2)));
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
	
	public void dumpSamples() {
		Object dArray[] = vallist.toArray();
		for(int i = 0; i < dArray.length; i++)
			System.out.print((Double) dArray[i] + " ");
		System.out.println();
	}
	public static void main (String args[]) {
		Statistics stats = new Statistics();
		for(double i = 1; i<101; i++) {
			stats.add(i);
		}
		try {
			System.out.println("Stats samples : " + stats.samples());
			System.out.println("Stats average : " + stats.average());
			System.out.println("Stats median : " + stats.median());
			System.out.println("Stats i.q.r. : " + stats.interQuartileRange());
			System.out.println("Stats mean : "  + stats.average());
			System.out.println("Stats stdev : "  + stats.stdev());
			System.out.println("Stats max : "  + stats.max());
			System.out.println("Stats min : "  + stats.min());
			
		} catch (Exception e) {
			e.printStackTrace();
		}
		
	}
}

