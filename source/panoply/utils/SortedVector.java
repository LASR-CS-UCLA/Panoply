package panoply.utils;

import java.util.Iterator;
import java.util.Vector;

public class SortedVector<E extends Comparable<E>> extends Vector<E> implements Comparable {
    // inserts an object in sorted order, sorted by its compareTo method
    // object is inserted before the first object greater than itself
    // returns the index of the insertion point
    public int insert(E o) {
	int i = 0;
	while(i < size() && o.compareTo(elementAt(i)) <= 0) {++i;}
	add(i, o);
	return i;
    }

    public int compareTo(Object o) {
	Vector v = (Vector) o;
	int c = v.size() - size();
	
	for(int i = 0; c == 0 && i < size(); ++i)
	    c = get(i).compareTo((E)v.get(i));

	return c;
    }
    
    public boolean isSubset(SortedVector<E> biggerSet) {
	if(size() > biggerSet.size())
	    return false;

	for(E e : this) {
	    if(!biggerSet.contains(e))
		return false;
		}	
	return true;
    }

    public boolean isSuperset(SortedVector<E> smallerSet) {
	return smallerSet.isSubset(this);
    }
    
    public SortedVector<E> intersection(SortedVector<E> sv) {
	SortedVector<E> intersection = new SortedVector<E>();
	for(E e : sv) {
	    if(contains(e))
		intersection.insert(e);
	}
	return intersection;
    }

    /*    public String toString() {
	StringBuffer sb = new StringBuffer();
        Iterator<E> i = iterator();
	
        while (i.hasNext()) {
	    E o = i.next();
	    
	    if(o != this)
		sb.append(String.valueOf(o) + "\n");
	}
	return sb.toString();
    }*/
}
