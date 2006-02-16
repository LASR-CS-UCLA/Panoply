package panoply.utils;

import java.util.ArrayList;

public class TimeWindowedList extends ArrayList {
    long timewindow;

    public TimeWindowedList() {
	timewindow = 0;
    }

    public TimeWindowedList(long window) {
        timewindow = window;
    }
    @Override
    public synchronized boolean add(Object o) {
        return super.add(new TimeIndexedElement(o));
    }

    @Override
    public Object[] toArray() {
        long currenttime = System.currentTimeMillis();
        long mintime = currenttime - timewindow;
        Object [] objs = super.toArray();
        Object [] retobjs;
        int length = objs.length;
        int offset = 0;
        for(int i = 0;i<length;i++) {
            TimeIndexedElement e = (TimeIndexedElement) objs[i];
            if(e.time < mintime) {
                super.remove(i+offset);
                length--;
                offset--;
            }
        }
        objs = super.toArray();
        retobjs = new Object[objs.length];
        for(int i = 0; i<objs.length;i++)
            retobjs[i] = ((TimeIndexedElement) objs[i]).obj;
        return retobjs;
    }
}
    class TimeIndexedElement { 
        long time = 0;
        Object obj;
        public TimeIndexedElement(Object o) {
            time = System.currentTimeMillis();
            obj = o;
        }
        
    }

