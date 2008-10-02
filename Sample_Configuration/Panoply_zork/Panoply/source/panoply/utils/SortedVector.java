package panoply.utils;

import java.util.Iterator;
import java.util.Random;
import java.util.Vector;

public class SortedVector<E extends Comparable<E>> extends Vector<E> implements Comparable {
    // inserts an object in sorted order, sorted by its compareTo method
    // object is inserted before the first object greater than itself
    // returns the index of the insertion point
    public synchronized int insert(E o) {
	int i = 0;
	while(i < size() && o.compareTo(elementAt(i)) <= 0) {++i;}
	add(i, o);
	return i;
    }
	
	@Override
	public synchronized boolean add(E o) {
		insert(o);
		return true;
	}
	
	
    public int compareTo(Object o) {
	Vector v = (Vector) o;
	int c = v.size() - size();
	
	for(int i = 0; c == 0 && i < size(); ++i)
	    c = get(i).compareTo((E)v.get(i));

	return c;
    }
    
	public synchronized void reSort() {
		SortedVector<E> foo = new SortedVector<E>();
		for(int i = 0; i<elementCount; i++) {
			E e = (E) elementData[i];
			foo.insert(e);
		}
		this.clear();
		for(int j = 0; j<foo.elementCount; j++) {
			E e = (E) foo.elementData[j];
			this.insert(e);
		}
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

	public static SortedVector refreshSortedVector(SortedVector src) {
		SortedVector dest = new SortedVector();
		Random rng = new Random();
		int size = src.size();
		// dest.setSize(size);
		int done = 0;
		boolean completed[] = new boolean[size];
		int i = Math.abs(rng.nextInt() % size);
		while(done!=size) {
			while(completed[i]==true) {
				i = Math.abs(rng.nextInt() % size);
			}
			// System.err.println(done);
			dest.add(src.elementAt(done));
			completed[i] = true;
			done++;
		}
		return dest;
	}
	
	
	
	/*
	@Override
	public boolean contains(Object elem) {
		return indexOf((E) elem, 0) >= 0;
	    }

	@Override
	public synchronized int indexOf(Object elem) {
		return indexOf((E) elem, 0);
	}
	
	
	public synchronized int indexOf(E elem, int index) {
		if (elem == null) {
		    for (int i = index ; i < elementCount ; i++)
			if (elementData[i]==null)
			    return i;
		} else {
			int endPoint = elementCount;
			int idx = index+(int) Math.ceil((endPoint-index)/2);

		    while(elem.compareTo((E) elementData[idx])!=0) {
				int comp = elem.compareTo((E) elementData[idx]);
				if(comp==0) { //now find the first element
					while(comp==0) {
						comp = elem.compareTo((E)elementData[--idx]);
					}
					return idx+1;
				}
				
				if(endPoint == index) return -1;
				else if(comp<0) endPoint = idx;
				else index = idx;
				idx = index+(int) Math.ceil((endPoint-index)/2);

		    }
		}
		return -1;
	    }
	*/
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
