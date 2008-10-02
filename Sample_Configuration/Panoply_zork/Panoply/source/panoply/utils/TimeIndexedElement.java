package panoply.utils;

public class TimeIndexedElement { 
    long time = 0;
    Object obj;
    TimeIndexedElement(Object o) {
	time = System.currentTimeMillis();
	obj = o;
    }
	
	public Object getObj() {
		return obj;
	}
}
