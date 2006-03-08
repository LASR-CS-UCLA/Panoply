package panoply.utils;

import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import panoply.utils.debug.*;

public class Distribution<K extends Comparable<K>> extends TreeMap<K,Integer> {
    final static String ModuleName = "Distribution";
    private int numInserts;

    public Distribution() {
	super();
	numInserts = 0;
    }

    @Override public int size() {
	return numInserts;
    }

    public int numItems() {
	return super.size();
    }

    public void insert(K item) {
	++numInserts;

	if(containsKey(item))
	    put(item, 1 + get(item));
        else
	    put(item, 1);
    }
    
    public K itemAt(int position) {
	Iterator<Map.Entry<K,Integer>> i = entrySet().iterator();

	if(!i.hasNext())
	    return null;
	
	Map.Entry<K,Integer> entry = i.next();
	
	while(i.hasNext() && position >= entry.getValue()) {
	    position -= entry.getValue();
	    entry = i.next();
	}
	
	assert entry.getValue() > position : "entry.getValue() > position";

	return entry.getKey();	
    }

    public K median() {
	return itemAt(size() / 2);
    }
}
