package panoply.utils;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * 
 * @author kfe
 **/

public class GiniCoefficient {
    List vallist;
    Object array[];
    
    /** 
     *  The list constructor takes an arbitrary List and uses it as the storage container for the data samples. 
     *  Combined with Lists such as the TimeWindowedList, the Statistics object can be used to calculate moving
     *  statistical values over time.  
     * 
     **/
    public GiniCoefficient(List l) {
        vallist = l;
    }
   
    
    /** 
     *  Base constructor uses a simple ArrayList to store values.
     **/
    
    public GiniCoefficient() {
        vallist = new ArrayList();
    }
    
    public double getCoef() throws StatisticsException {
		double result = 0;
		array = vallist.toArray();
		int sampleSize = array.length;
		if(sampleSize == 0) return 0;
		double average = average();
		double sum = sum();
		
		if(average == 0 && sum == 0) return 0;
		
		for(int i = 0;i<sampleSize;i++)
			for(int j = 0;j<sampleSize;j++)
				result+=Math.abs((Double) array[i] - (Double) array[j]);
		
		result = result/(2*sampleSize*sampleSize*average);
		
		return result;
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

	public double sum() {
	    double result = 0;
		
        Object[] sumarray = vallist.toArray();
        int size = sumarray.length;
		
        for(int i = 0; i<size; i++) { 
            result += ((Double) sumarray[i]).doubleValue();
        }
        
        
        return result;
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
	public ArrayList<Double> getContent() {
		Object dArray[] = vallist.toArray();
		ArrayList<Double> arrayList = new ArrayList<Double>();
		for(int i = 0; i < dArray.length; i++) {
			arrayList.add((Double)dArray[i]);
		}
		return arrayList;
	}
}

