package panoply.utils;

import java.util.ArrayList;

public class FixedLengthList extends ArrayList {
    int length;
	long numelems = 0;
    public FixedLengthList(int length) {
        this.length = length;
    }
    @Override
    public boolean add(Object o) {
        synchronized(this) {
			if(numelems>=length) {
				super.remove(length-1);
				
				super.add(0,o);
				
			} else {
				super.add(0,o);
				numelems++;
			}
				
        }
		return true;
    }

    }

