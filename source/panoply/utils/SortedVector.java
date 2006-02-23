package panoply.utils;

import java.util.Iterator;
import java.util.Vector;

public class SortedVector<E extends Comparable<E>> extends Vector<E> {
    // inserts an object in sorted order, sorted by its compareTo method
    // object is inserted before the first object greater than itself
    // returns the index of the insertion point
    public int insert(E o) {
	int i = 0;
	while(i < size() && o.compareTo(elementAt(i)) <= 0) {++i;}
	add(i, o);
	return i;
    }

    public String toString() {
	StringBuffer sb = new StringBuffer();
        Iterator<E> i = iterator();
	
        while (i.hasNext()) {
	    E o = i.next();
	    
	    if(o != this)
		sb.append(String.valueOf(o) + "\n");
	}
	return sb.toString();
    }
}
