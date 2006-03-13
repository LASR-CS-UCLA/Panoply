package panoply.location;

import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Vector;

import panoply.utils.SortedVector;
import panoply.utils.SparseMatrix;

import panoply.utils.debug.*;

public class ViewPoint {
    final static String ModuleName = "ViewPoint";

    Vector<Long> timestamps;
    SortedVector<String> macs;

    TreeMap<SortedVector<String>,SparseMatrix<TreeMap<String,Integer>>> matrices;
    //    TreeMap<SortedVector<String>,Double> weight;
    
    ViewPoint() {
	timestamps = new Vector<Long>();
    }
    
    ViewPoint(SortedVector<String> macs) {
	this.macs = macs;
	timestamps = new Vector<Long>();

	matrices = new TreeMap<SortedVector<String>,SparseMatrix<TreeMap<String,Integer>>>();
	//	weight = new TreeMap<SortedVector<String>,Double>();
	
	for(SortedVector<String> pair : allPairs(macs))
	    matrices.put(pair, new SparseMatrix<TreeMap<String,Integer>>());
    }
    
    void addReadingSet(long timestamp, TreeMap readingSet, String location) {
	timestamps.add(timestamp);
	int row, col;

	// assert macs.size() == readingSet.size();
	for(SortedVector<String> sv : matrices.keySet()) {
	    row = (Integer) readingSet.get(sv.get(0));
	    col = (Integer) readingSet.get(sv.get(1));
	    
	    updateMatrix(sv, row, col, location);
	    //	    updateWeight(sv);
	}
    }

    TreeSet<SortedVector<String>> allPairs(SortedVector<String> macs) {
	SortedVector<String> sv;
	TreeSet<SortedVector<String>> pairs;
	pairs = new TreeSet<SortedVector<String>>();

	for(int i = 0; i < macs.size(); ++i) {
	    for(int j = i+1; j < macs.size(); ++j) {
		sv = new SortedVector<String>();
		sv.insert(macs.get(i));
		sv.insert(macs.get(j));
		pairs.add(sv);
	    }
	}
	return pairs;
    }

    
    void updateMatrix(SortedVector<String> sv,
		      int row, int col, String location) {
	TreeMap<String,Integer> entry = matrices.get(sv).modify(row, col);
	int magnituge = 1;

	if(entry.containsKey(location)) {
	    magnituge += entry.get(location);
	}
	entry.put(location, magnituge);
    }

    TreeMap<String,Double> getPairProbs(TreeMap<String,Double> readings) {
	TreeMap<String,Double> probabilties = new TreeMap<String,Double>();
	SortedVector<String> sv = new SortedVector<String>();

	for(String mac : readings.keySet())
	    sv.insert(mac);

	int row = readings.get(sv.get(0)).intValue();
	int col = readings.get(sv.get(1)).intValue();
	
	TreeMap<String,Integer> entry = matrices.get(sv).get(row, col);
	
	if(entry == null) {
	    probabilties.put("TheVoid", 1.0);
	    return probabilties;
	}

	double totalReadings = 0;
	for(Integer i : entry.values())
	    totalReadings += i;
	
	for(String location : entry.keySet())
	    probabilties.put(location, entry.get(location) / totalReadings);
	
	return probabilties;
    }

    TreeMap<String,Double> checkReadingSet(TreeMap<String,Double> readingSet) {
	TreeMap<String,Double> probabilties = new TreeMap<String,Double>();
	SortedVector<String> macs = new SortedVector<String>();
	TreeMap<String,Double> pair = new TreeMap<String,Double>();

	for(String mac : readingSet.keySet())
	    macs.insert(mac);
	
	double total = 0;
	for(SortedVector<String> sv : allPairs(macs)) {
	    pair.clear();
	    for(String mac : sv)
		pair.put(mac, readingSet.get(mac));
	    			   
	    probabilties = addProbs(probabilties, getPairProbs(pair));
	    ++total;
	}
	
	return avgProbs(probabilties, total);
    }

    TreeMap<String,Double> addProbs(TreeMap<String,Double> probs1,
				    TreeMap<String,Double> probs2) {
	TreeMap<String,Double> probs = new TreeMap<String,Double>();
	
	assert probs1.keySet().equals(probs2.keySet());

	for(String location : probs1.keySet()) {
	    probs.put(location, probs1.get(location) + probs2.get(location));
	    if(Debug.on) Debug.println(ModuleName, Debug.DETAIL,
				       "Adding " + probs1.get(location) +
				       " and " + probs2.get(location) + 
				       "for location: " + location);
	}
	
	return probs;
    }

    TreeMap<String,Double> avgProbs(TreeMap<String,Double> probs, double total) {
	TreeMap<String,Double> avgProbs = new TreeMap<String,Double>();

	for(String location : probs.keySet())
	    avgProbs.put(location, probs.get(location) / total);

	return avgProbs;
    }
}
