package panoply.utils;

import java.util.Vector;

import panoply.utils.debug.*;

public class SparseMatrix<E> {
    final static String ModuleName = "SparseMatrix";

    Vector<Vector<E>> rows;
    Vector<E> row;
    E emptyCell;

    public SparseMatrix(E emptyCell) {
	this.emptyCell = emptyCell;
	rows = new Vector<Vector<E>>();
    }
    
    void set(int r, int c, E e) {
	r = Math.abs(r);
	c = Math.abs(c);

	try {
	    row = rows.get(r);
	    if(row == null) {
		row = new Vector<E>();
		rows.set(r, row);
	    }
	} catch (ArrayIndexOutOfBoundsException aioobe) {
	    assert r >= 0 : "r >= 0";
	    rows.setSize(r+1);
	    set(r, c, e);
	    return;
	}
	
	try {
	    row.set(c, e);
	} catch (ArrayIndexOutOfBoundsException aioobe) {
	    assert c >= 0 : "c >= 0";
	    row.setSize(c+1);
	    row.set(c, e);
	}
    }

    public E get(int r, int c) {
	r = Math.abs(r);
	c = Math.abs(c);

	try {
	    row = rows.get(r);
	    if(row == null)
		return null;
	} catch (ArrayIndexOutOfBoundsException aioobe) {
	    assert r >= 0 : "r >= 0";
	    rows.setSize(r+1);
	    return get(r, c);
	}

	try {
	    return row.get(c);
	} catch (ArrayIndexOutOfBoundsException aioobe) {
	    assert c >= 0: "c >= 0";
	    row.setSize(c+1);
	    return row.get(c);
	}
    }

    public E modify(int r, int c) {
	r = Math.abs(r);
	c = Math.abs(c);

	E e;
	e = get(r, c);
	
	if(e == null) {
	    try {
		e = (E) emptyCell.getClass().newInstance();
	    } catch (Exception exception) {
		exception.printStackTrace();
	    }
	}

	set(r, c, e);
	
	return e;
    }

    public E fuzzyGet(int r, int c) {
	r = Math.abs(r);
	c = Math.abs(c);

	E e = get(r, c);
	if(e == null && r > 0)
	    e = get(r-1, c);
	if(e == null && c > 0)
	    e = get(r, c-1);
	if(e == null)
	    e = get(r+1, c);
	if(e == null)
	    e = get(r, c+1);
	if(e == null && r > 0 && c > 0)
	    e = get(r-1, c-1);
	if(e == null && r > 0)
	    e = get(r-1, c+1);
	if(e == null && c > 0)
	    e = get(r+1, c-1);
	if(e == null)
	    e = get(r+1, c+1);
	return e;
    }
}
