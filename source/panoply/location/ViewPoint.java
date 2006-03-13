package panoply.location;

import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Vector;

import panoply.utils.SortedVector;
import panoply.utils.SparseMatrix;

public class ViewPoint {
    Vector<Long> timestamps;
    SortedVector<String> macs;

    TreeMap<SortedVector<String>,SparseMatrix<TreeMap<String,Integer>>> matrices;
    
    ViewPoint() {
	timestamps = new Vector<Long>();
    }
    
    ViewPoint(SortedVector<String> macs) {
	this.macs = macs;
	timestamps = new Vector<Long>();

	matrices = new TreeMap<SortedVector<String>,SparseMatrix<TreeMap<String,Integer>>>();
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
	}
	
	
	//TODO: FINISH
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
}
