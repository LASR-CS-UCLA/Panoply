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
	    rows.setSize(r+1);
	    set(r, c, e);
	    return;
	}
	
	try {
	    row.set(c, e);
	} catch (ArrayIndexOutOfBoundsException aioobe) {
	    //if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO,
	    //		       "Ensuring Col Capacity " + c+1);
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
	    
	    //	    System.err.println(aioobe.toString());
	    // aioobe.printStackTrace();
	    //if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO,
	    //		       "Ensuring Row Capacity " + (r+1));
	    rows.setSize(r+1);
	    //if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO,
	    //			       "Capacity is now " + rows.capacity());
	    return get(r, c);
	}

	try {
	    return row.get(c);
	} catch (ArrayIndexOutOfBoundsException aioobe) {
	    //	    if(Debug.on) Debug.println(ModuleName, Debug.EXTRAINFO,
	    //			       "Ensuring Col Capacity " + c+1);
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
}
