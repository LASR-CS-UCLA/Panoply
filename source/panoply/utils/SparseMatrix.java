package panoply.utils;

import java.util.Vector;

public class SparseMatrix<E> {
    Vector<Vector<E>> rows;
    Vector<E> row;
    
    public SparseMatrix() {
	rows = new Vector<Vector<E>>();
    }
    
    void set(int r, int c, E e) {
	r = Math.abs(r);
	c = Math.abs(c);

	row = rows.get(r);
	if(row == null) {
	    row = new Vector<E>();
	    rows.set(r, row);
	}

	row.set(c, e);
    }

    public E get(int r, int c) {
	r = Math.abs(r);
	c = Math.abs(c);

	row = rows.get(r);
	if(row == null)
	    return null;
	
	return row.get(c);
    }

    public E modify(int r, int c) {
	r = Math.abs(r);
	c = Math.abs(c);

	E e;
	e = get(r, c);
	
	if(e == null) {
	    try {
		e = (E) e.getClass().newInstance();
	    } catch (Exception exception) {
		exception.printStackTrace();
	    }
	}

	set(r, c, e);
	
	return e;
    }
}
