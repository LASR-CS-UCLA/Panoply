package panoply.utils;

import java.util.Vector;

public class ComparableVector<E extends Comparable<E>> extends Vector<E> implements Comparable {
	public int compareTo(Object o) {
		Vector<E> v = (Vector<E>) o;
		
		int c = v.size() - size();
		
		for(int i = 0; c == 0 && i < size(); ++i)
			c = get(i).compareTo(v.get(i));
		
		return c;
	}
}
